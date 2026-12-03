// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.wizards;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.OdeAsyncCallback;
import com.google.appinventor.client.editor.youngandroid.YaProjectEditor;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.common.utils.StringUtils;
import com.google.appinventor.client.utils.Uploader;
import com.google.appinventor.client.widgets.TextButton;
import com.google.appinventor.shared.rpc.ServerLayout;
import com.google.appinventor.shared.rpc.UploadResponse;
import com.google.appinventor.shared.rpc.component.ComponentImportResponse;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidAssetsFolder;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidComponentsFolder;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidProjectNode;

import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.Element;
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
import com.google.gwt.user.client.ui.FocusPanel;
import com.google.gwt.user.client.ui.InlineHTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.TextBox;

import java.util.List;

public class ComponentImportWizard extends Wizard {

  interface ComponentImportWizardUiBinder extends UiBinder<FlowPanel, ComponentImportWizard> {}
  private static ComponentImportWizardUiBinder uiBinder = GWT.create(ComponentImportWizardUiBinder.class);

  final static String external_components = "assets/external_comps/";

  public static class ImportComponentCallback extends OdeAsyncCallback<ComponentImportResponse> {
    @Override
    public void onSuccess(ComponentImportResponse response) {
      if (response.getStatus() == ComponentImportResponse.Status.FAILED){
        Window.alert(MESSAGES.componentImportError() + "\n" + response.getMessage());
        return;
      }
      else if (response.getStatus() != ComponentImportResponse.Status.IMPORTED &&
          response.getStatus() != ComponentImportResponse.Status.UPGRADED) {
        Window.alert(MESSAGES.componentImportError());
        return;
      }
      else if (response.getStatus() == ComponentImportResponse.Status.UNKNOWN_URL) {
        Window.alert(MESSAGES.componentImportUnknownURLError());
      }
      else if (response.getStatus() == ComponentImportResponse.Status.UPGRADED) {
        StringBuilder sb = new StringBuilder(MESSAGES.componentUpgradedAlert());
        for (String name : response.getComponentTypes().values()) {
          sb.append("\n");
          sb.append(name);
        }
        Window.alert(sb.toString());
      }

      List<ProjectNode> compNodes = response.getNodes();
      long destinationProjectId = response.getProjectId();
      long currentProjectId = ode.getCurrentYoungAndroidProjectId();
      if (currentProjectId != destinationProjectId) {
        return; // User switched project early!
      }
      Project project = ode.getProjectManager().getProject(destinationProjectId);
      if (project == null) {
        return; // Project does not exist!
      }
      if (response.getStatus() == ComponentImportResponse.Status.UPGRADED ||
          response.getStatus() == ComponentImportResponse.Status.IMPORTED) {
        YoungAndroidComponentsFolder componentsFolder = ((YoungAndroidProjectNode) project.getRootNode()).getComponentsFolder();
        YaProjectEditor projectEditor = (YaProjectEditor) ode.getEditorManager().getOpenProjectEditor(destinationProjectId);
        if (projectEditor == null) {
          return; // Project is not open!
        }
        for (ProjectNode node : compNodes) {
          project.addNode(componentsFolder, node);
          if ((node.getName().equals("component.json") || node.getName().equals("components.json"))
              && StringUtils.countMatches(node.getFileId(), "/") == 3) {
            projectEditor.importExtension(node);
          }
        }
      }
    }
  }

  private static final int FROM_MY_COMPUTER_TAB = 0;
  private static final int URL_TAB = 1;

  private static final String COMPONENT_ARCHIVE_EXTENSION = ".aix";

  private static final Ode ode = Ode.getInstance();

  @UiField FlowPanel container;
  @UiField FlowPanel headerIconBadge;
  @UiField InlineHTML headerIcon;
  @UiField FocusPanel tabUploadFile;
  @UiField FocusPanel tabUrl;
  @UiField FlowPanel fileSection;
  @UiField FlowPanel urlSection;
  @UiField TextButton chooseFileBtn;
  @UiField Label fileNameLabel;
  @UiField FileUpload uploadWidget;
  @UiField TextBox urlTextBox;
  @UiField TextButton cancelBtn;
  @UiField TextButton importBtn;

  private int selectedTab = FROM_MY_COMPUTER_TAB;
  private FlowPanel root;

  public ComponentImportWizard() {
    super(MESSAGES.componentImportWizardCaption(), true, false);

    root = uiBinder.createAndBindUi(this);
    addPage(root);

    initFinishCommand(new Command() {
      @Override
      public void execute() {
        handleImport();
      }
    });

    if (root.getParent() != null) {
      root.getParent().addStyleName("component-import-scroll-panel");
    }

    this.addStyleName("component-import-wizard");
    setGlassEnabled(true);
    setGlassStyleName("component-import-glass");

    configureWizardSurface();
    setupEventHandlers();
    selectTab(FROM_MY_COMPUTER_TAB);
  }

  private void configureWizardSurface() {
    uploadWidget.setName(ServerLayout.UPLOAD_COMPONENT_ARCHIVE_FORM_ELEMENT);
    uploadWidget.getElement().setAttribute("accept", COMPONENT_ARCHIVE_EXTENSION);
    urlTextBox.getElement().setAttribute("placeholder", "https://example.com/extension.aix");
    urlTextBox.getElement().setAttribute("spellcheck", "false");

    cancelBtn.setHTML("<i class=\"fa fa-times\" style=\"margin-right: 6px; font-size: 12px;\"></i> Cancel");
    importBtn.setHTML("Import &nbsp;<i class=\"fa fa-arrow-right\" style=\"margin-left: 6px; font-size: 12px;\"></i>");
    chooseFileBtn.setHTML("<i class=\"fa fa-plus\" style=\"margin-right: 6px; font-size: 11px;\"></i> Choose File");

    getButtonPanel().setVisible(false);
  }

  private void setupEventHandlers() {
    tabUploadFile.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        selectTab(FROM_MY_COMPUTER_TAB);
      }
    });

    tabUrl.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        selectTab(URL_TAB);
      }
    });

    chooseFileBtn.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        uploadWidget.click();
      }
    });

    uploadWidget.addChangeHandler(new ChangeHandler() {
      @Override
      public void onChange(ChangeEvent event) {
        String filename = uploadWidget.getFilename();
        if (filename != null && !filename.isEmpty()) {
          if (filename.contains("\\")) {
            filename = filename.substring(filename.lastIndexOf("\\") + 1);
          } else if (filename.contains("/")) {
            filename = filename.substring(filename.lastIndexOf("/") + 1);
          }
          fileNameLabel.setText(filename);
          fileNameLabel.addStyleName("has-file");
        } else {
          fileNameLabel.setText("No file chosen");
          fileNameLabel.removeStyleName("has-file");
        }
      }
    });

    cancelBtn.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        handleCancelClick();
      }
    });

    importBtn.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        if (selectedTab == URL_TAB) {
          String url = urlTextBox.getText();
          if (url == null || url.trim().isEmpty()) {
            Window.alert(MESSAGES.noUrlError());
            return;
          }
        } else if (selectedTab == FROM_MY_COMPUTER_TAB) {
          String filename = uploadWidget.getFilename();
          if (filename == null || !filename.endsWith(COMPONENT_ARCHIVE_EXTENSION)) {
            Window.alert(MESSAGES.notComponentArchiveError());
            return;
          }
        }
        handleOkClick();
      }
    });
  }

  private void selectTab(int tab) {
    this.selectedTab = tab;
    if (tab == FROM_MY_COMPUTER_TAB) {
      tabUploadFile.addStyleName("component-import-tab-active");
      tabUrl.removeStyleName("component-import-tab-active");
      headerIconBadge.removeStyleName("url-mode");
      headerIconBadge.addStyleName("file-mode");
      headerIcon.setHTML("<i class=\"fa fa-upload\"></i>");
      fileSection.removeStyleName("component-import-section-hidden");
      fileSection.setVisible(true);
      urlSection.addStyleName("component-import-section-hidden");
      urlSection.setVisible(false);
    } else {
      tabUrl.addStyleName("component-import-tab-active");
      tabUploadFile.removeStyleName("component-import-tab-active");
      headerIconBadge.removeStyleName("file-mode");
      headerIconBadge.addStyleName("url-mode");
      headerIcon.setHTML("<i class=\"fa fa-link\"></i>");
      fileSection.addStyleName("component-import-section-hidden");
      fileSection.setVisible(false);
      urlSection.removeStyleName("component-import-section-hidden");
      urlSection.setVisible(true);
      urlTextBox.setFocus(true);
    }
    resetScrollAndSize();
  }

  private void handleImport() {
    final long projectId = ode.getCurrentYoungAndroidProjectId();
    final Project project = ode.getProjectManager().getProject(projectId);
    final YoungAndroidAssetsFolder assetsFolderNode =
        ((YoungAndroidProjectNode) project.getRootNode()).getAssetsFolder();

    if (selectedTab == URL_TAB) {
      String url = urlTextBox.getText();
      if (url == null || url.trim().isEmpty()) {
        Window.alert(MESSAGES.noUrlError());
        return;
      }

      ode.getComponentService().importComponentToProject(url, projectId,
          assetsFolderNode.getFileId(), new ImportComponentCallback());
    } else if (selectedTab == FROM_MY_COMPUTER_TAB) {
      if (!uploadWidget.getFilename().endsWith(COMPONENT_ARCHIVE_EXTENSION)) {
        Window.alert(MESSAGES.notComponentArchiveError());
        return;
      }

      String url = ServerLayout.getModuleBaseURL() +
        ServerLayout.UPLOAD_SERVLET + "/" +
        ServerLayout.UPLOAD_COMPONENT + "/" +
        trimLeadingPath(uploadWidget.getFilename());

      Uploader.getInstance().upload(uploadWidget, url,
        new OdeAsyncCallback<UploadResponse>() {
          @Override
          public void onSuccess(UploadResponse uploadResponse) {
            String toImport = uploadResponse.getInfo();
            ode.getComponentService().importComponentToProject(toImport, projectId,
                assetsFolderNode.getFileId(), new ImportComponentCallback());
          }
        });
    }
  }

  private String trimLeadingPath(String filename) {
    // Strip leading path off filename.
    // We need to support both Unix ('/') and Windows ('\\') separators.
    return filename.substring(Math.max(filename.lastIndexOf('/'), filename.lastIndexOf('\\')) + 1);
  }

  @Override
  public void show() {
    super.show();
    resetScrollAndSize();
  }

  private void resetScrollAndSize() {
    try {
      if (root != null && root.getParent() != null) {
        Element scrollElem = root.getParent().getElement();
        scrollElem.getStyle().setProperty("overflow", "hidden");
        scrollElem.getStyle().clearHeight();
        scrollElem.getStyle().clearWidth();
      }
      getElement().getStyle().clearHeight();
      getElement().getStyle().clearWidth();
    } catch (Exception e) {
      // ignore
    }
  }
}
