// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.shared.rpc.agent;

import com.google.appinventor.shared.rpc.InvalidSessionException;
import com.google.appinventor.shared.rpc.ServerLayout;
import com.google.gwt.user.client.rpc.RemoteService;
import com.google.gwt.user.client.rpc.RemoteServiceRelativePath;
import java.util.List;

/**
 * RPC service for the per-project AI agent chat. The server applies every
 * change itself (via StorageIo); the client only displays results and
 * reloads the editors the server changed.
 */
@RemoteServiceRelativePath(ServerLayout.AGENT_SERVICE)
public interface AgentService extends RemoteService {
  // Sends one user message; returns the agent reply + what changed.
  AgentReply sendMessage(String sessionId, long projectId, String message)
      throws InvalidSessionException;
  // Loads the stored chat history for a project (empty list if none yet).
  List<AgentChatMessage> getHistory(String sessionId, long projectId)
      throws InvalidSessionException;
  // Whether the server has a model configured (so the client can show setup help).
  boolean isConfigured(String sessionId);
}
