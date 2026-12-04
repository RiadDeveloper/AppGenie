// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.shared.rpc.agent;

import com.google.gwt.user.client.rpc.AsyncCallback;
import java.util.List;

public interface AgentServiceAsync {
  void sendMessage(String sessionId, long projectId, String message,
      AsyncCallback<AgentReply> callback);
  void getHistory(String sessionId, long projectId,
      AsyncCallback<List<AgentChatMessage>> callback);
  void isConfigured(String sessionId, AsyncCallback<Boolean> callback);
}
