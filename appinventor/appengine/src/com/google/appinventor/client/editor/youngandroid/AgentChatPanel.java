// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2026 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.youngandroid;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.OdeAsyncCallback;
import com.google.appinventor.client.editor.ProjectEditor;
import com.google.appinventor.client.widgets.boxes.Box;
import com.google.appinventor.shared.rpc.InvalidSessionException;
import com.google.appinventor.shared.rpc.agent.AgentChatMessage;
import com.google.appinventor.shared.rpc.agent.AgentReply;
import com.google.appinventor.shared.rpc.agent.AgentService;
import com.google.appinventor.shared.rpc.agent.AgentServiceAsync;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.Style;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.event.dom.client.KeyDownHandler;
import com.google.gwt.http.client.Response;
import com.google.gwt.user.client.rpc.IncompatibleRemoteServiceException;
import com.google.gwt.user.client.rpc.StatusCodeException;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.DockPanel;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.ScrollPanel;
import com.google.gwt.user.client.ui.TextArea;

import java.util.List;
import java.util.logging.Logger;

/**
 * Right-side chat panel for the per-project AI agent.
 *
 * <p>Docks as the last child of {@code Ode.workColumns}, next to the console
 * panel. The user types a request in plain words; the agent builds or edits
 * the app on the server and the panel asks the project editor to reload any
 * screens the agent changed. The conversation is stored in the project
 * itself ({@code agent chat/conversation.json}) so it survives sessions.
 *
 * <p>The panel never writes project files itself: the server applies and
 * persists every change, the client only reloads the changed editors.
 */
public class AgentChatPanel extends Box {

  private static final Logger LOG = Logger.getLogger(AgentChatPanel.class.getName());

  // Web service for the AI agent. The shared RPC interfaces live in
  // com.google.appinventor.shared.rpc.agent (see the implementation plan).
  private final AgentServiceAsync agentService = GWT.create(AgentService.class);

  // Project this panel is currently showing the conversation for.
  private long projectId = 0;

  // UI elements
  private final FlowPanel messageList;
  private final ScrollPanel messagesScroll;
  private final FlowPanel inputPanel;
  private final TextArea messageInput;
  private final Button sendButton;
  private final Label setupHint;

  // The "Agent is working..." row currently shown, if any.
  private FlowPanel workingMessage = null;

  // True while a message is waiting for the agent's reply.
  private boolean sending = false;

  /**
   * Creates the panel. It starts hidden and empty; {@link #setProject(long)}
   * binds it to a project when one is opened.
   */
  public AgentChatPanel() {
    super(MESSAGES.agentChatPanelCaption(),
        200,    // height
        true,   // minimizable
        false,  // removable
        false,  // startMinimized
        false,  // bodyPadding
        false); // highlightCaption

    messageList = new FlowPanel();
    messageList.setStyleName("ode-AgentChatMessages");
    messagesScroll = new ScrollPanel(messageList);
    messagesScroll.setSize("100%", "100%");

    messageInput = new TextArea();
    messageInput.getElement().setAttribute("placeholder", MESSAGES.agentChatInputPlaceholder());
    messageInput.setVisibleLines(3);
    messageInput.addKeyDownHandler(new KeyDownHandler() {
      @Override
      public void onKeyDown(KeyDownEvent event) {
        // Enter sends; Shift+Enter inserts a newline.
        if (event.getNativeKeyCode() == KeyCodes.KEY_ENTER && !event.isShiftKeyDown()) {
          event.preventDefault();
          sendMessage();
        }
      }
    });

    sendButton = new Button(MESSAGES.agentChatSendButton());
    sendButton.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        sendMessage();
      }
    });

    inputPanel = new FlowPanel();
    inputPanel.setStyleName("ode-AgentChatInput");
    inputPanel.add(messageInput);
    inputPanel.add(sendButton);

    // Shown instead of the input box when the server has no model configured.
    setupHint = new Label(MESSAGES.agentChatNotConfigured());
    setupHint.setStyleName("ode-AgentChatSetupHint");
    setupHint.setVisible(false);

    DockPanel content = new DockPanel();
    content.setSize("100%", "100%");
    content.add(messagesScroll, DockPanel.CENTER);
    content.add(inputPanel, DockPanel.SOUTH);
    content.add(setupHint, DockPanel.SOUTH);

    setContent(content);
  }

  /**
   * Binds the panel to a project: clears the conversation shown so far and
   * loads that project's stored history. Does nothing when the panel is
   * already showing this project.
   *
   * @param projectId  the project to show the conversation for
   */
  public void setProject(long projectId) {
    if (this.projectId == projectId) {
      return;
    }
    this.projectId = projectId;
    messageList.clear();
    workingMessage = null;
    sending = false;
    setInputEnabled(true);
    inputPanel.setVisible(false);
    setupHint.setVisible(false);

    // The input box is only useful when the server has a model to talk to.
    agentService.isConfigured(Ode.getInstance().getSessionId(),
        new OdeAsyncCallback<Boolean>() {
          @Override
          public void onSuccess(Boolean configured) {
            if (configured != null && configured) {
              inputPanel.setVisible(true);
              loadHistory();
            } else {
              setupHint.setVisible(true);
            }
          }

          @Override
          public void onFailure(Throwable caught) {
            // Do not block the chat on a failed check; sending will surface
            // the real problem. Session problems are still reported.
            if (isSessionFailure(caught)) {
              super.onFailure(caught);
            }
            inputPanel.setVisible(true);
            loadHistory();
          }
        });
  }

  /**
   * Replaces the message list with the given stored history.
   *
   * @param history  the stored messages, oldest first; may be empty
   */
  public void setHistory(List<AgentChatMessage> history) {
    messageList.clear();
    workingMessage = null;
    if (history != null) {
      for (AgentChatMessage message : history) {
        boolean isUser = "user".equals(message.role);
        FlowPanel row = appendMessage(
            isUser ? MESSAGES.agentChatYouLabel() : MESSAGES.agentChatAgentLabel(),
            message.text, isUser);
        if (!isUser && message.changeSummaries != null) {
          for (String change : message.changeSummaries) {
            row.add(changeLabel(change));
          }
        }
      }
    }
    scrollMessagesToBottom();
  }

  // Sends the text in the input box to the agent.
  private void sendMessage() {
    if (sending || projectId == 0) {
      return;
    }
    final String text = messageInput.getText().trim();
    if (text.isEmpty()) {
      return;
    }
    sending = true;
    messageInput.setText("");
    setInputEnabled(false);
    appendMessage(MESSAGES.agentChatYouLabel(), text, true);
    workingMessage = appendMessage(MESSAGES.agentChatAgentLabel(),
        MESSAGES.agentChatWorking(), false);

    agentService.sendMessage(Ode.getInstance().getSessionId(), projectId, text,
        new OdeAsyncCallback<AgentReply>() {
          @Override
          public void onSuccess(AgentReply reply) {
            sending = false;
            setInputEnabled(true);
            removeWorkingMessage();
            appendAgentReply(reply);
            // The server already applied and saved the changes; reload the
            // editors for the screens it touched so the Designer and Blocks
            // views show the new state.
            ProjectEditor editor = Ode.getCurrentProjectEditor();
            if (editor instanceof YaProjectEditor) {
              ((YaProjectEditor) editor).reloadAgentChangedFiles(reply.appliedChanges);
            }
            messageInput.setFocus(true);
          }

          @Override
          public void onFailure(Throwable caught) {
            sending = false;
            setInputEnabled(true);
            removeWorkingMessage();
            if (isSessionFailure(caught)) {
              super.onFailure(caught);
              return;
            }
            // The failure is shown in the chat, not as a popup: the user can
            // just try again.
            String message = caught.getMessage();
            if (message != null
                && (message.contains("429")
                    || message.toLowerCase().contains("rate limit"))) {
              appendMessage(MESSAGES.agentChatAgentLabel(),
                  MESSAGES.agentChatRateLimited(), false);
            } else {
              appendMessage(MESSAGES.agentChatAgentLabel(),
                  MESSAGES.agentChatSendFailed(), false);
            }
            LOG.info("AgentChatPanel: send failed for project " + projectId
                + ": " + caught);
          }
        });
  }

  // Loads the stored conversation for the current project into the list.
  // A missing history just means an empty conversation.
  private void loadHistory() {
    agentService.getHistory(Ode.getInstance().getSessionId(), projectId,
        new OdeAsyncCallback<List<AgentChatMessage>>() {
          @Override
          public void onSuccess(List<AgentChatMessage> history) {
            setHistory(history);
          }

          @Override
          public void onFailure(Throwable caught) {
            if (isSessionFailure(caught)) {
              super.onFailure(caught);
              return;
            }
            LOG.info("AgentChatPanel: could not load chat history for project "
                + projectId + ": " + caught);
          }
        });
  }

  private void appendAgentReply(AgentReply reply) {
    FlowPanel message = appendMessage(MESSAGES.agentChatAgentLabel(), reply.reply, false);
    if (reply.appliedChanges != null) {
      for (String change : reply.appliedChanges) {
        message.add(changeLabel(change));
      }
    }
    if (reply.warnings != null) {
      for (String warning : reply.warnings) {
        Label warningLabel = new Label("\u2022 " + warning);
        warningLabel.setStyleName("ode-AgentChatMessage-warning");
        message.add(warningLabel);
      }
    }
    scrollMessagesToBottom();
  }

  private Label changeLabel(String change) {
    Label changeLabel = new Label("\u2022 " + change);
    changeLabel.setStyleName("ode-AgentChatMessage-change");
    return changeLabel;
  }

  private FlowPanel appendMessage(String role, String text, boolean isUser) {
    FlowPanel message = new FlowPanel();
    message.setStyleName("ode-AgentChatMessage");
    if (!isUser) {
      message.addStyleName("ode-AgentChatMessage-agent");
    }
    Label roleLabel = new Label(role);
    roleLabel.setStyleName("ode-AgentChatMessage-role");
    message.add(roleLabel);
    Label textLabel = new Label(text);
    textLabel.setStyleName("ode-AgentChatMessage-text");
    // Keep the line breaks the agent (or the user) typed.
    textLabel.getElement().getStyle().setWhiteSpace(Style.WhiteSpace.PRE_WRAP);
    message.add(textLabel);
    messageList.add(message);
    scrollMessagesToBottom();
    return message;
  }

  private void removeWorkingMessage() {
    if (workingMessage != null) {
      messageList.remove(workingMessage);
      workingMessage = null;
    }
  }

  private void setInputEnabled(boolean enabled) {
    messageInput.setEnabled(enabled);
    sendButton.setEnabled(enabled);
  }

  private void scrollMessagesToBottom() {
    Scheduler.get().scheduleDeferred(new Scheduler.ScheduledCommand() {
      @Override
      public void execute() {
        messagesScroll.scrollToBottom();
      }
    });
  }

  // Session failures (expired login, server upgrade) need the standard
  // handling; everything else is shown inline in the chat instead.
  private static boolean isSessionFailure(Throwable caught) {
    return caught instanceof InvalidSessionException
        || caught instanceof IncompatibleRemoteServiceException
        || (caught instanceof StatusCodeException
            && ((StatusCodeException) caught).getStatusCode()
                == Response.SC_PRECONDITION_FAILED);
  }
}
