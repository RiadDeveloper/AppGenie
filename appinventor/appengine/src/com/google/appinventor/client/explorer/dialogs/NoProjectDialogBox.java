// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2019 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.explorer.dialogs;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.client.wizards.NewProjectWizard.NewProjectCommand;
import com.google.appinventor.client.wizards.TemplateUploadWizard;
import com.google.appinventor.client.wizards.youngandroid.NewYoungAndroidProjectWizard;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.ui.CheckBox;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.FocusPanel;
import com.google.gwt.user.client.ui.Widget;
import com.google.appinventor.client.wizards.ProjectUploadWizard;

/**
 * A dialog containing options to begin 3 different tutorials or being a new
 * project from scratch. Should appear when the user currently has no projects
 * in their projects list.
 */
public class NoProjectDialogBox extends DialogBox {

  private static NoProjectDialogBoxUiBinder uiBinder =
      GWT.create(NoProjectDialogBoxUiBinder.class);
  private static NoProjectDialogBox lastDialog = null;

  interface NoProjectDialogBoxUiBinder extends UiBinder<Widget, NoProjectDialogBox> {
  }

  /**
   * Class to open a new project with the tutorial's contents when the user
   * clicks on the "Go to Tutorial" button.
   */
  private class NewTutorialProject implements NewProjectCommand {
    public void execute(Project project) {
      Ode.getInstance().openYoungAndroidProjectInDesigner(project);
    }
  }

  @UiField
  FocusPanel newProjectCard;
  @UiField
  FocusPanel importProjectCard;
  @UiField
  CheckBox dontShowAgain;
  @UiField
  TextButton closeButton;
  @UiField
  TextButton letsGoButton;

  /**
   * Creates a new dialog box when the user has no current projects in their
   * projects list. This will give them an option to open a tutorial project or
   * create their own project.
   */
  public NoProjectDialogBox() {
    this.setStylePrimaryName("ode-noDialogDiv");
    add(uiBinder.createAndBindUi(this));
    this.center();
    this.setAnimationEnabled(true);
    this.setAutoHideEnabled(false);
    this.setModal(true);
    this.setGlassEnabled(true);
    lastDialog = this;
  }

  @UiHandler("closeButton")
  void handleClose(ClickEvent e) {
    this.hide();
  }

  @UiHandler("letsGoButton")
  void handleLetsGo(ClickEvent e) {
    this.hide();
  }

  @UiHandler("newProjectCard")
  void handleNewProject(ClickEvent e) {
    this.hide();
    new NewYoungAndroidProjectWizard().show();
  }

  @UiHandler("importProjectCard")
  void handleImportProject(ClickEvent e) {
    this.hide();
    new ProjectUploadWizard().show();
  }

  public static void closeIfOpen() {
    if (lastDialog != null) {
      lastDialog.removeFromParent();;
      lastDialog = null;
    }
  }

}
