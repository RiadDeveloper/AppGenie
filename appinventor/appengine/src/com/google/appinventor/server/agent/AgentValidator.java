// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import com.google.appinventor.server.storage.StorageIo;
import com.google.appinventor.shared.storage.StorageUtil;

import java.io.ByteArrayInputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.json.JSONArray;
import org.json.JSONObject;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * Validates an agent plan BEFORE anything is saved. Every check in §6 of
 * the design runs in order; the result is a list of plain-language errors
 * (empty when the plan is good). On failure the model is re-prompted with
 * the exact errors, so messages must name the file and the problem.
 *
 * <p>One pragmatic rule: a property or {@code $Version} that already exists
 * on the same component in the current file is grandfathered in, even if it
 * is no longer in the catalogue. The agent must not be blocked from
 * re-saving a hand-built screen just because it carries a legacy property.
 */
public class AgentValidator {
  private static final Logger LOG = Logger.getLogger(AgentValidator.class.getName());

  /** Block types that ship with Blockly / App Inventor itself (no component needed). */
  private static final Set<String> CORE_BLOCK_TYPES = new HashSet<>(Arrays.asList(
      "controls_if", "controls_ifelse", "controls_whileUntil", "controls_for",
      "controls_forEach", "controls_flow_statements", "controls_repeat_ext",
      "controls_repeat", "controls_forRange",
      "logic_compare", "logic_operation", "logic_negate", "logic_boolean",
      "logic_null", "logic_ternary",
      "math_number", "math_arithmetic", "math_single", "math_trig", "math_constant",
      "math_number_property", "math_round", "math_on_list", "math_modulo",
      "math_constrain", "math_random_int", "math_random_float", "math_random_set_seed",
      "text", "text_join", "text_append", "text_length", "text_isEmpty", "text_indexOf",
      "text_charAt", "text_getSubstring", "text_changeCase", "text_trim", "text_print",
      "text_prompt_ext", "text_prompt", "text_count", "text_replace",
      "lists_create_empty", "lists_create_with", "lists_repeat", "lists_length",
      "lists_isEmpty", "lists_indexOf", "lists_getIndex", "lists_setIndex",
      "lists_getSublist", "lists_split", "lists_sort", "lists_reverse", "lists_add_items",
      "colour_picker", "colour_random", "colour_rgb", "colour_blend",
      "variables_get", "variables_set",
      "procedures_defnoreturn", "procedures_defreturn", "procedures_callnoreturn",
      "procedures_callreturn", "procedures_ifreturn",
      "global_declaration", "local_declaration_statement", "local_declaration_expression",
      "lexical_variable_get", "lexical_variable_set"));

  /** Component-backed block types (their mutation names a real component). */
  private static final Set<String> COMPONENT_BLOCK_TYPES = new HashSet<>(Arrays.asList(
      "component_event", "component_method", "component_set_get"));

  private static final Set<String> STRUCTURAL_KEYS = new HashSet<>(Arrays.asList(
      "$Name", "$Type", "$Version", "Uuid", "$Components"));

  private static final String SCM_PREFIX = "#|\n$JSON\n";
  private static final String SCM_SUFFIX = "\n|#";

  private final AgentTools tools;
  private final StorageIo storageIo;

  public AgentValidator(AgentTools tools, StorageIo storageIo) {
    this.tools = tools;
    this.storageIo = storageIo;
  }

  /**
   * Validates a plan object ({@code reply} + {@code changes}) against the
   * live catalogue, the project's extensions and the project's current
   * files. Returns the list of errors; empty means the plan may be applied.
   */
  public List<String> validate(JSONObject plan, String userId, long projectId,
      String userText) {
    List<String> errors = new ArrayList<>();
    JSONArray changes = plan.optJSONArray("changes");
    if (changes == null) {
      // No changes at all is fine — a reply-only turn.
      return errors;
    }

    Set<String> existingFiles = new HashSet<>(storageIo.getProjectSourceFiles(userId, projectId));
    Map<String, JSONObject> changeByFile = new HashMap<>();
    for (int i = 0; i < changes.length(); i++) {
      JSONObject change = changes.optJSONObject(i);
      if (change == null) {
        errors.add("Change #" + (i + 1) + " is not a JSON object.");
        continue;
      }
      String fileId = change.optString("fileId", null);
      String action = change.optString("action", null);
      String content = change.optString("content", null);
      if (fileId == null || fileId.isEmpty()) {
        errors.add("Change #" + (i + 1) + " has no fileId.");
        continue;
      }
      if (!"replace".equals(action) && !"create".equals(action)) {
        errors.add(fileId + ": action must be \"replace\" or \"create\", got \"" + action + "\".");
        continue;
      }
      if (content == null) {
        errors.add(fileId + ": change has no content.");
        continue;
      }
      changeByFile.put(fileId, change);

      if ("replace".equals(action)) {
        if (!existingFiles.contains(fileId)) {
          errors.add(fileId + ": cannot replace a file that does not exist in this project.");
        }
        if (fileId.equals("youngandroidproject/project.properties") || fileId.endsWith(".yail")) {
          errors.add(fileId + ": this file is generated by the system and must not be edited directly.");
        }
      } else { // create
        if (existingFiles.contains(fileId)) {
          errors.add(fileId + ": cannot create a file that already exists; use \"replace\".");
        }
      }
    }
    if (!errors.isEmpty()) return errors;

    // Create targets: a new Screen needs its .scm + .bky pair together,
    // anything else new must live under assets/.
    for (String fileId : changeByFile.keySet()) {
      JSONObject change = changeByFile.get(fileId);
      if (!"create".equals(change.optString("action"))) continue;
      if (fileId.endsWith(".scm") || fileId.endsWith(".bky")) {
        String base = fileId.substring(0, fileId.length() - 4);
        if (!changeByFile.containsKey(base + ".scm") || !changeByFile.containsKey(base + ".bky")) {
          errors.add(fileId + ": a new Screen must be created as a .scm + .bky pair together.");
        }
      } else if (!fileId.startsWith("assets/")) {
        errors.add(fileId + ": new files may only be a Screen pair or a file under assets/.");
      }
    }
    if (!errors.isEmpty()) return errors;

    // Validate .scm contents first and collect each screen's component names,
    // so .bky reference checks can use the new design when it is in the plan.
    Map<String, Set<String>> screenComponents = new HashMap<>();
    for (Map.Entry<String, JSONObject> entry : changeByFile.entrySet()) {
      String fileId = entry.getKey();
      if (!fileId.endsWith(".scm")) continue;
      String oldContent = existingFiles.contains(fileId)
          ? readFileQuietly(userId, projectId, fileId) : null;
      screenComponents.put(fileId,
          validateScm(fileId, entry.getValue().getString("content"), oldContent,
              userId, projectId, errors));
    }

    for (Map.Entry<String, JSONObject> entry : changeByFile.entrySet()) {
      String fileId = entry.getKey();
      if (!fileId.endsWith(".bky")) continue;
      String scmFileId = fileId.substring(0, fileId.length() - 4) + ".scm";
      Set<String> names = screenComponents.get(scmFileId);
      String oldContent = existingFiles.contains(fileId)
          ? readFileQuietly(userId, projectId, fileId) : null;
      if (names == null) {
        // The .scm is not in this plan: read the existing design for reference checks.
        String scmContent = existingFiles.contains(scmFileId)
            ? readFileQuietly(userId, projectId, scmFileId) : null;
        names = scmContent == null ? null : componentNames(scmContent);
      }
      validateBky(fileId, entry.getValue().getString("content"), oldContent, names,
          userId, projectId, errors);
    }

    // Diff-size guard: a replace may not delete more than half of the user's
    // existing blocks/components unless they asked for a rewrite.
    if (!rewriteRequested(userText)) {
      for (Map.Entry<String, JSONObject> entry : changeByFile.entrySet()) {
        String fileId = entry.getKey();
        if (!"replace".equals(entry.getValue().optString("action"))) continue;
        String oldContent = readFileQuietly(userId, projectId, fileId);
        if (oldContent == null || oldContent.isEmpty()) continue;
        String newContent = entry.getValue().getString("content");
        if (fileId.endsWith(".scm")) {
          int oldCount = countComponents(oldContent);
          int newCount = countComponents(newContent);
          if (oldCount > 0 && newCount * 2 < oldCount) {
            errors.add(fileId + ": this would delete more than half of the screen's "
                + "components (" + oldCount + " -> " + newCount + "). Say so explicitly "
                + "if you want a rewrite.");
          }
        } else if (fileId.endsWith(".bky")) {
          int oldCount = countBlocks(oldContent);
          int newCount = countBlocks(newContent);
          if (oldCount > 0 && newCount * 2 < oldCount) {
            errors.add(fileId + ": this would delete more than half of the screen's "
                + "blocks (" + oldCount + " -> " + newCount + "). Say so explicitly "
                + "if you want a rewrite.");
          }
        }
      }
    }
    return errors;
  }

  // ---- .scm ----------------------------------------------------------------

  /** Validates one .scm file; returns the set of component $Names it defines. */
  private Set<String> validateScm(String fileId, String content, String oldContent,
      String userId, long projectId, List<String> errors) {
    Set<String> names = new HashSet<>();
    JSONObject json = unwrapScm(fileId, content, errors);
    if (json == null) return names;
    JSONObject properties = json.optJSONObject("Properties");
    if (properties == null) {
      errors.add(fileId + ": .scm JSON has no \"Properties\" object.");
      return names;
    }
    if (!properties.has("$Name")) {
      errors.add(fileId + ": .scm Properties has no \"$Name\".");
    }
    if (!"Form".equals(properties.optString("$Type", null))) {
      errors.add(fileId + ": .scm Properties \"$Type\" must be \"Form\".");
    }
    if (!properties.has("$Version")) {
      errors.add(fileId + ": .scm Properties has no \"$Version\".");
    }

    // Grandfathered state from the current file, keyed by component $Name.
    Map<String, JSONObject> oldByName = new HashMap<>();
    if (oldContent != null) {
      JSONObject oldJson = unwrapScmQuietly(oldContent);
      if (oldJson != null) {
        collectComponents(oldJson.optJSONObject("Properties"), oldByName);
      }
    }

    Set<String> seenNames = new HashSet<>();
    Set<String> seenUuids = new HashSet<>();
    validateComponent(fileId, properties, oldByName, seenNames, seenUuids,
        userId, projectId, errors, true);
    names.addAll(seenNames);
    return names;
  }

  private void validateComponent(String fileId, JSONObject component,
      Map<String, JSONObject> oldByName, Set<String> seenNames, Set<String> seenUuids,
      String userId, long projectId, List<String> errors, boolean isForm) {
    String name = component.optString("$Name", null);
    String type = component.optString("$Type", null);
    if (name == null || name.isEmpty()) {
      errors.add(fileId + ": a component is missing \"$Name\".");
      return;
    }
    if (!seenNames.add(name)) {
      errors.add(fileId + ": duplicate component name \"" + name + "\".");
    }
    String uuid = component.optString("Uuid", null);
    if (uuid != null && !seenUuids.add(uuid)) {
      errors.add(fileId + ": duplicate Uuid \"" + uuid + "\" (component \"" + name + "\").");
    }
    if (type == null || type.isEmpty()) {
      errors.add(fileId + ": component \"" + name + "\" is missing \"$Type\".");
      return;
    }
    JSONObject old = oldByName.get(name);
    JSONObject desc = tools.getDescriptor(userId, projectId, type);
    if (desc == null) {
      // The Form itself is not in the generated catalogue in some builds;
      // never reject the whole screen for that — only its children are checked.
      if (!isForm) {
        errors.add(fileId + ": component \"" + name + "\" has unknown type \"" + type + "\".");
      }
    } else {
      if (!isForm) {
        String version = component.optString("$Version", null);
        if (version == null) {
          errors.add(fileId + ": component \"" + name + "\" is missing \"$Version\".");
        } else if (!version.equals(desc.optString("version", ""))
            && (old == null || !version.equals(old.optString("$Version", "")))) {
          errors.add(fileId + ": component \"" + name + "\" has $Version \"" + version
              + "\" but the catalogue says \"" + desc.optString("version", "") + "\".");
        }
      }
      // A .scm property is valid when it is in the descriptor's "properties"
      // (Designer properties) OR its "blockProperties": Width/Height live
      // only in "blockProperties", yet MIT's own .scm fixtures set
      // "Width":"80" on a Button. The .bky check below already uses this
      // same union.
      Set<String> knownProps = propertyNames(desc);
      knownProps.addAll(blockPropertyNames(desc));
      String[] keys = JSONObject.getNames(component);
      if (keys != null) {
        for (String key : keys) {
          if (STRUCTURAL_KEYS.contains(key)) continue;
          if (!knownProps.contains(key)
              && (old == null || !old.has(key))) {
            errors.add(fileId + ": component \"" + name + "\" has unknown property \"" + key
                + "\" for type \"" + type + "\".");
          }
        }
      }
    }
    JSONArray children = component.optJSONArray("$Components");
    if (children != null) {
      for (int i = 0; i < children.length(); i++) {
        JSONObject child = children.optJSONObject(i);
        if (child == null) {
          errors.add(fileId + ": component \"" + name + "\" has a malformed child entry.");
          continue;
        }
        validateComponent(fileId, child, oldByName, seenNames, seenUuids,
            userId, projectId, errors, false);
      }
    }
  }

  private static Set<String> propertyNames(JSONObject desc) {
    Set<String> result = new HashSet<>();
    JSONArray props = desc.optJSONArray("properties");
    if (props != null) {
      for (int i = 0; i < props.length(); i++) {
        result.add(props.getJSONObject(i).optString("name", ""));
      }
    }
    return result;
  }

  private static Set<String> blockPropertyNames(JSONObject desc) {
    Set<String> result = new HashSet<>();
    JSONArray props = desc.optJSONArray("blockProperties");
    if (props != null) {
      for (int i = 0; i < props.length(); i++) {
        result.add(props.getJSONObject(i).optString("name", ""));
      }
    }
    return result;
  }

  private static Set<String> eventNames(JSONObject desc) {
    Set<String> result = new HashSet<>();
    JSONArray events = desc.optJSONArray("events");
    if (events != null) {
      for (int i = 0; i < events.length(); i++) {
        result.add(events.getJSONObject(i).optString("name", ""));
      }
    }
    return result;
  }

  private static Set<String> methodNames(JSONObject desc) {
    Set<String> result = new HashSet<>();
    JSONArray methods = desc.optJSONArray("methods");
    if (methods != null) {
      for (int i = 0; i < methods.length(); i++) {
        result.add(methods.getJSONObject(i).optString("name", ""));
      }
    }
    return result;
  }

  /** Extracts the JSON object from a .scm wrapper, reporting errors. */
  private JSONObject unwrapScm(String fileId, String content, List<String> errors) {
    String trimmed = content.trim();
    if (!trimmed.startsWith(SCM_PREFIX) || !trimmed.endsWith(SCM_SUFFIX)) {
      errors.add(fileId + ": .scm must be wrapped as #|\\n$JSON\\n{...}\\n|#.");
      return null;
    }
    String jsonText = trimmed.substring(SCM_PREFIX.length(),
        trimmed.length() - SCM_SUFFIX.length());
    try {
      return new JSONObject(jsonText);
    } catch (Exception e) {
      errors.add(fileId + ": .scm JSON does not parse: " + e.getMessage());
      return null;
    }
  }

  private JSONObject unwrapScmQuietly(String content) {
    try {
      String trimmed = content.trim();
      if (!trimmed.startsWith(SCM_PREFIX) || !trimmed.endsWith(SCM_SUFFIX)) return null;
      return new JSONObject(trimmed.substring(SCM_PREFIX.length(),
          trimmed.length() - SCM_SUFFIX.length()));
    } catch (Exception e) {
      return null;
    }
  }

  private static void collectComponents(JSONObject properties, Map<String, JSONObject> out) {
    if (properties == null) return;
    if (properties.has("$Name")) {
      out.put(properties.optString("$Name", ""), properties);
    }
    JSONArray children = properties.optJSONArray("$Components");
    if (children != null) {
      for (int i = 0; i < children.length(); i++) {
        collectComponents(children.optJSONObject(i), out);
      }
    }
  }

  /** All component $Names defined by a .scm file (empty when unparseable). */
  private Set<String> componentNames(String scmContent) {
    Set<String> names = new HashSet<>();
    JSONObject json = unwrapScmQuietly(scmContent);
    if (json == null) return names;
    Map<String, JSONObject> byName = new HashMap<>();
    collectComponents(json.optJSONObject("Properties"), byName);
    names.addAll(byName.keySet());
    return names;
  }

  private int countComponents(String scmContent) {
    return componentNames(scmContent).size();
  }

  // ---- .bky ----------------------------------------------------------------

  private void validateBky(String fileId, String content, String oldContent,
      Set<String> componentNames, String userId, long projectId, List<String> errors) {
    if (content == null || content.trim().isEmpty()) {
      return; // an empty .bky is valid
    }
    Document doc = parseXml(fileId, content, errors);
    if (doc == null) return;
    Element root = doc.getDocumentElement();
    if (!"xml".equals(root.getTagName())) {
      errors.add(fileId + ": .bky root element must be <xml>.");
      return;
    }
    NodeList blocks = doc.getElementsByTagName("block");
    for (int i = 0; i < blocks.getLength(); i++) {
      Element block = (Element) blocks.item(i);
      String type = block.getAttribute("type");
      if (type == null || type.isEmpty()) {
        errors.add(fileId + ": a block has no type.");
        continue;
      }
      if (CORE_BLOCK_TYPES.contains(type)) continue;
      if (!COMPONENT_BLOCK_TYPES.contains(type)) {
        errors.add(fileId + ": unknown block type \"" + type + "\".");
        continue;
      }
      validateComponentBlock(fileId, block, type, componentNames, userId, projectId, errors);
    }
  }

  private void validateComponentBlock(String fileId, Element block, String type,
      Set<String> componentNames, String userId, long projectId, List<String> errors) {
    NodeList mutations = block.getElementsByTagName("mutation");
    if (mutations.getLength() == 0) {
      errors.add(fileId + ": " + type + " block has no <mutation> naming its component.");
      return;
    }
    Element mutation = (Element) mutations.item(0);
    String componentType = mutation.getAttribute("component_type");
    String instanceName = mutation.getAttribute("instance_name");
    if (componentType == null || componentType.isEmpty()
        || instanceName == null || instanceName.isEmpty()) {
      errors.add(fileId + ": " + type + " block mutation must name component_type and instance_name.");
      return;
    }
    if (componentNames != null && !componentNames.contains(instanceName)) {
      errors.add(fileId + ": block refers to component \"" + instanceName
          + "\", which is not in the screen design.");
    }
    JSONObject desc = tools.getDescriptor(userId, projectId, componentType);
    if (desc == null) {
      errors.add(fileId + ": block refers to unknown component type \"" + componentType + "\".");
      return;
    }
    if ("component_event".equals(type)) {
      String event = mutation.getAttribute("event_name");
      if (event != null && !event.isEmpty() && !eventNames(desc).contains(event)) {
        errors.add(fileId + ": component \"" + instanceName + "\" has no event \"" + event + "\".");
      }
    } else if ("component_method".equals(type)) {
      String method = mutation.getAttribute("method_name");
      if (method != null && !method.isEmpty() && !methodNames(desc).contains(method)) {
        errors.add(fileId + ": component \"" + instanceName + "\" has no method \"" + method + "\".");
      }
    } else if ("component_set_get".equals(type)) {
      String property = mutation.getAttribute("property_name");
      if (property != null && !property.isEmpty()
          && !blockPropertyNames(desc).contains(property)
          && !propertyNames(desc).contains(property)) {
        errors.add(fileId + ": component \"" + instanceName + "\" has no property \"" + property + "\".");
      }
    }
  }

  private Document parseXml(String fileId, String content, List<String> errors) {
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      factory.setXIncludeAware(false);
      factory.setExpandEntityReferences(false);
      DocumentBuilder builder = factory.newDocumentBuilder();
      return builder.parse(new InputSource(new StringReader(content)));
    } catch (Exception e) {
      errors.add(fileId + ": .bky is not well-formed XML: " + e.getMessage());
      return null;
    }
  }

  private int countBlocks(String bkyContent) {
    if (bkyContent == null || bkyContent.trim().isEmpty()) return 0;
    try {
      DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
      factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
      factory.setXIncludeAware(false);
      factory.setExpandEntityReferences(false);
      Document doc = factory.newDocumentBuilder().parse(
          new InputSource(new ByteArrayInputStream(
              bkyContent.getBytes(StandardCharsets.UTF_8))));
      return doc.getElementsByTagName("block").getLength();
    } catch (Exception e) {
      return 0;
    }
  }

  private String readFileQuietly(String userId, long projectId, String fileId) {
    try {
      return storageIo.downloadFile(userId, projectId, fileId, StorageUtil.DEFAULT_CHARSET);
    } catch (Exception e) {
      LOG.warning("AgentValidator could not read " + fileId + " for project " + projectId);
      return null;
    }
  }

  private static boolean rewriteRequested(String userText) {
    if (userText == null) return false;
    String text = userText.toLowerCase();
    return text.contains("rewrite") || text.contains("start over")
        || text.contains("from scratch") || text.contains("rebuild")
        || text.contains("redesign") || text.contains("replace everything")
        || text.contains("delete everything");
  }
}
