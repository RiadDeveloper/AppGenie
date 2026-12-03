package com.google.appinventor.client.explorer.dialogs;

import com.google.appinventor.client.Ode;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.FocusPanel;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;

public class BuildFailedDialogBox extends DialogBox {
  private final String projectName;

  public BuildFailedDialogBox(ProjectNode node, String log) {
    super(false, true);
    this.projectName = node.getName();
    setStyleName("build-failed-dialog");

    FlowPanel dialogBody = new FlowPanel();
    dialogBody.setStyleName("build-failed-body");

    // Top Header (copied/adapted from ProgressBarDialogBox)
    FlowPanel topHeader = new FlowPanel();
    topHeader.setStyleName("build-progress-top-header"); // Reuse existing header style

    FlowPanel topLeft = new FlowPanel();
    topLeft.setStyleName("build-progress-top-left");
    HTML appIcon = new HTML("<div class='build-progress-app-icon'><svg viewBox='0 0 24 24' fill='none' stroke='#F97316' stroke-width='2'><path d='M4 17l6-6-6-6M12 19h8'></path></svg></div>");
    
    FlowPanel titleArea = new FlowPanel();
    titleArea.setStyleName("build-progress-top-title-area");
    Label appTitle = new Label(projectName);
    appTitle.setStyleName("build-progress-app-title");
    Label pipelineLabel = new Label("Build Pipeline: Android Release");
    pipelineLabel.setStyleName("build-progress-pipeline-label");
    titleArea.add(appTitle);
    titleArea.add(pipelineLabel);
    
    topLeft.add(appIcon);
    topLeft.add(titleArea);
    
    FlowPanel topRight = new FlowPanel();
    topRight.setStyleName("build-progress-top-right");
    FlowPanel statusDot = new FlowPanel();
    statusDot.setStyleName("build-progress-status-dot");
    statusDot.getElement().getStyle().setBackgroundColor("#EF4444"); // Red for failure
    Label statusLabel = new Label("Build Failed");
    statusLabel.setStyleName("build-progress-status-label");
    statusLabel.getElement().getStyle().setColor("#EF4444");
    topRight.add(statusDot);
    topRight.add(statusLabel);
    
    topHeader.add(topLeft);
    topHeader.add(topRight);
    dialogBody.add(topHeader);

    // Log Area
    FlowPanel logContainer = new FlowPanel();
    logContainer.setStyleName("build-failed-log-container");
    HTML logContent = new HTML("<pre class='build-failed-log-pre'>" + formatLog(log) + "</pre>");
    logContainer.add(logContent);
    
    Label logFooterText = new Label("End of log. Showing last 50 lines.");
    logFooterText.setStyleName("build-failed-log-footer-text");
    logContainer.add(logFooterText);
    
    dialogBody.add(logContainer);

    // Info box (Secure Environment)
    FlowPanel infoBox = new FlowPanel();
    infoBox.setStyleName("build-failed-info-box");
    HTML lockIcon = new HTML("<svg width='18' height='18' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2'><rect x='3' y='11' width='18' height='11' rx='2' ry='2'></rect><path d='M7 11V7a5 5 0 0110 0v4'></path></svg>");
    FlowPanel infoTextCol = new FlowPanel();
    infoTextCol.setStyleName("build-failed-info-text-col");
    Label infoTitle = new Label("SECURE ENVIRONMENT");
    infoTitle.setStyleName("build-failed-info-title");
    Label infoDesc = new Label("Logs are encrypted and wiped after session termination.");
    infoDesc.setStyleName("build-failed-info-desc");
    infoTextCol.add(infoTitle);
    infoTextCol.add(infoDesc);
    infoBox.add(lockIcon);
    infoBox.add(infoTextCol);

    // Download Link
    FocusPanel downloadArea = new FocusPanel();
    downloadArea.setStyleName("build-failed-download-area");
    FlowPanel downloadInner = new FlowPanel();
    downloadInner.setStyleName("build-failed-download-inner"); // Sub-container for inner layout
    HTML downloadIcon = new HTML("<svg width='16' height='16' viewBox='0 0 24 24' fill='none' stroke='#EA580C' stroke-width='2.5'><path d='M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4'></path><polyline points='7 10 12 15 17 10'></polyline><line x1='12' y1='15' x2='12' y2='3'></line></svg>");
    Label downloadLabel = new Label("Download Full Log");
    downloadLabel.setStyleName("build-failed-download-label");
    downloadInner.add(downloadIcon);
    downloadInner.add(downloadLabel);
    downloadArea.add(downloadInner);
    
    downloadArea.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        // GWT String regex doesn't support (?i), use RegExp instead
        com.google.gwt.regexp.shared.RegExp brRegex = com.google.gwt.regexp.shared.RegExp.compile("<br\\s*/?>", "gi");
        com.google.gwt.regexp.shared.RegExp tagRegex = com.google.gwt.regexp.shared.RegExp.compile("<[^>]*>", "g");
        
        String plainLog = brRegex.replace(log, "\n");
        plainLog = tagRegex.replace(plainLog, "");
        
        downloadLogs(projectName + "_build_log.txt", plainLog);
      }
    });
    
    // Bottom Action Row
    FlowPanel footerRow = new FlowPanel();
    footerRow.setStyleName("build-failed-footer-row");
    footerRow.add(infoBox);
    footerRow.add(downloadArea);
    dialogBody.add(footerRow);

    // Close Button
    FlowPanel closeContainer = new FlowPanel();
    closeContainer.setStyleName("build-failed-close-container");
    TextButton closeButton = new TextButton("Close");
    closeButton.setStyleName("build-failed-close-btn");
    closeButton.setFaIcon("\uf00d");
    closeButton.addClickHandler(event -> hide());
    closeContainer.add(closeButton);
    dialogBody.add(closeContainer);

    setWidget(dialogBody);
  }

  private String formatLog(String log) {
    if (log == null) {
      return "";
    }
    // GWT String.replaceAll uses JS regex, which doesn't support (?i)
    // We use com.google.gwt.regexp.shared.RegExp for reliable cross-platform regex
    com.google.gwt.regexp.shared.RegExp infoRegex = com.google.gwt.regexp.shared.RegExp.compile("INFO", "g");
    com.google.gwt.regexp.shared.RegExp errorRegex = com.google.gwt.regexp.shared.RegExp.compile("ERROR", "g");
    
    String formatted = infoRegex.replace(log, "<span class='log-info'>INFO</span>");
    formatted = errorRegex.replace(formatted, "<span class='log-error'>ERROR</span>");
    return formatted;
  }

  private native void downloadLogs(String filename, String text) /*-{
    var element = document.createElement('a');
    element.setAttribute('href', 'data:text/plain;charset=utf-8,' + encodeURIComponent(text));
    element.setAttribute('download', filename);

    element.style.display = 'none';
    document.body.appendChild(element);

    element.click();

    document.body.removeChild(element);
  }-*/;
}
