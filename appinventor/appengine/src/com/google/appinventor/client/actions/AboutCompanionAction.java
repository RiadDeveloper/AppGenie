// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.editor.blocks.BlocklyPanel;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;

/**
 * Command for displaying information about the companion app.
 */
public class AboutCompanionAction implements Command {
  @Override
  public void execute() {
    final DialogBox db = new DialogBox(false, true);
    db.setStylePrimaryName("about-dialog");
    db.setGlassEnabled(true);
    db.setAnimationEnabled(true);

    FlowPanel dialogBody = new FlowPanel();
    dialogBody.setStyleName("about-dialog-body");

    Label title = new Label(MESSAGES.aboutCompanionDialogTitle());
    title.setStyleName("about-dialog-title");

    FlowPanel content = new FlowPanel();
    content.setStyleName("about-dialog-content");

    String downloadinfo = "";
    String qrCodeHtml = "";
    //noinspection ConstantValue
    if (!YaVersion.COMPANION_UPDATE_URL1.isEmpty()) {
      String baseUrl = GWT.getHostPageBaseURL();
      baseUrl = baseUrl.substring(0, baseUrl.length() - 1);  // strip trailing slash
      String url = baseUrl + YaVersion.COMPANION_UPDATE_URL1;
      downloadinfo = "<br/>\n<a href=" + url + ">" + MESSAGES.companionDownloadUrl(url) + "</a><br/>\n";
      qrCodeHtml = "<div class='about-dialog-qr-wrapper'>" + BlocklyPanel.getQRCode(url) + "</div>";
    }

    HTML versionMessage = new HTML(MESSAGES.companionVersion(BlocklyPanel.getCompVersion()) + downloadinfo + qrCodeHtml);
    content.add(versionMessage);

    FlowPanel footer = new FlowPanel();
    footer.setStyleName("about-dialog-footer");

    TextButton ok = new TextButton(MESSAGES.hdrClose());
    ok.addStyleName("about-dialog-button");
    ok.addClickHandler((e) -> db.hide());

    footer.add(ok);
    dialogBody.add(title);
    dialogBody.add(content);
    dialogBody.add(footer);

    db.setWidget(dialogBody);
    db.center();
    db.show();
  }
}
