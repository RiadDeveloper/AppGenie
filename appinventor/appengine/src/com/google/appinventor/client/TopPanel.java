// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client;

import static com.google.appinventor.client.Ode.MESSAGES;
import static com.google.appinventor.client.Ode.getSystemConfig;



import com.google.appinventor.client.actions.DeleteAccountAction;
import com.google.appinventor.client.actions.DownloadUserSourceAction;
import com.google.appinventor.client.actions.SignOutAction;
import com.google.appinventor.client.actions.SwitchToUserAdminAction;
import com.google.appinventor.client.actions.UISettingsAction;
import com.google.appinventor.client.widgets.DropDownButton;
import com.google.appinventor.client.widgets.DropDownItem;
import com.google.appinventor.client.widgets.TextButton;
import com.google.appinventor.client.widgets.CustomTooltip;
import com.google.gwt.user.client.Command;

import com.google.appinventor.shared.rpc.user.Config;

import com.google.appinventor.client.actions.SelectLanguage;
import com.google.common.base.Strings;
import com.google.gwt.resources.client.ClientBundle;
import com.google.gwt.resources.client.TextResource;
import java.util.MissingResourceException;


import com.google.gwt.core.client.GWT;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiFactory;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Label;

import java.util.List;

import java.util.logging.Logger;

/**
 * The top panel, which contains the main menu, various links plus ads.
 *
 */
public class TopPanel extends Composite {
  // Strings for links and dropdown menus:
  private static final Logger LOG = Logger.getLogger(TopPanel.class.getName());

  interface Languages extends ClientBundle {
    @Source("languages.json")
    TextResource languages();
  }

  private static final Languages LANGUAGES_JSON = GWT.create(Languages.class);

  static {
    if (GWT.isClient()) {
      try {
        populateLanguages(LANGUAGES_JSON.languages().getText());
      } catch (MissingResourceException e) {
        LOG.warning("MissingResourceException for languages.json");
      }
    }
  }

  private static native void populateLanguages(String json) /*-{
    $wnd.LANGUAGES = JSON.parse(json);
  }-*/;

  interface TopPanelUiBinder extends UiBinder<FlowPanel, TopPanel> {}


  private static final String WIDGET_NAME_DELETE_ACCOUNT = "DeleteAccount";
  public static final String WINDOW_OPEN_FEATURES = "menubar=yes,location=yes,resizable=yes,scrollbars=yes,status=yes";
  public static final String WINDOW_OPEN_LOCATION = "_ai2";

  @UiField protected TopToolbar topToolbar;
  @UiField protected Label readOnly;
  @UiField protected FlowPanel rightPanel;
  @UiField protected TextButton documentationButton;
  @UiField protected TextButton communityButton;
  @UiField protected DropDownButton helpButton;
  @UiField protected DropDownButton accountButton;
  @UiField protected FlowPanel links;

  private String userEmail = "";

  final Ode ode = Ode.getInstance();



  /**
   * Initializes and assembles all UI elements shown in the top panel.
   */
  public TopPanel() {
    /*
     * The layout of the top panel is as follows:
     *
     *  +-- topPanel ------------------------------------+
     *  |+------tools/logo------++-----links/account----+|
     *  ||                      ||                      ||
     *  |+----------------------++----------------------+|
     *  +------------------------------------------------+
     */
    bindUI();

    if (Ode.getInstance().isReadOnly()) {
      // Logic for read-only mode if needed
    } else {
      readOnly.removeFromParent();
    }

    new CustomTooltip(documentationButton, "Docs");
    new CustomTooltip(communityButton, "Community");
    new CustomTooltip(helpButton, "Help");
    new CustomTooltip(accountButton, "Account");
  }

  public void bindUI() {
    TopPanelUiBinder uibinder = GWT.create(TopPanelUiBinder.class);
    initWidget(uibinder.createAndBindUi(this));
  }

  @UiFactory
  public OdeMessages getMessages() {
    return MESSAGES;
  }

  public TopToolbar getTopToolbar() {
    return topToolbar;
  }

  /**
   * Updates the UI to show the user's email address.
   *
   * @param email the email address
   */
  public void showUserEmail(String email) {
    this.userEmail = email;
    refreshAccountMenu();
  }

  private void refreshAccountMenu() {
    accountButton.clearAllItems();

    // My account
    accountButton.addItem(new DropDownItem("MyAccount", MESSAGES.myAccountLink(), "\uf2bd", 
        new Command() {
          @Override
          public void execute() {
            Window.alert("My Account functionality coming soon.");
          }
        }));

    // Admin links (integrated into account menu)
    if (Ode.getInstance().getUser().getIsAdmin()) {
      accountButton.addItem(new DropDownItem("UserAdmin", MESSAGES.userAdminMenuItem(), "\uf508", 
          new SwitchToUserAdminAction()));
      accountButton.addItem(new DropDownItem("DownloadUserSource", MESSAGES.downloadUserSourceMenuItem(), "\uf019", 
          new DownloadUserSourceAction()));
      accountButton.addSeparator();
    }

    // Preferences
    accountButton.addItem(new DropDownItem("Preferences", MESSAGES.preferencesLink(), "\uf013", 
        new UISettingsAction()));

    accountButton.addSeparator();

    // Sign out
    String signOutText = MESSAGES.signOutFormat(userEmail);
    accountButton.addItem(new DropDownItem("Signout", signOutText, "\uf2f5", 
        new SignOutAction()));

    // Delete Account (conditional)
    if (!Ode.getInstance().isReadOnly() && getSystemConfig().getDeleteAccountAllowed()) {
      accountButton.addItem(new DropDownItem("DeleteAccount", MESSAGES.deleteAccountLink(), "\uf506", 
          new DeleteAccountAction(), "ode-ContextMenuItem-Red"));
    }
  }
}

