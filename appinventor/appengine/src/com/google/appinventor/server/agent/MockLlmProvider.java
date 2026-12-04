// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Test double for {@link AgentLlmProvider}. Returns a canned, real-shaped
 * Gemini response whose text is a valid login-screen plan (username +
 * password fields, Login button, a Button.Click block), so the whole
 * pipeline — tools, plan, validation, apply, history — is testable with no
 * API key. Used only when no key is configured and {@code agent.mock=true}.
 *
 * <p>The Screen1 file ids come from the project context in the request
 * (the list of project files the service prepends), so the mock works in
 * any project.
 */
public class MockLlmProvider implements AgentLlmProvider {
  // File ids use slashes for the package path, e.g.
  // src/com/domain/noname/MyApp/Screen1.scm — the middle part may contain
  // several '/'-separated segments.
  private static final Pattern SCREEN1_SCM =
      Pattern.compile("src/[A-Za-z0-9_.$/]+/Screen1\\.scm");

  @Override
  public JSONObject generate(JSONObject requestJson) throws Exception {
    // Read the Screen1 file ids from the project-context turn only. The
    // request also carries tool declarations whose examples mention
    // Screen1 paths, so a blind search of the whole request can pick up
    // an example id (e.g. src/com.example.app/Screen1.scm) instead of the
    // project's real files.
    String projectContext = findProjectContext(requestJson);
    String planText;
    Matcher matcher = projectContext == null ? null : SCREEN1_SCM.matcher(projectContext);
    if (matcher != null && matcher.find()) {
      String scmFileId = matcher.group();
      // Path form is src/<package-with-slashes>/Screen1.scm; the .scm wants
      // the dotted package name (com.domain.noname.MyApp).
      String packageName =
          scmFileId.substring(4, scmFileId.lastIndexOf('/')).replace('/', '.');
      String bkyFileId = scmFileId.substring(0, scmFileId.length() - 4) + ".bky";
      planText = loginScreenPlan(scmFileId, bkyFileId, packageName).toString();
    } else {
      planText = new JSONObject()
          .put("reply", "I could not find Screen1 in this project yet — "
              + "open a project with a Screen1 first.")
          .put("changes", new JSONArray())
          .toString();
    }
    return new JSONObject()
        .put("candidates", new JSONArray().put(new JSONObject()
            .put("content", new JSONObject()
                .put("role", "model")
                .put("parts", new JSONArray().put(new JSONObject()
                    .put("text", planText))))));
  }

  /** The "Project files:..." user turn the service prepends, or null. */
  private static String findProjectContext(JSONObject requestJson) {
    JSONArray contents = requestJson.optJSONArray("contents");
    if (contents == null) return null;
    for (int i = 0; i < contents.length(); i++) {
      JSONObject turn = contents.optJSONObject(i);
      if (turn == null || !"user".equals(turn.optString("role"))) continue;
      JSONArray parts = turn.optJSONArray("parts");
      if (parts == null) continue;
      for (int j = 0; j < parts.length(); j++) {
        String text = parts.optJSONObject(j).optString("text", "");
        if (text.startsWith("Project files:")) return text;
      }
    }
    return null;
  }

  /** A valid plan that replaces Screen1 with a small login screen. */
  static JSONObject loginScreenPlan(String scmFileId, String bkyFileId, String packageName) {
    String appName = packageName.contains(".")
        ? packageName.substring(packageName.lastIndexOf('.') + 1) : packageName;

    JSONObject title = component("TitleLabel", "Label", "5", "102")
        .put("Text", "Login").put("FontSize", "20");
    JSONObject username = component("UsernameBox", "TextBox", "14", "103")
        .put("Hint", "Username");
    JSONObject password = component("PasswordBox", "PasswordTextBox", "7", "104")
        .put("Hint", "Password");
    JSONObject button = component("LoginButton", "Button", "7", "105")
        .put("Text", "Login");
    JSONObject status = component("StatusLabel", "Label", "5", "106")
        .put("Text", "");
    JSONObject layout = component("LoginLayout", "VerticalArrangement", "4", "101")
        .put("AlignHorizontal", "3").put("Width", "-2")
        .put("$Components", new JSONArray()
            .put(title).put(username).put(password).put(button).put(status));

    JSONObject properties = new JSONObject()
        .put("$Name", "Screen1").put("$Type", "Form").put("$Version", "31")
        .put("Uuid", "0").put("Title", "Screen1")
        .put("AppName", appName).put("PackageName", packageName)
        .put("$Components", new JSONArray().put(layout));
    JSONObject scm = new JSONObject()
        .put("authURL", new JSONArray())
        .put("YaVersion", "234").put("Source", "Form")
        .put("Properties", properties);
    String scmContent = "#|\n$JSON\n" + scm.toString() + "\n|#";

    String bkyContent =
        "<xml xmlns=\"http://www.w3.org/1999/xhtml\">\n"
        + "  <block type=\"component_event\" id=\"1\" x=\"100\" y=\"100\">\n"
        + "    <mutation component_type=\"Button\" is_generic=\"false\" "
        + "instance_name=\"LoginButton\" event_name=\"Click\"></mutation>\n"
        + "    <field name=\"COMPONENT_SELECTOR\">LoginButton</field>\n"
        + "    <statement name=\"DO\">\n"
        + "      <block type=\"component_set_get\" id=\"2\" inline=\"false\">\n"
        + "        <mutation component_type=\"Label\" set_or_get=\"set\" property_name=\"Text\" "
        + "is_generic=\"false\" instance_name=\"StatusLabel\"></mutation>\n"
        + "        <field name=\"COMPONENT_SELECTOR\">StatusLabel</field>\n"
        + "        <field name=\"PROP\">Text</field>\n"
        + "        <value name=\"VALUE\">\n"
        + "          <block type=\"text\" id=\"3\">\n"
        + "            <field name=\"TEXT\">Welcome!</field>\n"
        + "          </block>\n"
        + "        </value>\n"
        + "      </block>\n"
        + "    </statement>\n"
        + "  </block>\n"
        + "</xml>";

    return new JSONObject()
        .put("reply", "Added a simple login screen with username and password "
            + "fields and a Login button.")
        .put("changes", new JSONArray()
            .put(new JSONObject().put("fileId", scmFileId)
                .put("action", "replace").put("content", scmContent))
            .put(new JSONObject().put("fileId", bkyFileId)
                .put("action", "replace").put("content", bkyContent)));
  }

  private static JSONObject component(String name, String type, String version, String uuid) {
    return new JSONObject()
        .put("$Name", name).put("$Type", type)
        .put("$Version", version).put("Uuid", uuid);
  }
}
