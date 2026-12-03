// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.actions;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Event;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.VerticalPanel;

public class ShowShortcutsAction implements Command {

    private DialogBox db;

    public ShowShortcutsAction() {
        db = new DialogBox(true, false);
        db.setStyleName("shortcuts-dialog");
        db.setGlassEnabled(true);
        db.setAnimationEnabled(true);

        shortcutKeyHandler();
    }

    @Override
    public void execute() {
        FlowPanel dialogBody = new FlowPanel();
        dialogBody.setStyleName("shortcuts-dialog-body");

        Label title = new Label("Keyboard shortcuts");
        title.setStyleName("shortcuts-dialog-title");
        dialogBody.add(title);

        FlowPanel scrollWrapper = new FlowPanel();
        scrollWrapper.setStyleName("shortcuts-dialog-scroll-wrapper");

        // Helper to add shortcut rows
        addShortcutRow(scrollWrapper, "Create new project", "Alt + Shift + N");
        addShortcutRow(scrollWrapper, "Import project (.aia)", "Alt + Shift + I");
        addShortcutRow(scrollWrapper, "Rename project", "Alt + R");
        addShortcutRow(scrollWrapper, "Delete project", "Alt + Shift + X");
        addShortcutRow(scrollWrapper, "Add new screen", "Alt + N");
        addShortcutRow(scrollWrapper, "Import screen (.ais)", "Alt + I");
        addShortcutRow(scrollWrapper, "Copy screen", "Alt + C");
        addShortcutRow(scrollWrapper, "Delete screen", "Alt + X");

        dialogBody.add(scrollWrapper);

        FlowPanel footer = new FlowPanel();
        footer.setStyleName("shortcuts-dialog-footer");

        TextButton okButton = new TextButton("Ok");
        okButton.setStyleName("shortcut-ok-button");
        okButton.addClickHandler(event -> db.hide());
        footer.add(okButton);

        dialogBody.add(footer);

        db.setWidget(dialogBody);
        db.center();
        db.show();
        okButton.setFocus(true);
    }

    private void addShortcutRow(FlowPanel container, String labelText, String keysText) {
        FlowPanel row = new FlowPanel();
        row.setStyleName("shortcuts-row");

        Label label = new Label(labelText);
        label.setStyleName("shortcut-label");

        Label keys = new Label(keysText);
        keys.setStyleName("shortcut-keys");

        row.add(label);
        row.add(keys);
        container.add(row);
    }

    private void shortcutKeyHandler() {
        Event.addNativePreviewHandler(new Event.NativePreviewHandler() {
            @Override
            public void onPreviewNativeEvent(Event.NativePreviewEvent event) {
                NativeEvent nativeEvent = event.getNativeEvent();
                if (event.getTypeInt() == Event.ONKEYDOWN) {
                    if (nativeEvent.getKeyCode() == 191 && nativeEvent.getAltKey()) {
                        shortcutPressed();
                    }
                    if (nativeEvent.getKeyCode() == KeyCodes.KEY_ESCAPE) {
                        escPressed();
                    }
                }
            }
        });
    }

    private void shortcutPressed() {
      if (!db.isShowing()) {
          execute();
      }
    }

    private void escPressed() {
      if (db.isShowing()) {
        db.hide();
      }      
    }
}