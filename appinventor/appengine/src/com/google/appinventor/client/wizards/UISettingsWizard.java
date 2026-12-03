// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2023-2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.wizards;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.OdeAsyncCallback;
import com.google.appinventor.client.actions.DeleteKeystoreAction;
import com.google.appinventor.client.actions.DownloadKeystoreAction;
import com.google.appinventor.client.actions.SelectLanguage;
import com.google.appinventor.client.actions.UploadKeystoreAction;
import com.google.appinventor.client.editor.blocks.BlocklyPanel;
import com.google.appinventor.common.version.GitBuildId;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.shared.rpc.user.Config;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.appinventor.client.tracking.Tracking;
import com.google.appinventor.client.widgets.DropDownButton;
import com.google.appinventor.client.widgets.DropDownItem;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.Command;
import com.google.gwt.dom.client.Element;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.i18n.client.Dictionary;
import com.google.gwt.i18n.client.LocaleInfo;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.Anchor;
import com.google.gwt.user.client.ui.CheckBox;
import com.google.gwt.user.client.ui.DeckPanel;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.FocusPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.ListBox;

import java.util.logging.Logger;

public class UISettingsWizard {

  interface UISettingsWizardUiBinder extends UiBinder<Dialog, UISettingsWizard> {}

  private static final Logger LOG = Logger.getLogger(UISettingsWizard.class.getName());

  @UiField protected Dialog uiDialog;
  @UiField protected FocusPanel closeButton;
  
  @UiField protected FocusPanel generalTab;
  @UiField protected FlowPanel tabsPanel;
  @UiField protected FocusPanel appearanceTab;
  @UiField protected FocusPanel infoButton;
  @UiField protected DeckPanel settingsDeck;
  @UiField protected FlowPanel buttonRow;

  // General Tab
  @UiField protected CheckBox dyslexicToggle;
  @UiField protected CheckBox autoloadToggle;
  @UiField protected TextButton importKeystoreBtn;
  @UiField protected Label sha1Text;
  @UiField protected TextButton copySha1Btn;
  @UiField protected TextButton exportKeystoreBtn;
  @UiField protected Label deleteLabel;
  @UiField protected TextButton deleteKeystoreBtn;

  @UiField protected DropDownButton languageDropDown;
  @UiField protected Anchor translateLink;

  // Info Tab
  @UiField protected Label buildDate;
  @UiField protected Label appVersion;
  @UiField protected Label companionVersion;
  @UiField protected Anchor privacyPolicyLink;
  @UiField protected Anchor googlePlayLink;
  @UiField protected FlowPanel qrCodeContainer;
  @UiField protected HTML librariesHTML;

  // Appearance Tab
  @UiField protected TextButton lightThemeBtn;
  @UiField protected TextButton darkThemeBtn;

  @UiField protected TextButton applyButton;
  @UiField protected TextButton cancelButton;


  private static final Dictionary LANGUAGES = Dictionary.getDictionary("LANGUAGES");

  public UISettingsWizard() {
    bindUI();
    initValues();
    show();
  }

  private void initValues() {
    // Theme
    boolean isDark = Ode.getUserDarkThemeEnabled();
    updateThemeButtons(isDark);

    // Dyslexic Font
    boolean dyslexic = Ode.getUserDyslexicFont();
    dyslexicToggle.setValue(dyslexic);
    updateSwitchStyle(dyslexicToggle, dyslexic);

    // Autoload
    boolean autoload = Ode.getUserAutoloadProject();
    autoloadToggle.setValue(autoload);
    updateSwitchStyle(autoloadToggle, autoload);

    // Keystore initial fetch
    updateKeystoreUI();


    // Languages
    String currentLocale = LocaleInfo.getCurrentLocale().getLocaleName();
    if (currentLocale.equals("default")) currentLocale = "en";

    languageDropDown.clearAllItems();
    for (final String localeName : LocaleInfo.getAvailableLocaleNames()) {
      if (!localeName.equals("default")) {
        String displayName = getLanguageDisplayName(localeName);
        String flagUrl = getCountryFlagUrl(localeName);
        String htmlContent = "<img src=\"" + flagUrl + "\" style=\"width:18px;height:18px;vertical-align:middle;margin-right:8px;border-radius:50%;\">" + displayName;

        Command cmd = new Command() {
          @Override
          public void execute() {
            new SelectLanguage(localeName).execute();
          }
        };

        languageDropDown.addItem(new DropDownItem("lang_" + localeName, htmlContent, cmd));
      }
    }

    String currentFlagUrl = getCountryFlagUrl(currentLocale);
    String currentDisplayName = getLanguageDisplayName(currentLocale);
    String currentHtml = "<img src=\"" + currentFlagUrl + "\" style=\"width:18px;height:18px;vertical-align:middle;margin-right:8px;border-radius:50%;\">" + currentDisplayName;
    languageDropDown.setHasTriangle(false); // remove default text triangle
    languageDropDown.setHTML(currentHtml + " <span class=\"dropdown-chevron fa fa-chevron-down\" style=\"font-size:12px;margin-left:8px;transition: transform 0.3s ease;color:#666;\"></span>");


    settingsDeck.showWidget(0);

    // Info Values
    buildDate.setText(GitBuildId.getDate());
    appVersion.setText(GitBuildId.getVersion());
    companionVersion.setText(YaVersion.PREFERRED_COMPANION);

    Config config = Ode.getInstance().getSystemConfig();
    String privacyUrl = config.getTosUrl();
    if (privacyUrl == null) {
      privacyUrl = ""; 
    }
    privacyPolicyLink.setHref(privacyUrl);

    String playStoreUrl = "https://play.google.com/store/apps/details?id=" + YaVersion.ACCEPTABLE_COMPANION_PACKAGE;
    googlePlayLink.setHref(playStoreUrl);

    qrCodeContainer.clear();
    qrCodeContainer.add(new com.google.gwt.user.client.ui.HTML(BlocklyPanel.getQRCode(playStoreUrl)));

    librariesHTML.setHTML(MESSAGES.librariesAttribution());

    // Dynamic Shadow on scroll
    settingsDeck.addDomHandler(event -> {
      Element el = settingsDeck.getElement();
      if (el.getScrollTop() > 0) {
        tabsPanel.addStyleName("settings-modal__tab-panel--with-shadow");
      } else {
        tabsPanel.removeStyleName("settings-modal__tab-panel--with-shadow");
      }
    }, com.google.gwt.event.dom.client.ScrollEvent.getType());
  }

  private String getLanguageDisplayName(String localeName) {
    try {
      return LANGUAGES.get(localeName);
    } catch (Exception e) {
      return LocaleInfo.getLocaleNativeDisplayName(localeName);
    }
  }

  private String getCountryFlagUrl(String locale) {
    String cc = locale;
    if (locale.equals("en_US") || locale.equals("en") || locale.equals("default")) cc = "us";
    else if (locale.equals("en_GB")) cc = "gb";
    else if (locale.equals("es_ES")) cc = "es";
    else if (locale.equals("zh_TW")) cc = "tw";
    else if (locale.equals("zh_CN")) cc = "cn";
    else if (locale.equals("pt_BR")) cc = "br";
    else if (locale.equals("ja")) cc = "jp";
    else if (locale.equals("ko")) cc = "kr";
    else if (locale.equals("sv")) cc = "se";
    else if (locale.equals("el")) cc = "gr";
    else if (locale.equals("uk")) cc = "ua";
    else if (locale.equals("hy")) cc = "am";
    else if (locale.startsWith("es")) cc = "es";
    else if (locale.startsWith("fr")) cc = "fr";
    else if (locale.startsWith("it")) cc = "it";
    else if (locale.startsWith("de")) cc = "de";
    else if (locale.startsWith("nl")) cc = "nl";
    else if (locale.startsWith("tr")) cc = "tr";
    else if (locale.startsWith("ru")) cc = "ru";
    else if (locale.startsWith("hu")) cc = "hu";
    else if (locale.startsWith("ro")) cc = "ro";
    else if (locale.length() > 2) cc = locale.substring(locale.length() - 2).toLowerCase();
    return "https://hatscripts.github.io/circle-flags/flags/" + cc.toLowerCase() + ".svg";
  }

  public void bindUI() {
    UISettingsWizardUiBinder uibinder = GWT.create(UISettingsWizardUiBinder.class);
    uiDialog = uibinder.createAndBindUi(this);
  }

  public void show() {
    Scheduler.get().scheduleFixedDelay(() -> {
      uiDialog.center();
      return false;
    }, 100);
  }

  @UiHandler("closeButton")
  protected void onClose(ClickEvent e) {
    uiDialog.hide();
  }

  @UiHandler("generalTab")
  protected void onGeneralTab(ClickEvent e) {
    settingsDeck.showWidget(0);
    generalTab.addStyleName("active");
    appearanceTab.removeStyleName("active");
    infoButton.removeStyleName("active");
  }

  @UiHandler("appearanceTab")
  protected void onAppearanceTab(ClickEvent e) {
    settingsDeck.showWidget(1);
    appearanceTab.addStyleName("active");
    generalTab.removeStyleName("active");
    infoButton.removeStyleName("active");
  }

  @UiHandler("infoButton")
  protected void onInfoButton(ClickEvent e) {
    settingsDeck.showWidget(2);
    infoButton.addStyleName("active");
    generalTab.removeStyleName("active");
    appearanceTab.removeStyleName("active");
  }

  @UiHandler("dyslexicToggle")
  protected void onDyslexicChange(ValueChangeEvent<Boolean> event) {
    updateSwitchStyle(dyslexicToggle, event.getValue());
    Ode.setUserDyslexicFont(event.getValue());
    Ode.saveUserDesignSettings(false);
  }

  @UiHandler("autoloadToggle")
  protected void onAutoloadChange(ValueChangeEvent<Boolean> event) {
    updateSwitchStyle(autoloadToggle, event.getValue());
    Ode.setUserAutoloadProject(event.getValue());
    Ode.saveUserDesignSettings(false);
  }

  private void updateSwitchStyle(CheckBox cb, boolean checked) {
    if (checked) {
      cb.addStyleName("checked");
    } else {
      cb.removeStyleName("checked");
    }
  }

  private void updateThemeButtons(boolean isDark) {
    if (isDark) {
      darkThemeBtn.addStyleName("active-segment");
      lightThemeBtn.removeStyleName("active-segment");
    } else {
      lightThemeBtn.addStyleName("active-segment");
      darkThemeBtn.removeStyleName("active-segment");
    }
  }

  @UiHandler("lightThemeBtn")
  protected void onLightThemeBtn(ClickEvent event) {
    updateThemeButtons(false);
    Ode.setUserDarkThemeEnabled(false);
    Ode.saveUserDesignSettings(true); // reload for full theme switch
  }

  @UiHandler("darkThemeBtn")
  protected void onDarkThemeBtn(ClickEvent event) {
    updateThemeButtons(true);
    Ode.setUserDarkThemeEnabled(true);
    Ode.saveUserDesignSettings(true); // reload for full theme switch
  }

  private void updateKeystoreUI() {
    Ode.getInstance().getUserInfoService().hasUserFile(StorageUtil.ANDROID_KEYSTORE_FILENAME,
      new OdeAsyncCallback<Boolean>("") {
        @Override
        public void onSuccess(Boolean hasKeystore) {
          if (hasKeystore) {
            exportKeystoreBtn.setEnabled(true);
            deleteKeystoreBtn.setEnabled(true);
            deleteLabel.removeStyleName("disabled-text");
            importKeystoreBtn.setText("Overwrite keystore");
            
            Ode.getInstance().getUserInfoService().getUserFingerprintSHA1(new OdeAsyncCallback<String>("") {
              @Override
              public void onSuccess(String result) {
                sha1Text.setText(result);
                copySha1Btn.setVisible(true);
              }
            });
          } else {
            sha1Text.setText("There is no current keystore to hash");
            exportKeystoreBtn.setEnabled(false);
            deleteKeystoreBtn.setEnabled(false);
            deleteLabel.addStyleName("disabled-text");
            importKeystoreBtn.setText("Import keystore");
            copySha1Btn.setVisible(false);
          }
        }
      });
  }

  @UiHandler("importKeystoreBtn")
  protected void onImportKeystore(ClickEvent e) {
    Ode.getInstance().getUserInfoService().hasUserFile(StorageUtil.ANDROID_KEYSTORE_FILENAME,
      new OdeAsyncCallback<Boolean>("") {
        @Override
        public void onSuccess(Boolean hasKeystore) {
          if (!hasKeystore || Window.confirm(MESSAGES.confirmOverwriteKeystore())) {
            KeystoreUploadWizard wizard = new KeystoreUploadWizard(new Command() {
              @Override
              public void execute() {
                Tracking.trackEvent(Tracking.USER_EVENT, Tracking.USER_ACTION_UPLOAD_KEYSTORE);
                Ode.getInstance().getTopToolbar().updateKeystoreFileMenuButtons();
                updateKeystoreUI();
              }
            });
            wizard.center();
          }
        }
      });
  }

  @UiHandler("exportKeystoreBtn")
  protected void onExportKeystore(ClickEvent e) {
    new DownloadKeystoreAction().execute();
  }

  @UiHandler("copySha1Btn")
  protected void onCopySha1(ClickEvent e) {
    copyToClipboard(sha1Text.getText());
    // Simple visual feedback
    copySha1Btn.addStyleName("copied-tooltip");
    Scheduler.get().scheduleFixedDelay(new Scheduler.RepeatingCommand() {
      @Override
      public boolean execute() {
        copySha1Btn.removeStyleName("copied-tooltip");
        return false;
      }
    }, 1500);
  }

  private native void copyToClipboard(String text) /*-{
    var tempInput = $doc.createElement("input");
    tempInput.style = "position: absolute; left: -1000px; top: -1000px";
    tempInput.value = text;
    $doc.body.appendChild(tempInput);
    tempInput.select();
    $doc.execCommand("copy");
    $doc.body.removeChild(tempInput);
  }-*/;

  @UiHandler("deleteKeystoreBtn")
  protected void onDeleteKeystore(ClickEvent e) {
    if (Window.confirm(MESSAGES.confirmDeleteKeystore())) {
      Tracking.trackEvent(Tracking.USER_EVENT, Tracking.USER_ACTION_DELETE_KEYSTORE);
      Ode.getInstance().getUserInfoService().deleteUserFile(
          StorageUtil.ANDROID_KEYSTORE_FILENAME,
          new OdeAsyncCallback<Void>(MESSAGES.deleteKeystoreError()) {
            @Override
            public void onSuccess(Void result) {
              Ode.getInstance().getTopToolbar().updateKeystoreStatus(false);
              updateKeystoreUI();
            }
          });
    }
  }

  @UiHandler("applyButton")
  protected void onApply(ClickEvent e) {
    uiDialog.hide();
  }

  @UiHandler("cancelButton")
  protected void onCancel(ClickEvent e) {
    uiDialog.hide();
  }
}
