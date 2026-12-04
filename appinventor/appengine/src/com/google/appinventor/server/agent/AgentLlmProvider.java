// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import org.json.JSONObject;

/**
 * One-shot interface to the language model behind the agent. Implementations
 * take the full Gemini {@code generateContent} request body and return the
 * raw response JSON, so the tool-calling loop in {@link AgentServiceImpl}
 * works the same way against the real API and against test doubles.
 */
public interface AgentLlmProvider {
  /**
   * Sends one {@code generateContent} request.
   *
   * @param requestJson the full request body: systemInstruction, contents,
   *     tools and generationConfig
   * @return the raw response JSON
   * @throws Exception on transport failure, an error status, or a rate limit
   *     (see {@link GeminiClient.RateLimitedException})
   */
  JSONObject generate(JSONObject requestJson) throws Exception;
}
