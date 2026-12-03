// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023-2025 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.wizards;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.OdeAsyncCallback;
import com.google.appinventor.client.explorer.commands.ChainableCommand;
import com.google.appinventor.client.tracking.Tracking;
import com.google.appinventor.client.widgets.LabeledTextBox;
import com.google.appinventor.client.widgets.Validator;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Window;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.ui.HTML;

public class AppStoreSettingsDialog {
  interface AppStoreSettingsDialogUiBinder extends UiBinder<Dialog, AppStoreSettingsDialog> {}

  private static final AppStoreSettingsDialogUiBinder UI_BINDER =
      GWT.create(AppStoreSettingsDialogUiBinder.class);

  private Command next;

  @UiField Dialog settingsDialog;
  @UiField LabeledTextBox appleIdTextbox;
  @UiField(provided = true) LabeledTextBox passwordTextbox =
      new LabeledTextBox("App Specific Password", true);
  @UiField LabeledTextBox shortNameTextbox;
  @UiField TextButton okButton;
  @UiField TextButton cancelButton;
  @UiField TextButton closeButton;
  @UiField TextButton togglePasswordBtn;
  @UiField HTML headerIcon;
  @UiField HTML footerIcon;
  @UiField HTML descriptionHtml;

  private boolean passwordVisible = false;

  /**
   * Create a new dialog for configuring App Store connections.
   */
  public AppStoreSettingsDialog() {
    UI_BINDER.createAndBindUi(this);
    
    headerIcon.setHTML("<svg width=\"20\" height=\"20\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><rect x=\"3\" y=\"11\" width=\"18\" height=\"11\" rx=\"2\" ry=\"2\"></rect><path d=\"M7 11V7a5 5 0 0 1 10 0v4\"></path></svg>");
    footerIcon.setHTML("<svg width=\"14\" height=\"14\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"2.5\" stroke-linecap=\"round\" stroke-linejoin=\"round\"><path d=\"M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z\"></path><polyline points=\"9 11 12 14 15 10\"></polyline></svg>");
    descriptionHtml.setHTML("Connect your Apple Developer account to securely manage your application deployments and metadata syncing. <a href=\"/reference/other/build-ios-apps.html\" target=\"_blank\">More information</a>");
    
    appleIdTextbox.setValidator(new Validator() {
      @Override
      public boolean validate(String value) {
        return value.contains("@");
      }

      @Override
      public String getErrorMessage() {
        return "Please enter a valid email address corresponding to your Apple ID.";
      }
    });
  }

  /**
   * Create a new dialog for configuring App Store connections. The {@code next}
   * command will be run if the user clicks the OK button.
   *
   * @param next the command to run on completing the dialog
   */
  public AppStoreSettingsDialog(Command next) {
    this();
    this.next = next;
  }

  public void show() {
    settingsDialog.center();
  }

  @UiHandler("cancelButton")
  public void cancel(@SuppressWarnings("unused") ClickEvent e) {
    settingsDialog.hide();
  }

  @UiHandler("closeButton")
  public void close(@SuppressWarnings("unused") ClickEvent e) {
    settingsDialog.hide();
  }

  @UiHandler("togglePasswordBtn")
  public void togglePassword(@SuppressWarnings("unused") ClickEvent e) {
    passwordVisible = !passwordVisible;
    if (passwordVisible) {
      passwordTextbox.getTextBox().getElement().setAttribute("type", "text");
      togglePasswordBtn.setFaIcon("\uf070"); // eye-slash
    } else {
      passwordTextbox.getTextBox().getElement().setAttribute("type", "password");
      togglePasswordBtn.setFaIcon("\uf06e"); // eye
    }
  }

  /**
   * Submit the settings form.
   *
   * @param e the click event
   */
  @UiHandler("okButton")
  public void submit(@SuppressWarnings("unused") ClickEvent e) {
    if (!appleIdTextbox.validate()) {
      Window.alert("You must specify your Apple ID to continue.");
      return;
    }
    if (passwordTextbox.getText().isEmpty()) {
      Window.alert("You must provide your app-specific password for MIT App Inventor.");
      return;
    }
    String content = appleIdTextbox.getText() + "\n" + passwordTextbox.getText() + "\n";
    if (!shortNameTextbox.getText().isEmpty()) {
      content += shortNameTextbox.getText() + "\n";
    }
    okButton.setEnabled(false);
    Ode.getInstance().getUserInfoService()
        .storeAppStoreSettings(content, new OdeAsyncCallback<Void>() {
          @Override
          public void onSuccess(Void result) {
            okButton.setEnabled(true);
            settingsDialog.hide();
            if (next != null) {
              next.execute();
            }
          }

          @Override
          public void onFailure(Throwable caught) {
            okButton.setEnabled(true);
            super.onFailure(caught);
          }
        });
  }
}
