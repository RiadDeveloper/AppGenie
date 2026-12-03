// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.editor.blocks.BlocklyPanel;
import com.google.appinventor.common.version.GitBuildId;
import com.google.appinventor.shared.rpc.user.Config;
import com.google.common.base.Strings;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;

public class AboutAction implements Command {
  @Override
  public void execute() {
    final DialogBox db = new DialogBox(false, true);
    db.setStylePrimaryName("about-dialog");
    db.setGlassEnabled(true);
    db.setAnimationEnabled(true);

    FlowPanel dialogBody = new FlowPanel();
    dialogBody.setStyleName("about-dialog-body");

    Label title = new Label("About AppGenie");
    title.setStyleName("about-dialog-title");

    FlowPanel content = new FlowPanel();
    content.setStyleName("about-dialog-content");

    String html = MESSAGES.gitBuildId(GitBuildId.getDate(), GitBuildId.getVersion()) +
        "<BR/>Use Companion: " + BlocklyPanel.getCompVersion();
    Config config = Ode.getInstance().getSystemConfig();
    String releaseNotesUrl = config.getReleaseNotesUrl();
    if (!Strings.isNullOrEmpty(releaseNotesUrl)) {
      html += "<BR/><BR/>Please see <a href=\"" + releaseNotesUrl +
          "\" target=\"_blank\">release notes</a>";
    }
    String tosUrl = config.getTosUrl();
    if (!Strings.isNullOrEmpty(tosUrl)) {
      html += "<BR/><BR/><a href=\"" + tosUrl +
          "\" target=\"_blank\">" + MESSAGES.privacyTermsLink() + "</a>";
    }
    HTML message = new HTML(html);
    content.add(message);

    FlowPanel footer = new FlowPanel();
    footer.setStyleName("about-dialog-footer");

    TextButton ok = new TextButton("OK");
    ok.addStyleName("about-dialog-button");
    ok.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        db.hide();
      }
    });

    footer.add(ok);
    dialogBody.add(title);
    dialogBody.add(content);
    dialogBody.add(footer);

    db.setWidget(dialogBody);
    db.center();
    db.show();
  }
}
