// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.shared.rpc.agent;

import com.google.gwt.user.client.rpc.IsSerializable;
import java.util.List;

/**
 * What the agent sends back for one user message: short human text plus
 * a summary of the project changes it applied (if any).
 */
public class AgentReply implements IsSerializable {
  public String reply;              // short human text for the chat
  public List<String> appliedChanges; // e.g. "Screen1.scm: added Button1"
  public List<String> warnings;       // non-fatal notes (e.g. "assumed a vertical layout")

  public AgentReply() {} // GWT needs a no-arg constructor

  public AgentReply(String reply, List<String> appliedChanges, List<String> warnings) {
    this.reply = reply;
    this.appliedChanges = appliedChanges;
    this.warnings = warnings;
  }
}
