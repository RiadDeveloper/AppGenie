// -*- mode: java; c-basic-offset: 2; -*-
// Copyright © 2017 Massachusetts Institute of Technology, All rights reserved.

package com.google.appinventor.client.editor.youngandroid;

import com.google.appinventor.client.Ode;
import static com.google.appinventor.client.Ode.MESSAGES;
import com.google.appinventor.client.editor.ProjectEditor;
import com.google.appinventor.client.editor.simple.SimpleNonVisibleComponentsPanel;
import com.google.appinventor.client.editor.simple.SimpleVisibleComponentsPanel;
import com.google.appinventor.client.editor.simple.components.MockForm;
import com.google.appinventor.shared.settings.SettingsConstants;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ChangeHandler;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.appinventor.client.boxes.ViewerBox;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.HorizontalPanel;
import com.google.gwt.user.client.ui.ListBox;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.VerticalPanel;
import com.google.gwt.user.client.ui.Widget;
import com.google.appinventor.client.widgets.DropDownButton;
import com.google.appinventor.client.widgets.DropDownItem;
import com.google.appinventor.client.widgets.CustomTooltip;
import com.google.gwt.user.client.Command;
import com.google.appinventor.client.actions.SaveAction;
import java.util.logging.Logger;

/**
 * An implementation of SimpleVisibleComponentsPanel for the MockForm designer.
 *
 * @author ewpatton@mit.edu (Evan W. Patton)
 */
public class YaVisibleComponentsPanel extends SimpleVisibleComponentsPanel<MockForm> {
  interface YaVisibleComponentsPanelUiBinder extends UiBinder<VerticalPanel,
       YaVisibleComponentsPanel> {}
  private static final Logger LOG = Logger.getLogger(YaVisibleComponentsPanel.class.getName());
  // UI elements
  @UiField protected VerticalPanel phoneScreen;
  protected DropDownButton dropDownPhoneTablet; // A DropDownButton for Phone/Tablet/Monitor preview sizes
  protected DropDownButton dropDownPhonePreview; // A DropDownButton for Holo/Material/iOS preview styles
  protected final String[] drop_lst_phone_preview = { "Android Material", "Android Holo", "iOS" };
  protected final ProjectEditor projectEditor;
  protected TextButton HiddenComponentsToggle;
  protected TextButton saveButton;
  private FlowPanel headerContainer;

  /**
   * Creates new component design panel for visible components.
   *
   * @param projectEditor
   * @param nonVisibleComponentsPanel corresponding panel for non-visible
   */
  public YaVisibleComponentsPanel(final ProjectEditor projectEditor,
      SimpleNonVisibleComponentsPanel<MockForm> nonVisibleComponentsPanel) {
    super(nonVisibleComponentsPanel);

    this.projectEditor = projectEditor;
    initializeListboxes();

    bindUI();

    HiddenComponentsToggle.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        HiddenComponentsManager.getInstance().toggle();
        if (root != null) {
          boolean newState = HiddenComponentsManager.getInstance().getState(root.getName());
          updateHiddenComponentsButton(newState);
        }
      }
    });
    initWidget(phoneScreen);
  }

  protected void initializeListboxes() {
    // Initialize UI
    dropDownPhoneTablet = new DropDownButton("PhoneTabletSize", MESSAGES.previewPhoneSize(), null, false);
    dropDownPhoneTablet.addStyleName("viewer-size-listbox");
    dropDownPhoneTablet.setFaIcon("\uf3cd"); // mobile-screen-button
    dropDownPhoneTablet.setTitle(MESSAGES.previewPhoneSize());

    final String pixel3Name = "Google Pixel 3";
    dropDownPhoneTablet.addItem(new DropDownItem("Pixel3", pixel3Name, "\uf3cd", new Command() {
      @Override
      public void execute() {
        handleSizeChange(3, 296, 592, pixel3Name);
      }
    }));

    final String galaxyS9Name = "Samsung Galaxy S9";
    dropDownPhoneTablet.addItem(new DropDownItem("GalaxyS9", galaxyS9Name, "\uf3cd", new Command() {
      @Override
      public void execute() {
        handleSizeChange(4, 385, 788, galaxyS9Name);
      }
    }));

    final String galaxyNote5Name = "Samsung Galaxy Note 5";
    dropDownPhoneTablet.addItem(new DropDownItem("GalaxyNote5", galaxyNote5Name, "\uf3cd", new Command() {
      @Override
      public void execute() {
        handleSizeChange(5, 326, 584, galaxyNote5Name);
      }
    }));

    final String nexus9Name = "HTC Nexus 9";
    dropDownPhoneTablet.addItem(new DropDownItem("Nexus9", nexus9Name, "\uf3cc", new Command() {
      @Override
      public void execute() {
        handleSizeChange(6, 670, 889, nexus9Name);
      }
    }));

    final String nexus5XName = "LG Nexus 5X";
    dropDownPhoneTablet.addItem(new DropDownItem("Nexus5X", nexus5XName, "\uf3cd", new Command() {
      @Override
      public void execute() {
        handleSizeChange(7, 291, 516, nexus5XName);
      }
    }));

    final String surface3Name = "Microsoft Surface 3";
    dropDownPhoneTablet.addItem(new DropDownItem("Surface3", surface3Name, "\uf3cc", new Command() {
      @Override
      public void execute() {
        handleSizeChange(8, 979, 1456, surface3Name);
      }
    }));

    /* Commenting out the Phone Preview dropdown as requested
    dropDownPhonePreview = new DropDownButton("PhonePreview", MESSAGES.previewAndroid5Devices(), null, false);
    dropDownPhonePreview.addStyleName("viewer-preview-listbox");
    dropDownPhonePreview.setFaIcon("\uf17b"); // Changed to android icon by default

    dropDownPhonePreview.addItem(new DropDownItem("Android5", MESSAGES.previewAndroid5Devices(), "\uf17b", new Command() {
      @Override
      public void execute() {
        handlePreviewChange(0, MESSAGES.previewAndroid5Devices());
      }
    }));
    dropDownPhonePreview.addItem(new DropDownItem("Android4", MESSAGES.previewAndroid4Devices(), "\uf17b", new Command() {
      @Override
      public void execute() {
        handlePreviewChange(1, MESSAGES.previewAndroid4Devices());
      }
    }));
    dropDownPhonePreview.addItem(new DropDownItem("iOS", MESSAGES.previewIOS(), "\uf179", new Command() {
      @Override
      public void execute() {
        handlePreviewChange(2, MESSAGES.previewIOS());
      }
    }));
    */

    HiddenComponentsToggle = new TextButton();
    updateHiddenComponentsButton(false);
    HiddenComponentsToggle.setStyleName("ag-viewer-toggle-btn");
    new CustomTooltip(HiddenComponentsToggle, MESSAGES.showHiddenComponentsCheckbox());
    
    headerContainer = new FlowPanel();
    headerContainer.setStyleName("ag-viewer-header-controls-container");
    
    FlowPanel sizeWrapper = new FlowPanel();
    sizeWrapper.setStyleName("ag-viewer-control-wrapper ag-size-wrapper");
    dropDownPhoneTablet.addStyleName("ag-viewer-size-listbox");
    sizeWrapper.add(dropDownPhoneTablet);
    
    /*
    FlowPanel previewWrapper = new FlowPanel();
    previewWrapper.setStyleName("ag-viewer-control-wrapper ag-preview-wrapper");
    dropDownPhonePreview.addStyleName("ag-viewer-preview-listbox");
    previewWrapper.add(dropDownPhonePreview);
    */

    FlowPanel eyeWrapper = new FlowPanel();
    eyeWrapper.setStyleName("ag-viewer-control-wrapper ag-eye-wrapper");
    eyeWrapper.add(HiddenComponentsToggle);
    
    headerContainer.add(sizeWrapper);
    // headerContainer.add(previewWrapper); // Commented out as dropDownPhonePreview is commented out
    headerContainer.add(eyeWrapper);
    
    saveButton = new TextButton();
    saveButton.setFaIcon("\uf0c7"); // floppy-disk
    saveButton.setStyleName("ag-viewer-toggle-btn");
    new CustomTooltip(saveButton, MESSAGES.saveMenuItem());
    saveButton.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        new SaveAction().execute();
      }
    });
    
    FlowPanel saveWrapper = new FlowPanel();
    saveWrapper.setStyleName("ag-viewer-control-wrapper ag-save-wrapper");
    saveWrapper.add(saveButton);
    headerContainer.add(saveWrapper);
  }

  protected void updateHiddenComponentsButton(boolean down) {
    if (down) {
      HiddenComponentsToggle.setHTML("<i class=\"fa-regular fa-eye-slash\"></i>");
      HiddenComponentsToggle.addStyleName("active");
    } else {
      HiddenComponentsToggle.setHTML("<i class=\"fa-regular fa-eye\"></i>");
      HiddenComponentsToggle.removeStyleName("active");
    }
  }

  private void handleSizeChange(int idx, int width, int height, String caption) {
    String val = Integer.toString(idx) + "," + Integer.toString(width) + "," + Integer.toString(height);
    projectEditor.changeProjectSettingsProperty(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS,
        SettingsConstants.YOUNG_ANDROID_SETTINGS_PHONE_TABLET, val);
    changeFormPreviewSize(idx, width, height);
    dropDownPhoneTablet.setCaption(caption);
  }

  private void handlePreviewChange(int idx, String caption) {
    String val = drop_lst_phone_preview[idx];
    projectEditor.changeProjectSettingsProperty(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS,
        SettingsConstants.YOUNG_ANDROID_SETTINGS_PHONE_PREVIEW, val);
    changeFormPhonePreview(idx, val);
    dropDownPhonePreview.setCaption(caption);
  }

  /**
   * Associates a Simple root component with this panel.
   *
   * @param form  backing mocked root component
   */
  @Override
  public void setRoot(MockForm form) {
    this.root = form;
    phoneScreen.add(form);
  }

  // get width and height stored in user settings, and change the preview size.
  protected void getUserSettingChangeSize() {
    String val = projectEditor.getProjectSettingsProperty(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS,
        SettingsConstants.YOUNG_ANDROID_SETTINGS_PHONE_TABLET);
    int idx = 3;
    int width = 296;
    int height = 592;
    String caption = "Google Pixel 3";

    // Note: Initialization values above should not be changed without good reason. The settings property PHONE_TABLET
    // is a legacy setting indicating tablet (true) or phone (false).
    if (val.equals("True") || val.equals("False")) {
      // Default to Pixel 3 for legacy settings
    } else {
      String[] parts = val.split(",");
      if (parts.length == 3) {
        idx = Integer.parseInt(parts[0]);
        width = Integer.parseInt(parts[1]);
        height = Integer.parseInt(parts[2]);
        if (idx == 3) caption = "Google Pixel 3";
        else if (idx == 4) caption = "Samsung Galaxy S9";
        else if (idx == 5) caption = "Samsung Galaxy Note 5";
        else if (idx == 6) caption = "HTC Nexus 9";
        else if (idx == 7) caption = "LG Nexus 5X";
        else {
          // Fallback for removed indices 0, 1, 2
          idx = 3;
          width = 296;
          height = 592;
          caption = "Google Pixel 3";
        }
      }
    }

    dropDownPhoneTablet.setCaption(caption);
    changeFormPreviewSize(idx, width, height);
  }

  // get Phone Preview stored in user settings, and change the preview style.
  protected void getUserSettingChangePreview() {
    String val = projectEditor.getProjectSettingsProperty(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS,
        SettingsConstants.YOUNG_ANDROID_SETTINGS_PHONE_PREVIEW);
    int idx = 0;
    String caption = MESSAGES.previewAndroid5Devices();

    if (val.equals("Classic")) {
      val = "Android Material";
    }

    if (val.equals("Android Holo")) {
      idx = 1;
      caption = MESSAGES.previewAndroid4Devices();
    } else if (val.equals("iOS")) {
      idx = 2;
      caption = MESSAGES.previewIOS();
    }
    if (dropDownPhonePreview != null) {
      dropDownPhonePreview.setCaption(caption);
    }
    changeFormPhonePreview(idx, val);
  }

  protected void changeFormPreviewSize(int idx, int width, int height) {
    if (root == null)
      return;

    root.changePreviewSize(width, height, idx);
    root.refresh();
  }

  protected void changeFormPhonePreview(int idx, String chosenVal) {

    if (root == null)
      return;

    root.changePhonePreview(idx, chosenVal);
    root.refresh();
  }

  public void enableTabletPreviewCheckBox(boolean enable){
    if (root != null){
      if (!enable){
        changeFormPreviewSize(3, 296, 592);
      } else {
        getUserSettingChangeSize();
      }
      dropDownPhoneTablet.setVisible(enable);
    }
    dropDownPhoneTablet.setEnabled(enable);
  }

  public void enablePhonePreviewCheckBox(boolean enable){
    /* Commented out as dropDownPhonePreview is hidden
    if (root != null) {
      if (!enable) {
        changeFormPhonePreview(-1, "Classic");
      } else {
        getUserSettingChangePreview();
      }
      if (dropDownPhonePreview != null) {
        dropDownPhonePreview.setVisible(enable);
      }
    }
    if (dropDownPhonePreview != null) {
      dropDownPhonePreview.setEnabled(enable);
    }
    */
  }

  public void focusCheckbox() {
    HiddenComponentsToggle.setFocus(true);
  }

  public void show(MockForm form) {
    this.root = form;
    
    // Add to ViewerBox header
    ViewerBox viewerBox = ViewerBox.getViewerBox();
    viewerBox.getHeaderControls().clear();
    viewerBox.getHeaderControls().add(headerContainer);
    
    // Initialize states
    String sizing = projectEditor.getProjectSettingsProperty(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS,
        SettingsConstants.YOUNG_ANDROID_SETTINGS_SIZING);
    boolean fixed = (sizing.equals("Fixed"));
    dropDownPhoneTablet.setVisible(!fixed);
    if (fixed) {
      changeFormPreviewSize(3, 296, 592);
    } else {
      getUserSettingChangeSize();
    }

    /* Commented out dropdown visibility logic but ensuring Android Material is default */
    String previewStyle = projectEditor.getProjectSettingsProperty(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS,
        SettingsConstants.YOUNG_ANDROID_SETTINGS_THEME);
    if (previewStyle.equals("Classic")) {
       changeFormPhonePreview(0, "Android Material");
    } else {
       getUserSettingChangePreview();
    }

    HiddenComponentsManager manager = HiddenComponentsManager.getInstance();
    manager.setCurrentForm(form);
    Boolean state = Ode.getCurrentProjectEditor().getScreenCheckboxState(form.getName());
    boolean effectiveState = (state != null) ? state : false;
    LOG.info("Setting checkbox state for " + form.getName() + " to " + effectiveState);
    updateHiddenComponentsButton(effectiveState);
  }

  public void showHiddenComponentsCheckbox() {
    if (HiddenComponentsToggle != null) {
      HiddenComponentsToggle.setVisible(true);
    } else {
      LOG.severe("HiddenComponentsToggle is null in showHiddenComponentsCheckbox");
    }
  }

  public void hideHiddenComponentsCheckbox() {
    if (HiddenComponentsToggle != null) {
      HiddenComponentsToggle.setVisible(false);
    } else {
      LOG.severe("HiddenComponentsToggle is null in hideHiddenComponentsCheckbox");
    }
  }

  protected void bindUI() {
    YaVisibleComponentsPanel.YaVisibleComponentsPanelUiBinder uibinder =
        GWT.create(YaVisibleComponentsPanel.YaVisibleComponentsPanelUiBinder.class);
    uibinder.createAndBindUi(this);
  }
}
