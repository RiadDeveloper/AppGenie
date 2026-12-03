// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 AppGenie, All Rights reserved
// Released under the Apache License, Version 2.0

package com.google.appinventor.client.wizards;

import com.google.appinventor.client.ErrorReporter;
import com.google.appinventor.client.Ode;
import static com.google.appinventor.client.Ode.MESSAGES;
import com.google.appinventor.client.OdeAsyncCallback;
import com.google.appinventor.client.utils.Uploader;
import com.google.appinventor.client.widgets.TextButton;
import com.google.appinventor.shared.rpc.ServerLayout;
import com.google.appinventor.shared.rpc.UploadResponse;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ChangeHandler;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.FileUpload;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HorizontalPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Widget;

/**
 * Wizard for uploading an android.keystore file with a modern design.
 */
public class KeystoreUploadWizard extends Wizard {
  // Keystore extension
  private static final String KEYSTORE_EXTENSION = ".keystore";

  // ---------------------------------------------------------
  // UI Components & Fields
  // ---------------------------------------------------------

  interface KeystoreUploadWizardUiBinder extends UiBinder<FlowPanel, KeystoreUploadWizard> {}
  private static KeystoreUploadWizardUiBinder uiBinder = GWT.create(KeystoreUploadWizardUiBinder.class);

  @UiField FlowPanel container;
  @UiField FileUpload uploadWidget;
  @UiField TextButton chooseFileBtn;
  @UiField Label fileNameLabel;
  @UiField TextButton customCancelBtn;
  @UiField TextButton customUploadBtn;

  /**
   * Creates a new keystore upload wizard.
   */
  // ---------------------------------------------------------
  // Constructor & Initialization
  // ---------------------------------------------------------

  public KeystoreUploadWizard(final Command callbackAfterUpload) {
    super(MESSAGES.keystoreUploadWizardCaption(), true, false);

    // Phase 1: Materialize UI from Template
    FlowPanel root = uiBinder.createAndBindUi(this);
    addPage(root);

    // Phase 2: Structural Integrity & Identity Styles
    // This class name is the unique "HOOK" that allows CSS to find this specific dialog
    this.addStyleName("keystore-upload-wizard");
    configureWizardSurface();

    // Phase 3: Interactive Wiring
    bindCustomButtons(callbackAfterUpload);
    setupEventHandlers();
  }

  /**
   * Initializes structural bypass to allow for XML-only design control.
   */
  private void configureWizardSurface() {
    // 1. Hardware/Protocol Wiring (Must be in Java for server communication)
    uploadWidget.setName(ServerLayout.UPLOAD_USERFILE_FORM_ELEMENT);
    uploadWidget.getElement().setAttribute("accept", KEYSTORE_EXTENSION);

    // 2. Structural Bypass: We handle all buttons and layouts within the XML file.
    getButtonPanel().setVisible(false);
  }

  /**
   * Binds custom XML buttons to the internal Wizard state machine.
   */
  private void bindCustomButtons(final Command callbackAfterUpload) {
    // Link "Dismiss" button
    customCancelBtn.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        handleCancelClick();
      }
    });

    // Link "Upload" button
    customUploadBtn.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        handleOkClick();
      }
    });

    // Ensure the underlying Wizard machine knows our logic
    initFinishCommand(new Command() {
      @Override
      public void execute() {
        handleUpload(callbackAfterUpload);
      }
    });
  }

  // ---------------------------------------------------------
  // Event Handlers
  // ---------------------------------------------------------

  /**
   * Wire up event listeners for interactive components.
   */
  private void setupEventHandlers() {
    // Bridging: The custom 'chooseFileBtn' triggers the hidden system 'uploadWidget'
    chooseFileBtn.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        uploadWidget.click();
      }
    });

    // Reactive: Update UI labels immediately when a user selects a file
    uploadWidget.addChangeHandler(new ChangeHandler() {
      @Override
      public void onChange(ChangeEvent event) {
        handleFileSelection();
      }
    });
  }

  /**
   * Sanitizes and displays the selected filename in the UI.
   */
  private void handleFileSelection() {
    String filename = uploadWidget.getFilename();
    if (filename != null && !filename.isEmpty()) {
      // Extract basename (handling varied browser path reporting)
      if (filename.contains("\\")) {
        filename = filename.substring(filename.lastIndexOf("\\") + 1);
      } else if (filename.contains("/")) {
        filename = filename.substring(filename.lastIndexOf("/") + 1);
      }
      fileNameLabel.setText(filename);
    } else {
      fileNameLabel.setText("No file chosen");
    }
  }

  // ---------------------------------------------------------
  // Wizard Execution Logic
  // ---------------------------------------------------------

  /**
   * Orchestrates the actual file upload process to the server.
   * 
   * @param callbackAfterUpload Command to run upon a successful synchronization.
   */
  private void handleUpload(final Command callbackAfterUpload) {
    String filename = uploadWidget.getFilename();

    // Guard: Ensure we are actually uploading a keystore file
    if (filename.endsWith(KEYSTORE_EXTENSION)) {
      // Construct the destination URL for the user's keystore file
      String uploadUrl = ServerLayout.getModuleBaseURL() + ServerLayout.UPLOAD_SERVLET + "/" +
          ServerLayout.UPLOAD_USERFILE + "/" + StorageUtil.ANDROID_KEYSTORE_FILENAME;

      // Execute the async upload
      Uploader.getInstance().upload(uploadWidget, uploadUrl,
          new OdeAsyncCallback<UploadResponse>(MESSAGES.keystoreUploadError()) {
            @Override
            public void onSuccess(UploadResponse uploadResponse) {
              if (uploadResponse.getStatus() == UploadResponse.Status.SUCCESS) {
                if (callbackAfterUpload != null) {
                  callbackAfterUpload.execute();
                }
              } else {
                ErrorReporter.reportError(MESSAGES.keystoreUploadError());
              }
            }
          });
    } else {
      // UI Feedback: Inform user of incorrect file type
      Window.alert(MESSAGES.notKeystoreError());
      center();
    }
  }

  @Override
  public void show() {
    super.show();
    // Position at window center
    center();
  }
}

