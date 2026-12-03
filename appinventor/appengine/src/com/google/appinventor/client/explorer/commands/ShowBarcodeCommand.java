// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.explorer.commands;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.editor.blocks.BlocklyPanel;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.SpanElement;
import com.google.gwt.dom.client.Style;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.Anchor;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.HasHorizontalAlignment;
import com.google.gwt.user.client.ui.HasVerticalAlignment;
import com.google.gwt.user.client.ui.HorizontalPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.VerticalPanel;
import java.util.logging.Logger;

/**
 * Command for displaying a barcode for the target of a project.
 * This command is often chained with SaveAllEditorsCommand and BuildCommand.
 *
 * @author markf@google.com (Mark Friedman)
 */
public class ShowBarcodeCommand extends ChainableCommand {

  private static final Logger LOG = Logger.getLogger(ShowBarcodeCommand.class.getName());

  public enum BuildFormat {
    APK,
    AAB,
    IPA,
    ASC
  }

  // The build target
  private String target;
  private BuildFormat format;

  /**
   * Creates a new command for showing a barcode for the target of a project.
   *
   * @param target the build target
   */
  public ShowBarcodeCommand(String target, BuildFormat format) {
    // Since we don't know when the barcode dialog is finished, we can't
    // support a command after this one.
    super(null); // no next command
    this.target = target;
    this.format = format;
  }

  @Override
  public boolean willCallExecuteNextCommand() {
    return false;
  }

  @Override
  public void execute(final ProjectNode node) {
    if (format == BuildFormat.ASC) {
      new AppStoreDialogBox(node.getName()).center();
      return;
    }
    // Display a barcode for an url pointing at our server's download servlet
    String barcodeUrl;
    if (format == BuildFormat.IPA) {
      barcodeUrl = "itms-services://?action=download-manifest&url=" + GWT.getHostPageBaseURL()
          + "b/" + Ode.getInstance().getNonce() + "/manifest.plist";
    } else {
      barcodeUrl = GWT.getHostPageBaseURL()
          + "b/" + Ode.getInstance().getNonce();
      LOG.info("Barcode url is: " + barcodeUrl);
    }
    new BarcodeDialogBox(node.getName(), barcodeUrl, format == BuildFormat.AAB, format == BuildFormat.IPA).center();
  }

  static class AppStoreDialogBox extends DialogBox {
    AppStoreDialogBox(String projectName) {
      super(false, true);
      setStylePrimaryName("ode-DialogBox");
      setText(MESSAGES.downloadIpaDialogTitle(projectName));
      setWidth("400px");

      VerticalPanel contentPanel = new VerticalPanel();

      contentPanel.add(new HTML(MESSAGES.continueOnAppStore()));

      ClickHandler buttonHandler = new ClickHandler() {
        @Override
        public void onClick(ClickEvent event) {
          hide();
        }
      };
      HorizontalPanel buttonPanel = new HorizontalPanel();
      buttonPanel.setHorizontalAlignment(HorizontalPanel.ALIGN_CENTER);
      TextButton okButton = new TextButton(MESSAGES.dismissButton());
      okButton.setFaIcon("&#xf00d;");
      okButton.addClickHandler(buttonHandler);
      buttonPanel.add(okButton);
      buttonPanel.setSize("100%", "24px");
      contentPanel.add(buttonPanel);

      add(contentPanel);
    }
  }

  static class BarcodeDialogBox extends DialogBox {

    BarcodeDialogBox(String projectName, final String appInstallUrl, boolean isAab, boolean isIos) {
      super(false, true);
      setStylePrimaryName("build-success-dialog");
      setGlassEnabled(true);
      setAnimationEnabled(true);

      final String downloadUrl;
      if (isIos) {
        downloadUrl = appInstallUrl.split("&url=")[1].replace("manifest.plist", "app.ipa");
      } else {
        downloadUrl = appInstallUrl;
      }

      String extension = isIos ? "ipa" : isAab ? "aab" : "apk";
      String typeLabel = isIos ? "IPA" : isAab ? "AAB" : "APK";

      FlowPanel dialogBody = new FlowPanel();
      dialogBody.setStyleName("build-success-body");

      // --- Top Header ---
      FlowPanel topHeader = new FlowPanel();
      topHeader.setStyleName("build-success-top-header");

      FlowPanel headerLeft = new FlowPanel();
      headerLeft.setStyleName("build-success-header-left");
      HTML toolkitIcon = new HTML("<div class='build-success-header-icon-box'><svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><path d='M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.77 3.77z'></path></svg></div>");
      Label headerTitle = new Label("Build Details");
      headerTitle.setStyleName("build-success-header-title");
      headerLeft.add(toolkitIcon);
      headerLeft.add(headerTitle);
      topHeader.add(headerLeft);

      TextButton closeBtn = new TextButton("");
      closeBtn.setStyleName("build-success-close-btn");
      closeBtn.setFaIcon("&#xf00d;");
      closeBtn.addClickHandler(event -> hide());
      topHeader.add(closeBtn);
      dialogBody.add(topHeader);

      // --- Main Section ---
      FlowPanel mainSection = new FlowPanel();
      mainSection.setStyleName("build-success-main");

      // Left Column (QR Code)
      FlowPanel leftCol = new FlowPanel();
      leftCol.setStyleName("build-success-left");
      
      FlowPanel qrCard = new FlowPanel();
      qrCard.setStyleName("build-success-qr-card");
      FlowPanel qrImgWrapper = new FlowPanel();
      qrImgWrapper.setStyleName("build-success-qr-img-wrapper");
      HTML qrInner = new HTML("<div class='build-success-qr-inner'>" + BlocklyPanel.getQRCode(appInstallUrl) + "</div>");
      qrImgWrapper.add(qrInner);
      qrCard.add(qrImgWrapper);
      leftCol.add(qrCard);

      Label scanToDownload = new Label("Scan to download");
      scanToDownload.setStyleName("build-success-qr-text-top");
      leftCol.add(scanToDownload);
      Label androidVersion = new Label("Available for Android 8.0+");
      androidVersion.setStyleName("build-success-qr-text-bottom");
      leftCol.add(androidVersion);
      mainSection.add(leftCol);

      // Right Column (Details + Download)
      FlowPanel rightCol = new FlowPanel();
      rightCol.setStyleName("build-success-right");

      FlowPanel statusRow = new FlowPanel();
      statusRow.setStyleName("build-success-status-row");
      HTML successIcon = new HTML("<div class='build-success-status-icon'><svg viewBox='0 0 44 44' fill='none' xmlns='http://www.w3.org/2000/svg'><circle cx='22' cy='22' r='22' fill='#D1FAE5'/><circle cx='22' cy='22' r='14' fill='#10B981'/><path d='M16 22L20 26L28 18' stroke='white' stroke-width='2.5' stroke-linecap='round' stroke-linejoin='round'/></svg></div>");
      FlowPanel statusText = new FlowPanel();
      statusText.setStyleName("build-success-status-text");
      Label statusTitle = new Label("Build Successful!");
      statusTitle.setStyleName("build-success-status-title");
      Label statusSubtitle = new Label("Ready for installation");
      statusSubtitle.setStyleName("build-success-status-subtitle");
      statusText.add(statusTitle);
      statusText.add(statusSubtitle);
      statusRow.add(successIcon);
      statusRow.add(statusText);
      rightCol.add(statusRow);

      FlowPanel apkCard = new FlowPanel();
      apkCard.setStyleName("build-success-apk-card");
      HTML androidIcon = new HTML("<div class='build-success-apk-icon-box'><svg width='24' height='24' viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><path d='M12 2v20'></path><path d='M17 5H7a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2z'></path><path d='M12 5V2'></path><path d='M8 2l1 3'></path><path d='M16 2l-1 3'></path></svg></div>");
      FlowPanel apkDetails = new FlowPanel();
      apkDetails.setStyleName("build-success-apk-details");
      Label apkNameLabel = new Label(projectName + "." + extension);
      apkNameLabel.setStyleName("build-success-apk-filename");
      apkDetails.add(apkNameLabel);
      apkCard.add(androidIcon);
      apkCard.add(apkDetails);
      rightCol.add(apkCard);

      Label linkLabel = new Label("DOWNLOAD LINK");
      linkLabel.setStyleName("build-success-link-label");
      rightCol.add(linkLabel);

      FlowPanel linkRow = new FlowPanel();
      linkRow.setStyleName("build-success-link-row");
      TextBox linkInput = new TextBox();
      linkInput.setReadOnly(true);
      linkInput.setText(downloadUrl);
      linkInput.setStyleName("build-success-link-input");
      TextButton copyBtn = new TextButton("Copy Link");
      copyBtn.setStyleName("build-success-copy-btn");
      copyBtn.setFaIcon("&#xf0c5;");
      copyBtn.addClickHandler(event -> {
        copyToClipboard(downloadUrl);
        copyBtn.addStyleName("copied");
        copyBtn.setFaIcon("&#xf00c;");
        copyBtn.setCaption("Copied!");
        
        Timer timer = new Timer() {
          @Override
          public void run() {
            copyBtn.removeStyleName("copied");
            copyBtn.setFaIcon("&#xf0c5;");
            copyBtn.setCaption("Copy Link");
          }
        };
        timer.schedule(2000); // 2 seconds delay
      });
      linkRow.add(linkInput);
      linkRow.add(copyBtn);
      rightCol.add(linkRow);

      TextButton finalDownloadBtn = new TextButton("Download " + typeLabel);
      finalDownloadBtn.setStyleName("build-success-download-btn");
      finalDownloadBtn.setFaIcon("&#xf019;");
      finalDownloadBtn.addClickHandler(event -> Window.open(downloadUrl, "_self", ""));
      rightCol.add(finalDownloadBtn);

      mainSection.add(rightCol);
      dialogBody.add(mainSection);

      // --- Footer ---
      FlowPanel footer = new FlowPanel();
      footer.setStyleName("build-success-footer");
      TextButton doneBtn = new TextButton("Done");
      doneBtn.setStyleName("build-success-done-btn");
      doneBtn.addClickHandler(event -> hide());
      footer.add(doneBtn);
      dialogBody.add(footer);

      setWidget(dialogBody);
    }

    private static native void copyToClipboard(String text) /*-{
      var input = document.createElement('input');
      input.setAttribute('value', text);
      document.body.appendChild(input);
      input.select();
      document.execCommand('copy');
      document.body.removeChild(input);
    }-*/;
  }
}
