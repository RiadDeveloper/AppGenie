// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import com.google.appinventor.common.version.AppInventorFeatures;
import com.google.appinventor.server.OdeRemoteServiceServlet;
import com.google.appinventor.server.flags.Flag;
import com.google.appinventor.server.storage.StorageIo;
import com.google.appinventor.server.storage.StorageIoInstanceHolder;
import com.google.appinventor.shared.rpc.InvalidSessionException;
import com.google.appinventor.shared.rpc.agent.AgentChatMessage;
import com.google.appinventor.shared.rpc.agent.AgentReply;
import com.google.appinventor.shared.rpc.agent.AgentService;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidProjectNode;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.common.annotations.VisibleForTesting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * The agent RPC service. One writer: the server applies and persists every
 * change (via StorageIo) and the client only reloads the changed editors.
 *
 * <p>Flow per message: authorize (same session + ownership checks as
 * ProjectServiceImpl) → load history → tool loop against the model (max 6
 * rounds) → parse the JSON plan → validate against the live catalogue and
 * the project's extensions (re-prompt on failure, max 3 attempts) → apply
 * all changes → persist the chat history → reply. Rate limits and a missing
 * model configuration come back as plain-language replies, never stack
 * traces.
 */
public class AgentServiceImpl extends OdeRemoteServiceServlet implements AgentService {
  private static final Logger LOG = Logger.getLogger(AgentServiceImpl.class.getName());

  private static final long serialVersionUID = 1L;
  private static final int MAX_TOOL_ROUNDS = 6;
  private static final int MAX_VALIDATION_ATTEMPTS = 3;

  private static final boolean DEBUG = Flag.createFlag("appinventor.debugging", false).get();

  private final transient StorageIo storageIo = StorageIoInstanceHolder.getInstance();
  private final transient AgentTools tools = new AgentTools(storageIo);
  private final transient AgentValidator validator = new AgentValidator(tools, storageIo);
  private final transient AgentChatStore chatStore = new AgentChatStore(storageIo);

  // Lazily built on first use: getServletContext() is not available at construction time.
  private volatile transient AgentLlmProvider provider;

  /** Test-only seam: replaces the LLM provider (normally built from AgentConfig). */
  @VisibleForTesting
  public void setProviderForTest(AgentLlmProvider provider) {
    this.provider = provider;
  }

  @Override
  public AgentReply sendMessage(String sessionId, long projectId, String userText)
      throws InvalidSessionException {
    validateSessionId(sessionId);
    final String userId = userInfoProvider.getUserId();
    storageIo.assertUserHasProject(userId, projectId);
    if (!YoungAndroidProjectNode.YOUNG_ANDROID_PROJECT_TYPE.equals(
        storageIo.getProjectType(userId, projectId))) {
      return replyAndRecord(userId, projectId, userText,
          "The agent only works with App Inventor (Young Android) projects.",
          Collections.emptyList(), Collections.emptyList());
    }

    AgentLlmProvider llm = getProvider();
    if (llm == null) {
      return replyAndRecord(userId, projectId, userText,
          "The AI agent isn't set up yet — add a Gemini API key "
          + "(WEB-INF/agent.properties or the GEMINI_API_KEY environment variable), "
          + "or enable agent.mock=true to try it without a key.",
          Collections.emptyList(), Collections.emptyList());
    }

    List<AgentChatMessage> history = chatStore.load(userId, projectId);
    JSONArray contents = buildContents(userId, projectId, history, userText);

    JSONObject plan;
    List<String> errors;
    try {
      String finalText = callModel(llm, contents, userId, projectId);
      plan = null;
      errors = null;
      for (int attempt = 0; attempt < MAX_VALIDATION_ATTEMPTS; attempt++) {
        if (finalText == null) {
          errors = Collections.singletonList(
              "the model returned no answer (it kept calling tools without replying)");
        } else {
          plan = parsePlan(finalText);
          if (plan == null) {
            errors = Collections.singletonList(
                "the plan was not valid JSON — return only the JSON plan, no markdown");
          } else {
            errors = validator.validate(plan, userId, projectId, userText);
          }
        }
        if (errors.isEmpty()) break;
        if (attempt == MAX_VALIDATION_ATTEMPTS - 1) break;
        LOG.info("Agent plan failed validation (attempt " + (attempt + 1) + "): " + errors);
        contents.put(userTurn("Validation failed:\n- " + String.join("\n- ", errors)
            + "\nFix the plan and return only the corrected JSON plan."));
        finalText = callModel(llm, contents, userId, projectId);
        plan = null;
      }
    } catch (GeminiClient.RateLimitedException e) {
      LOG.log(Level.WARNING, "Agent rate limited for project " + projectId, e);
      return replyAndRecord(userId, projectId, userText,
          "Gemini is rate-limited right now — please try again in a minute.",
          Collections.emptyList(), Collections.emptyList());
    } catch (Exception e) {
      LOG.log(Level.WARNING, "Agent model call failed for project " + projectId, e);
      return replyAndRecord(userId, projectId, userText,
          "I couldn't reach the AI service just now — please try again.",
          Collections.emptyList(), Collections.emptyList());
    }

    if (plan == null || errors == null || !errors.isEmpty()) {
      return replyAndRecord(userId, projectId, userText,
          "I tried a few times but couldn't build a change that passes validation. "
          + "Try asking for something smaller or more specific.",
          Collections.emptyList(), errors == null ? Collections.emptyList() : errors);
    }

    String replyText = plan.optString("reply", "").trim();
    if (replyText.isEmpty()) replyText = "Done.";
    List<String> applied = applyPlan(plan, userId, projectId);
    if (applied == null) {
      return replyAndRecord(userId, projectId, userText,
          "The change passed validation but could not be saved — please try again.",
          Collections.emptyList(), Collections.emptyList());
    }
    return replyAndRecord(userId, projectId, userText, replyText, applied,
        Collections.emptyList());
  }

  @Override
  public List<AgentChatMessage> getHistory(String sessionId, long projectId)
      throws InvalidSessionException {
    validateSessionId(sessionId);
    final String userId = userInfoProvider.getUserId();
    storageIo.assertUserHasProject(userId, projectId);
    return chatStore.load(userId, projectId);
  }

  @Override
  public boolean isConfigured(String sessionId) {
    return getProvider() != null;
  }

  // ---- Model interaction ---------------------------------------------------

  /**
   * Runs the tool loop: calls the model until it answers with text (or the
   * round limit is hit). Tool calls are executed against the real catalogue
   * and project files, and their results are fed back as functionResponse
   * turns. Returns the final text, or null when the model never answered.
   */
  private String callModel(AgentLlmProvider llm, JSONArray contents,
      String userId, long projectId) throws Exception {
    JSONObject lastResponse = null;
    for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
      lastResponse = llm.generate(buildRequest(contents));
      JSONArray calls = GeminiClient.functionCalls(lastResponse);
      if (calls.length() == 0) {
        return GeminiClient.firstText(lastResponse);
      }
      JSONObject modelContent = GeminiClient.firstContent(lastResponse);
      if (modelContent == null) return null;
      contents.put(new JSONObject().put("role", "model")
          .put("parts", modelContent.optJSONArray("parts")));
      JSONArray functionResponses = new JSONArray();
      for (int i = 0; i < calls.length(); i++) {
        JSONObject call = calls.getJSONObject(i);
        String name = call.optString("name", "");
        JSONObject args = call.optJSONObject("args");
        if (args == null) args = new JSONObject();
        JSONObject result = tools.execute(name, args, userId, projectId);
        functionResponses.put(new JSONObject().put("functionResponse",
            new JSONObject().put("name", name).put("response", result)));
      }
      contents.put(new JSONObject().put("role", "user").put("parts", functionResponses));
    }
    return lastResponse == null ? null : GeminiClient.firstText(lastResponse);
  }

  private JSONObject buildRequest(JSONArray contents) {
    return new JSONObject()
        .put("systemInstruction", new JSONObject().put("parts", new JSONArray()
            .put(new JSONObject().put("text", AgentSystemPrompt.TEXT))))
        .put("contents", contents)
        .put("tools", new JSONArray().put(new JSONObject()
            .put("functionDeclarations", AgentTools.declarations())))
        .put("generationConfig", new JSONObject()
            .put("temperature", 0.2)
            .put("maxOutputTokens", 8192));
  }

  private JSONArray buildContents(String userId, long projectId,
      List<AgentChatMessage> history, String userText) {
    JSONArray contents = new JSONArray();
    // Project context first, so the model (and the mock provider) knows the
    // real file ids and what already exists.
    StringBuilder context = new StringBuilder("Project files:\n");
    for (String fileId : storageIo.getProjectSourceFiles(userId, projectId)) {
      if (fileId.endsWith(".scm") || fileId.endsWith(".bky")
          || fileId.equals("youngandroidproject/project.properties")
          || fileId.startsWith("assets/external_comps/")) {
        context.append("- ").append(fileId).append("\n");
      }
    }
    contents.put(userTurn(context.toString()));
    for (AgentChatMessage message : history) {
      contents.put(new JSONObject()
          .put("role", "agent".equals(message.role) ? "model" : "user")
          .put("parts", new JSONArray().put(new JSONObject().put("text", message.text))));
    }
    contents.put(userTurn(userText));
    return contents;
  }

  private static JSONObject userTurn(String text) {
    return new JSONObject().put("role", "user")
        .put("parts", new JSONArray().put(new JSONObject().put("text", text)));
  }

  /** Parses the model's plan JSON, tolerating ```json fences. Returns null when unparseable. */
  private static JSONObject parsePlan(String text) {
    String cleaned = text.trim();
    if (cleaned.startsWith("```")) {
      int newline = cleaned.indexOf('\n');
      if (newline != -1) cleaned = cleaned.substring(newline + 1);
    }
    if (cleaned.endsWith("```")) {
      cleaned = cleaned.substring(0, cleaned.length() - 3).trim();
    }
    try {
      return new JSONObject(cleaned);
    } catch (Exception e) {
      int start = cleaned.indexOf('{');
      int end = cleaned.lastIndexOf('}');
      if (start != -1 && end > start) {
        try {
          return new JSONObject(cleaned.substring(start, end + 1));
        } catch (Exception ignored) {
          return null;
        }
      }
      return null;
    }
  }

  // ---- Applying ------------------------------------------------------------

  /**
   * Applies a validated plan. Returns the change summaries, or null when a
   * save failed. Changes were collected first and saved only after
   * validation passed; note StorageIo has no transaction across files, so a
   * mid-apply failure can leave an earlier change saved — callers report
   * that plainly instead of pretending it did not happen.
   */
  private List<String> applyPlan(JSONObject plan, String userId, long projectId) {
    JSONArray changes = plan.optJSONArray("changes");
    if (changes == null || changes.length() == 0) {
      return Collections.emptyList();
    }
    List<String> applied = new ArrayList<>();
    try {
      for (int i = 0; i < changes.length(); i++) {
        JSONObject change = changes.getJSONObject(i);
        String fileId = change.getString("fileId");
        String action = change.getString("action");
        String content = change.getString("content");
        if ("create".equals(action)) {
          storageIo.addSourceFilesToProject(userId, projectId, false, fileId);
        }
        storageIo.uploadFileForce(projectId, fileId, userId, content,
            StorageUtil.DEFAULT_CHARSET);
        applied.add(fileId + ": " + ("create".equals(action) ? "created" : "replaced"));
      }
    } catch (Exception e) {
      LOG.log(Level.SEVERE, "Agent failed to save a validated plan for project "
          + projectId + " after applying: " + applied, e);
      return null;
    }
    return applied;
  }

  /** Persists the turn (user message + agent reply) and returns the reply. */
  private AgentReply replyAndRecord(String userId, long projectId, String userText,
      String replyText, List<String> appliedChanges, List<String> warnings) {
    AgentReply reply = new AgentReply(replyText, appliedChanges, warnings);
    try {
      List<AgentChatMessage> messages = new ArrayList<>();
      messages.add(new AgentChatMessage("user", userText, System.currentTimeMillis(),
          Collections.emptyList()));
      messages.add(new AgentChatMessage("agent", replyText, System.currentTimeMillis(),
          appliedChanges));
      chatStore.append(userId, projectId, messages);
    } catch (Exception e) {
      // The reply itself still goes back to the user; only the history is lost.
      LOG.log(Level.WARNING, "Agent could not persist chat history for project "
          + projectId, e);
    }
    return reply;
  }

  private AgentLlmProvider getProvider() {
    AgentLlmProvider result = provider;
    if (result == null) {
      synchronized (this) {
        result = provider;
        if (result == null) {
          result = AgentConfig.createProvider(getServletContext());
          provider = result;
        }
      }
    }
    return result;
  }

  // Same session check as ProjectServiceImpl: the caller must present the
  // session id the server issued at login.
  private void validateSessionId(String sessionId) throws InvalidSessionException {
    String storedSessionId = userInfoProvider.getSessionId();
    if (DEBUG) {
      if (storedSessionId == null) {
        LOG.info("storedSessionId is null");
      } else {
        LOG.info("storedSessionId = " + storedSessionId);
      }
    }
    if (sessionId.equals("force")) { // If we are forcing our way -- no check
      return;
    }
    if (storedSessionId == null || !storedSessionId.equals(sessionId))
      if (AppInventorFeatures.requireOneLogin()) {
        throw new InvalidSessionException("A more recent login has occurred since we started. "
            + "No further changes will be saved.");
      }
  }
}
