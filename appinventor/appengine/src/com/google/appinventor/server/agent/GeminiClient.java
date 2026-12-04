// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.server.agent;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Minimal Gemini generateContent client. No new dependencies:
 * java.net.http + org.json. The API key is sent in the
 * {@code x-goog-api-key} header; it is never logged and never put in a URL.
 */
public final class GeminiClient implements AgentLlmProvider {
  private static final String ENDPOINT =
      "https://generativelanguage.googleapis.com/v1beta/models/%s:generateContent";
  private final HttpClient http = HttpClient.newBuilder()
      .connectTimeout(Duration.ofSeconds(30)).build();
  private final String apiKey;
  private final String model;

  public GeminiClient(String apiKey, String model) {
    this.apiKey = apiKey;
    this.model = model;
  }

  /**
   * One request. {@code requestJson} is the full generateContent body
   * (contents + systemInstruction + tools + generationConfig). Returns the
   * raw response JSON.
   */
  @Override
  public JSONObject generate(JSONObject requestJson) throws Exception {
    HttpRequest req = HttpRequest.newBuilder()
        .uri(URI.create(String.format(ENDPOINT, model)))
        .header("Content-Type", "application/json")
        .header("x-goog-api-key", apiKey)   // key header; never logged, never in a URL
        .timeout(Duration.ofSeconds(120))
        .POST(HttpRequest.BodyPublishers.ofString(requestJson.toString()))
        .build();
    HttpResponse<String> res = http.send(req, HttpResponse.BodyHandlers.ofString());
    if (res.statusCode() == 429) {
      throw new RateLimitedException("Gemini rate limit reached — try again in a minute.");
    }
    if (res.statusCode() != 200) {
      throw new IllegalStateException("Gemini HTTP " + res.statusCode() + ": " + res.body());
    }
    return new JSONObject(res.body());
  }

  /** Extracts the text of the first candidate, or null when the turn is a tool call. */
  public static String firstText(JSONObject response) {
    JSONArray candidates = response.optJSONArray("candidates");
    if (candidates == null || candidates.length() == 0) return null;
    JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
    if (content == null) return null;
    JSONArray parts = content.optJSONArray("parts");
    if (parts == null) return null;
    StringBuilder out = new StringBuilder();
    for (int i = 0; i < parts.length(); i++) {
      String text = parts.getJSONObject(i).optString("text", null);
      if (text != null) out.append(text);
    }
    return out.length() == 0 ? null : out.toString();
  }

  /** Extracts the functionCall parts of the first candidate, if any. */
  public static JSONArray functionCalls(JSONObject response) {
    JSONArray result = new JSONArray();
    JSONArray candidates = response.optJSONArray("candidates");
    if (candidates == null || candidates.length() == 0) return result;
    JSONObject content = candidates.getJSONObject(0).optJSONObject("content");
    if (content == null) return result;
    JSONArray parts = content.optJSONArray("parts");
    if (parts == null) return result;
    for (int i = 0; i < parts.length(); i++) {
      JSONObject call = parts.getJSONObject(i).optJSONObject("functionCall");
      if (call != null) result.put(call);
    }
    return result;
  }

  /** The raw content object of the first candidate (for echoing back in the tool loop). */
  public static JSONObject firstContent(JSONObject response) {
    JSONArray candidates = response.optJSONArray("candidates");
    if (candidates == null || candidates.length() == 0) return null;
    return candidates.getJSONObject(0).optJSONObject("content");
  }

  public static final class RateLimitedException extends Exception {
    public RateLimitedException(String message) { super(message); }
  }
}
