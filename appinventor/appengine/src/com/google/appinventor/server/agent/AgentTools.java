// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import com.google.appinventor.server.storage.StorageIo;
import com.google.appinventor.shared.storage.StorageUtil;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * The tools the agent calls at runtime to learn about components. All
 * knowledge comes from the real built-in catalogue
 * ({@code simple_components.json}, generated at build time and copied to
 * {@code WEB-INF/classes/com/google/appinventor/}) and from the project's
 * own uploaded extensions ({@code assets/external_comps/<package>/components.json}).
 * The model never has to have a component memorised.
 */
public class AgentTools {
  private static final Logger LOG = Logger.getLogger(AgentTools.class.getName());

  /** Classpath location of the generated built-in component catalogue. */
  private static final String CATALOGUE_PATH = "/com/google/appinventor/simple_components.json";

  /** Maximum characters returned by readProjectFile (keeps prompts small). */
  public static final int MAX_FILE_CHARS = 8000;

  public static final String TOOL_SEARCH = "searchComponents";
  public static final String TOOL_GET = "getComponent";
  public static final String TOOL_LIST_EXTENSIONS = "listProjectExtensions";
  public static final String TOOL_GET_EXTENSION = "getExtensionComponents";
  public static final String TOOL_READ_FILE = "readProjectFile";

  private final StorageIo storageIo;

  // Lazily loaded, shared across requests; the catalogue does not change at runtime.
  private static volatile JSONArray catalogue;
  private static volatile Map<String, JSONObject> catalogueByType;

  public AgentTools(StorageIo storageIo) {
    this.storageIo = storageIo;
  }

  /**
   * Gemini function declarations for all five tools, for the {@code tools}
   * field of a generateContent request.
   */
  public static JSONArray declarations() {
    JSONArray declarations = new JSONArray();
    declarations.put(declaration(TOOL_SEARCH,
        "Find built-in components matching a keyword (name, type or description).",
        new JSONObject().put("query", stringProperty("Search text, e.g. \"button\" or \"gps\""))));
    declarations.put(declaration(TOOL_GET,
        "Full descriptor of one built-in component: properties, events, methods, version.",
        new JSONObject().put("type", stringProperty("Component type, e.g. \"Button\""))));
    declarations.put(declaration(TOOL_LIST_EXTENSIONS,
        "Extensions uploaded to this project, with their component types.",
        new JSONObject()));
    declarations.put(declaration(TOOL_GET_EXTENSION,
        "Full descriptor of one extension component from this project.",
        new JSONObject().put("type", stringProperty("Extension component type, e.g. \"com.foo.Bar\""))));
    declarations.put(declaration(TOOL_READ_FILE,
        "Current content of a project file (.scm or .bky), truncated to a sane size.",
        new JSONObject().put("fileId", stringProperty("Project file id, e.g. \"src/com.example.app/Screen1.scm\""))));
    return declarations;
  }

  private static JSONObject declaration(String name, String description, JSONObject properties) {
    JSONArray required = new JSONArray();
    for (String key : JSONObject.getNames(properties) == null
        ? new String[0] : JSONObject.getNames(properties)) {
      required.put(key);
    }
    return new JSONObject()
        .put("name", name)
        .put("description", description)
        .put("parameters", new JSONObject()
            .put("type", "OBJECT")
            .put("properties", properties)
            .put("required", required));
  }

  private static JSONObject stringProperty(String description) {
    return new JSONObject().put("type", "STRING").put("description", description);
  }

  /**
   * Executes one tool call and returns the object to send back as the
   * functionResponse {@code response}. Never throws for a bad call — it
   * returns an {@code {"error": ...}} object so the model can recover.
   */
  public JSONObject execute(String name, JSONObject args, String userId, long projectId) {
    try {
      switch (name) {
        case TOOL_SEARCH:
          return searchComponents(args.optString("query", ""));
        case TOOL_GET:
          return getComponent(args.optString("type", ""));
        case TOOL_LIST_EXTENSIONS:
          return listProjectExtensions(userId, projectId);
        case TOOL_GET_EXTENSION:
          return getExtensionComponents(userId, projectId, args.optString("type", ""));
        case TOOL_READ_FILE:
          return readProjectFile(userId, projectId, args.optString("fileId", ""));
        default:
          return new JSONObject().put("error", "Unknown tool: " + name);
      }
    } catch (Exception e) {
      LOG.log(Level.WARNING, "Agent tool " + name + " failed", e);
      return new JSONObject().put("error", "Tool " + name + " failed: " + e.getMessage());
    }
  }

  /** searchComponents: matching built-ins as {type, name, category, description}. */
  public JSONObject searchComponents(String query) {
    JSONArray matches = new JSONArray();
    String needle = query == null ? "" : query.toLowerCase().trim();
    for (JSONObject desc : allBuiltinDescriptors()) {
      // The catalogue has no top-level "description"; the searchable text is
      // the short name, the runtime class, and the category. "category" in
      // the JSON is "categoryString".
      String haystack = (desc.optString("type", "") + " "
          + desc.optString("name", "") + " "
          + desc.optString("description", "") + " "
          + desc.optString("categoryString", "") + " "
          + desc.optString("category", "")).toLowerCase();
      if (needle.isEmpty() || haystack.contains(needle)) {
        matches.put(new JSONObject()
            // "type" here is the short name the model must use in $Type
            // and in blocks — not the fully qualified runtime class.
            .put("type", desc.optString("name", ""))
            .put("name", desc.optString("name", ""))
            .put("category", desc.optString("categoryString",
                desc.optString("category", "")))
            .put("description", desc.optString("description", "")));
      }
    }
    return new JSONObject().put("components", matches);
  }

  /** getComponent: the full descriptor of one built-in component, or an error. */
  public JSONObject getComponent(String type) {
    JSONObject desc = getBuiltinDescriptor(type);
    if (desc == null) {
      return new JSONObject().put("error", "No built-in component of type \"" + type + "\"");
    }
    return new JSONObject().put("component", desc);
  }

  /** listProjectExtensions: extensions uploaded to this project. */
  public JSONObject listProjectExtensions(String userId, long projectId) {
    JSONArray extensions = new JSONArray();
    for (JSONObject desc : allExtensionDescriptors(userId, projectId)) {
      extensions.put(new JSONObject()
          // Short name first: that is the $Type the model must use.
          .put("type", desc.optString("name", ""))
          .put("package", packageOf(desc.optString("type", "")))
          .put("name", desc.optString("name", ""))
          .put("version", desc.optString("version", "")));
    }
    return new JSONObject().put("extensions", extensions);
  }

  /** getExtensionComponents: the full descriptor of one extension component, or an error. */
  public JSONObject getExtensionComponents(String userId, long projectId, String type) {
    JSONObject desc = getExtensionDescriptor(userId, projectId, type);
    if (desc == null) {
      return new JSONObject().put("error",
          "No extension component of type \"" + type + "\" in this project");
    }
    return new JSONObject().put("component", desc);
  }

  /** readProjectFile: current content of a project file, truncated. */
  public JSONObject readProjectFile(String userId, long projectId, String fileId) {
    List<String> files = storageIo.getProjectSourceFiles(userId, projectId);
    if (!files.contains(fileId)) {
      return new JSONObject().put("error", "No such file in this project: " + fileId);
    }
    String content = storageIo.downloadFile(userId, projectId, fileId, StorageUtil.DEFAULT_CHARSET);
    if (content.length() > MAX_FILE_CHARS) {
      content = content.substring(0, MAX_FILE_CHARS) + "\n... [truncated]";
    }
    return new JSONObject().put("fileId", fileId).put("content", content);
  }

  // ---- Catalogue access (also used by the validator) -----------------------

  /** Full descriptor of a built-in component type, or null. */
  public JSONObject getBuiltinDescriptor(String type) {
    ensureCatalogueLoaded();
    return catalogueByType == null ? null : catalogueByType.get(type);
  }

  /** All built-in descriptors (empty when the catalogue is unavailable). */
  public List<JSONObject> allBuiltinDescriptors() {
    ensureCatalogueLoaded();
    List<JSONObject> result = new ArrayList<>();
    if (catalogue == null) return result;
    for (int i = 0; i < catalogue.length(); i++) {
      result.add(catalogue.getJSONObject(i));
    }
    return result;
  }

  /** Full descriptor of an extension component in this project, or null. */
  public JSONObject getExtensionDescriptor(String userId, long projectId, String type) {
    for (JSONObject desc : allExtensionDescriptors(userId, projectId)) {
      // Extension descriptors carry the short name in "name" and the fully
      // qualified class in "type"; callers use the short name.
      if (type.equals(desc.optString("name", ""))
          || type.equals(desc.optString("type", ""))) {
        return desc;
      }
    }
    return null;
  }

  /** All extension descriptors in this project (empty when there are none). */
  public List<JSONObject> allExtensionDescriptors(String userId, long projectId) {
    List<JSONObject> result = new ArrayList<>();
    List<String> files = storageIo.getProjectSourceFiles(userId, projectId);
    for (String fileId : files) {
      if (!fileId.startsWith("assets/external_comps/")) continue;
      if (!fileId.endsWith("/components.json") && !fileId.endsWith("/component.json")) continue;
      try {
        String content = storageIo.downloadFile(userId, projectId, fileId,
            StorageUtil.DEFAULT_CHARSET);
        for (JSONObject desc : parseComponentDescriptors(content)) {
          result.add(desc);
        }
      } catch (Exception e) {
        LOG.log(Level.WARNING, "Could not read extension descriptor " + fileId, e);
      }
    }
    return result;
  }

  /** Built-in or extension descriptor for a type, or null when unknown. */
  public JSONObject getDescriptor(String userId, long projectId, String type) {
    JSONObject desc = getBuiltinDescriptor(type);
    return desc != null ? desc : getExtensionDescriptor(userId, projectId, type);
  }

  /** Parses a components.json file, which holds one object or an array of them. */
  static List<JSONObject> parseComponentDescriptors(String content) {
    List<JSONObject> result = new ArrayList<>();
    String trimmed = content.trim();
    try {
      if (trimmed.startsWith("{")) {
        result.add(new JSONObject(trimmed));
      } else if (trimmed.startsWith("[")) {
        JSONArray array = new JSONArray(trimmed);
        for (int i = 0; i < array.length(); i++) {
          result.add(array.getJSONObject(i));
        }
      }
    } catch (JSONException e) {
      LOG.log(Level.WARNING, "Could not parse component descriptor JSON", e);
    }
    return result;
  }

  private static String packageOf(String type) {
    int dot = type.lastIndexOf('.');
    return dot == -1 ? "" : type.substring(0, dot);
  }

  private void ensureCatalogueLoaded() {
    if (catalogue != null) return;
    synchronized (AgentTools.class) {
      if (catalogue != null) return;
      try (InputStream in = AgentTools.class.getResourceAsStream(CATALOGUE_PATH)) {
        if (in == null) {
          LOG.warning("Agent catalogue not found on classpath: " + CATALOGUE_PATH
              + " (searchComponents/getComponent will be empty until the app is built)");
          catalogue = new JSONArray();
          catalogueByType = new HashMap<>();
          return;
        }
        byte[] bytes = in.readAllBytes();
        JSONArray parsed = new JSONArray(new String(bytes, StandardCharsets.UTF_8));
        Map<String, JSONObject> byType = new HashMap<>();
        for (int i = 0; i < parsed.length(); i++) {
          JSONObject desc = parsed.getJSONObject(i);
          // The catalogue's "name" is the short component name used in .scm
          // $Type and in blocks (e.g. "Button"); "type" is the fully
          // qualified runtime class (e.g.
          // "com.google.appinventor.components.runtime.Button"). Index by
          // both, so lookups by the short name work.
          byType.put(desc.optString("name", ""), desc);
          byType.put(desc.optString("type", ""), desc);
        }
        catalogue = parsed;
        catalogueByType = byType;
        LOG.info("Agent catalogue loaded: " + parsed.length() + " built-in components");
      } catch (Exception e) {
        LOG.log(Level.WARNING, "Could not load agent catalogue " + CATALOGUE_PATH, e);
        catalogue = new JSONArray();
        catalogueByType = new HashMap<>();
      }
    }
  }
}
