// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.ServletContext;

/**
 * Reads the agent configuration once at startup and builds the LLM provider.
 *
 * <p>Sources, in order: the {@code GEMINI_API_KEY} environment variable
 * overrides {@code WEB-INF/agent.properties} (keys {@code gemini.api.key},
 * {@code gemini.model}, {@code agent.mock}). With a key, the provider is a
 * {@link GeminiClient}; without a key it is a {@link MockLlmProvider} when
 * {@code agent.mock=true}, and null otherwise (agent not configured).
 *
 * <p>The key is never logged, never sent to the client and never committed —
 * see {@code agent.properties.sample} and the .gitignore entry.
 */
public final class AgentConfig {
  private static final Logger LOG = Logger.getLogger(AgentConfig.class.getName());

  public static final String PROPERTIES_PATH = "/WEB-INF/agent.properties";
  public static final String DEFAULT_MODEL = "gemini-3.5-flash-lite";

  private AgentConfig() {} // not to be instantiated

  /**
   * Builds the provider for this server, or null when the agent is not
   * configured (no key and mock mode off).
   */
  public static AgentLlmProvider createProvider(ServletContext servletContext) {
    Properties props = new Properties();
    if (servletContext != null) {
      try (InputStream in = servletContext.getResourceAsStream(PROPERTIES_PATH)) {
        if (in != null) {
          props.load(in);
        }
      } catch (IOException e) {
        LOG.log(Level.WARNING, "Could not read " + PROPERTIES_PATH, e);
      }
    }
    String apiKey = System.getenv("GEMINI_API_KEY");
    if (apiKey == null || apiKey.isEmpty()) {
      apiKey = props.getProperty("gemini.api.key", "").trim();
    }
    String model = props.getProperty("gemini.model", DEFAULT_MODEL).trim();
    if (model.isEmpty()) model = DEFAULT_MODEL;
    boolean mock = Boolean.parseBoolean(props.getProperty("agent.mock", "false").trim());

    if (apiKey != null && !apiKey.isEmpty()) {
      LOG.info("Agent configured: model=" + model);
      return new GeminiClient(apiKey, model);
    }
    if (mock) {
      LOG.info("Agent configured: model=mock (agent.mock=true, no API key)");
      return new MockLlmProvider();
    }
    LOG.info("Agent not configured (no Gemini API key; set GEMINI_API_KEY or "
        + "WEB-INF/agent.properties, or agent.mock=true for testing)");
    return null;
  }
}
