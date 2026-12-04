// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.shared.rpc.agent;

import com.google.gwt.user.client.rpc.IsSerializable;
import java.util.List;

/**
 * One message in an agent chat conversation, stored in the project's
 * {@code agent chat/conversation.json} file.
 */
public class AgentChatMessage implements IsSerializable {
  public String role;       // "user" | "agent"
  public String text;
  public long timestamp;
  public List<String> changeSummaries; // agent turns only, may be empty

  public AgentChatMessage() {} // GWT needs a no-arg constructor

  public AgentChatMessage(String role, String text, long timestamp,
      List<String> changeSummaries) {
    this.role = role;
    this.text = text;
    this.timestamp = timestamp;
    this.changeSummaries = changeSummaries;
  }
}
