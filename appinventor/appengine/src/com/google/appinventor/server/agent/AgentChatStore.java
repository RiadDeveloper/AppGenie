// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import com.google.appinventor.server.storage.StorageIo;
import com.google.appinventor.shared.rpc.agent.AgentChatMessage;
import com.google.appinventor.shared.storage.StorageUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Persists the agent chat history inside the project itself, in
 * {@code agent chat/conversation.json}. The file is a normal project file
 * with role SOURCE (added via {@code addSourceFilesToProject}), so it rides
 * along verbatim in .aia export/import — but it lives outside {@code src/}
 * and gets no node in the Designer tree, by design.
 *
 * <p>Content: {@code {"version":1,"messages":[{"role":"user"|"agent",
 * "text":"...","ts":<epoch-ms>,"changes":[{"fileId":"...","action":"...",
 * "summary":"..."}]}]}}.
 */
public class AgentChatStore {
  private static final Logger LOG = Logger.getLogger(AgentChatStore.class.getName());

  public static final String CHAT_FILE_ID = "agent chat/conversation.json";

  private final StorageIo storageIo;

  public AgentChatStore(StorageIo storageIo) {
    this.storageIo = storageIo;
  }

  /** Loads the history for a project; empty list when the file is absent. */
  public List<AgentChatMessage> load(String userId, long projectId) {
    JSONObject doc = loadDocument(userId, projectId);
    if (doc == null) return Collections.emptyList();
    List<AgentChatMessage> messages = new ArrayList<>();
    JSONArray stored = doc.optJSONArray("messages");
    if (stored == null) return messages;
    for (int i = 0; i < stored.length(); i++) {
      JSONObject entry = stored.optJSONObject(i);
      if (entry == null) continue;
      List<String> summaries = new ArrayList<>();
      JSONArray changes = entry.optJSONArray("changes");
      if (changes != null) {
        for (int j = 0; j < changes.length(); j++) {
          JSONObject change = changes.optJSONObject(j);
          if (change != null && change.has("summary")) {
            summaries.add(change.getString("summary"));
          }
        }
      }
      messages.add(new AgentChatMessage(
          entry.optString("role", "user"),
          entry.optString("text", ""),
          entry.optLong("ts", 0),
          summaries));
    }
    return messages;
  }

  /** Appends messages to the stored history, creating the file on first use. */
  public void append(String userId, long projectId, List<AgentChatMessage> newMessages) {
    JSONObject doc = loadDocument(userId, projectId);
    if (doc == null) {
      doc = new JSONObject().put("version", 1).put("messages", new JSONArray());
    }
    JSONArray stored = doc.optJSONArray("messages");
    if (stored == null) {
      stored = new JSONArray();
      doc.put("messages", stored);
    }
    for (AgentChatMessage message : newMessages) {
      JSONObject entry = new JSONObject()
          .put("role", message.role)
          .put("text", message.text)
          .put("ts", message.timestamp);
      if (message.changeSummaries != null && !message.changeSummaries.isEmpty()) {
        JSONArray changes = new JSONArray();
        for (String summary : message.changeSummaries) {
          changes.put(new JSONObject().put("summary", summary));
        }
        entry.put("changes", changes);
      }
      stored.put(entry);
    }
    saveDocument(userId, projectId, doc.toString());
  }

  private JSONObject loadDocument(String userId, long projectId) {
    List<String> files = storageIo.getProjectSourceFiles(userId, projectId);
    if (!files.contains(CHAT_FILE_ID)) return null;
    try {
      String content = storageIo.downloadFile(userId, projectId, CHAT_FILE_ID,
          StorageUtil.DEFAULT_CHARSET);
      return new JSONObject(content);
    } catch (Exception e) {
      LOG.log(Level.WARNING, "Agent chat history for project " + projectId
          + " could not be read; starting fresh", e);
      return null;
    }
  }

  private void saveDocument(String userId, long projectId, String content) {
    List<String> files = storageIo.getProjectSourceFiles(userId, projectId);
    if (!files.contains(CHAT_FILE_ID)) {
      // Registered as a source file, so it gets role SOURCE and is exported in the .aia.
      storageIo.addSourceFilesToProject(userId, projectId, false, CHAT_FILE_ID);
    }
    storageIo.uploadFileForce(projectId, CHAT_FILE_ID, userId, content,
        StorageUtil.DEFAULT_CHARSET);
  }
}
