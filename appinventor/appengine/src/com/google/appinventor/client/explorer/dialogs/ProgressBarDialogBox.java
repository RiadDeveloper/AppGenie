package com.google.appinventor.client.explorer.dialogs;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.editor.designer.DesignerEditor;
import com.google.appinventor.client.editor.simple.components.MockForm;
import com.google.appinventor.client.editor.youngandroid.YaFormEditor;
import com.google.appinventor.client.editor.youngandroid.YaProjectEditor;
import com.google.appinventor.client.explorer.commands.MiniProgressBar;
import com.google.appinventor.client.explorer.commands.ShowProgressBarCommand;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.shared.rpc.RpcResult;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidProjectNode;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.HorizontalPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.VerticalPanel;

import static com.google.appinventor.client.Ode.MESSAGES;

/**
 * A dialog containing a progress bar. This was originally defined in
 * {@link ShowProgressBarCommand}, but has utility in other parts of App Inventor so it was moved
 * to its own class.
 */
public class ProgressBarDialogBox extends DialogBox {
  private int progressBarShow = 0;
  private TextButton dismissButton;
  private HTML circleSvgWrapper;
  private Label circlePercentLabel;
  private Label circleStatusLabel;
  private Label bottomPercentText;
  private Label bottomStatusLabel;
  private FlowPanel linearProgressFill;
  private FlowPanel[] stepPanels;
  private String serviceName;
  private String[] stepNames = {
    "Initializing Environment",
    "Resolving Dependencies",
    "Optimizing Resources",
    "Compiling Java Code",
    "Signing APK"
  };

  //constructor
  public ProgressBarDialogBox(String serviceName, ProjectNode projectNode) {
    super(false, true);
    this.serviceName = serviceName;
    setStylePrimaryName("build-progress-dialog");
    setGlassEnabled(true);
    setAnimationEnabled(true);

    String projectName = projectNode.getName();
    String packageName = "unknown";
    if (projectNode instanceof YoungAndroidProjectNode) {
       packageName = ((YoungAndroidProjectNode) projectNode).getPackageNode().getPackageName();
    }
    String versionName = "1.0";
    String versionCode = "1";
    String appName = projectName;

    YaProjectEditor projEditor = (YaProjectEditor) Ode.getInstance().getEditorManager().getOpenProjectEditor(projectNode.getProjectId());
    if (projEditor != null) {
      DesignerEditor<?, ?, ?, ?, ?> formEditor = projEditor.getFormFileEditor("Screen1");
      if (formEditor != null && formEditor instanceof YaFormEditor) {
        MockForm screen1 = ((YaFormEditor) formEditor).getForm();
        if (screen1 != null) {
          String vName = screen1.getPropertyValue("VersionName");
          if (vName != null && !vName.isEmpty()) versionName = vName;
          String vCode = screen1.getPropertyValue("VersionCode");
          if (vCode != null && !vCode.isEmpty()) versionCode = vCode;
          String aName = screen1.getPropertyValue("AppName");
          if (aName != null && !aName.isEmpty()) appName = aName;
          String pName = screen1.getPropertyValue("PackageName");
          if (pName != null && !pName.isEmpty()) packageName = pName;
        }
      }
    }

    FlowPanel dialogBody = new FlowPanel();
    dialogBody.setStyleName("build-progress-body");

    // ----- Top Header -----
    FlowPanel topHeader = new FlowPanel();
    topHeader.setStyleName("build-progress-top-header");

    FlowPanel topLeft = new FlowPanel();
    topLeft.setStyleName("build-progress-top-left");
    HTML appIcon = new HTML("<div class='build-progress-app-icon'><svg viewBox='0 0 24 24' fill='none' stroke='#e65100' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'><polyline points='4 17 10 11 4 5'></polyline><line x1='12' y1='19' x2='20' y2='19'></line></svg></div>");
    topLeft.add(appIcon);

    FlowPanel topTitleArea = new FlowPanel();
    topTitleArea.setStyleName("build-progress-top-title-area");
    Label titleLabel = new Label(projectName);
    titleLabel.setStyleName("build-progress-app-title");
    Label pipelineLabel = new Label("Build Pipeline: Android Release");
    pipelineLabel.setStyleName("build-progress-pipeline-label");
    topTitleArea.add(titleLabel);
    topTitleArea.add(pipelineLabel);
    topLeft.add(topTitleArea);

    FlowPanel topRight = new FlowPanel();
    topRight.setStyleName("build-progress-top-right");
    HTML statusDot = new HTML("<div class='build-progress-status-dot'></div>");
    Label statusLabel = new Label("Build in progress");
    statusLabel.setStyleName("build-progress-status-label");
    topRight.add(statusDot);
    topRight.add(statusLabel);

    topHeader.add(topLeft);
    topHeader.add(topRight);
    dialogBody.add(topHeader);

    // ----- Content Area -----
    FlowPanel contentArea = new FlowPanel();
    contentArea.setStyleName("build-progress-content-area");

    // ----- Left Panel -----
    FlowPanel leftPanel = new FlowPanel();
    leftPanel.setStyleName("build-progress-left-panel");

    // Circle Area
    FlowPanel circleArea = new FlowPanel();
    circleArea.setStyleName("build-progress-circle-area");
    FlowPanel circleContainer = new FlowPanel();
    circleContainer.setStyleName("build-progress-circle-container");
    
    circleSvgWrapper = new HTML("");
    circleSvgWrapper.setStyleName("build-progress-circle-svg-wrapper");
    circleContainer.add(circleSvgWrapper);

    FlowPanel circleText = new FlowPanel();
    circleText.setStyleName("build-progress-circle-text");
    circlePercentLabel = new Label("0%");
    circlePercentLabel.setStyleName("build-progress-circle-percent");
    circleStatusLabel = new Label("COMPILING...");
    circleStatusLabel.setStyleName("build-progress-circle-status");
    circleText.add(circlePercentLabel);
    circleText.add(circleStatusLabel);
    circleContainer.add(circleText);

    circleArea.add(circleContainer);
    leftPanel.add(circleArea);

    // Bottom Bar Area
    FlowPanel bottomBarArea = new FlowPanel();
    bottomBarArea.setStyleName("build-progress-bottom-bar-area");
    
    FlowPanel labelsRow = new FlowPanel();
    labelsRow.setStyleName("build-progress-bottom-bar-labels");
    bottomStatusLabel = new Label("Initializing Environment");
    bottomStatusLabel.setStyleName("build-progress-bottom-status");
    bottomPercentText = new Label("Estimated time remaining: calculating...");
    bottomPercentText.setStyleName("build-progress-bottom-percent-text");
    labelsRow.add(bottomStatusLabel);
    labelsRow.add(bottomPercentText);
    bottomBarArea.add(labelsRow);
    
    linearProgressFill = new FlowPanel(); // Kept so other parts of code don't throw NPE
    
    leftPanel.add(bottomBarArea);
    contentArea.add(leftPanel);

    // ----- Right Panel -----
    FlowPanel rightPanel = new FlowPanel();
    rightPanel.setStyleName("build-progress-right-panel");

    Label stepsTitle = new Label("Build Steps");
    stepsTitle.setStyleName("build-progress-steps-title");
    rightPanel.add(stepsTitle);

    FlowPanel stepsList = new FlowPanel();
    stepsList.setStyleName("build-progress-steps-list");
    stepPanels = new FlowPanel[5];
    for (int i = 0; i < 5; i++) {
        FlowPanel step = new FlowPanel();
        step.setStyleName("build-progress-step pending");
        HTML stepIcon = new HTML("<div class='build-progress-step-icon'><svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='3' stroke-linecap='round' stroke-linejoin='round'><circle cx='12' cy='12' r='8'></circle></svg></div>");
        Label stepText = new Label(stepNames[i]);
        stepText.setStyleName("build-progress-step-text");
        step.add(stepIcon);
        step.add(stepText);
        stepPanels[i] = step;
        stepsList.add(step);
    }
    rightPanel.add(stepsList);

    // Metadata
    FlowPanel metaBox = new FlowPanel();
    metaBox.setStyleName("build-progress-metadata");
    addMetaRow(metaBox, "APK NAME", appName, "APK VERSION", versionName);
    addMetaRow(metaBox, "PACKAGE NAME", packageName, "VERSION NAME", versionName);
    rightPanel.add(metaBox);

    // Cancel Button
    FlowPanel cancelBox = new FlowPanel();
    cancelBox.setStyleName("build-progress-cancel");
    dismissButton = new TextButton("Cancel Build");
    dismissButton.setStyleName("build-progress-cancel-btn");
    dismissButton.setFaIcon("\uf00d");
    dismissButton.addClickHandler(event -> {
        hide();
        progressBarShow++;
    });
    cancelBox.add(dismissButton);
    rightPanel.add(cancelBox);

    contentArea.add(rightPanel);
    dialogBody.add(contentArea);
    setWidget(dialogBody);

    setProgress(0, "Initialize Project");
  }

  private void addMetaRow(FlowPanel container, String labelText1, String valueText1, String labelText2, String valueText2) {
      FlowPanel row = new FlowPanel();
      row.setStyleName("build-progress-meta-row");
      
      FlowPanel cell1 = new FlowPanel();
      cell1.setStyleName("build-progress-meta-cell");
      Label label1 = new Label(labelText1);
      label1.setStyleName("build-progress-meta-label");
      Label value1 = new Label(valueText1);
      value1.setStyleName("build-progress-meta-value");
      cell1.add(label1);
      cell1.add(value1);
      row.add(cell1);

      FlowPanel cell2 = new FlowPanel();
      cell2.setStyleName("build-progress-meta-cell");
      Label label2 = new Label(labelText2);
      label2.setStyleName("build-progress-meta-label");
      Label value2 = new Label(valueText2);
      value2.setStyleName("build-progress-meta-value");
      cell2.add(label2);
      cell2.add(value2);
      row.add(cell2);
      
      container.add(row);
  }

  public void clear() {
    bottomStatusLabel.setText("");
  }

  public void setProgress(int progress, String message) {
    circlePercentLabel.setText(progress + "%");
    linearProgressFill.setWidth(progress + "%");
    
    // Remove HTML tags for clean label display
    String cleanMessage = message.replaceAll("<[^>]*>", "").trim();
    if (cleanMessage.isEmpty()) {
       cleanMessage = "Compiling...";
    }
    circleStatusLabel.setText("Compiling..."); 
    
    bottomPercentText.setText(progress + "% Compiling");

    // Circular progress SVG logic
    double r = 85; 
    double c = Math.PI * (r * 2);
    double pct = Math.max(0, ((100.0 - progress) / 100.0) * c);
    String svgHTML = "<svg class='build-progress-circle-svg' viewBox='0 0 200 200'>"
        + "<circle class='build-progress-circle-bg' cx='100' cy='100' r='" + r + "'></circle>"
        + "<circle class='build-progress-circle-path' cx='100' cy='100' r='" + r + "' "
        + "stroke-dasharray='" + c + "' stroke-dashoffset='" + pct + "'></circle>"
        + "</svg>";
    circleSvgWrapper.setHTML(svgHTML);

    // Step calculation logic
    int currentStepIndex = 0;
    if (progress <= 15) {
      currentStepIndex = 0;
    } else if (progress <= 35) {
      currentStepIndex = 1;
    } else if (progress <= 85) {
      currentStepIndex = 2;
    } else if (progress < 95) {
      currentStepIndex = 3;
    } else {
      currentStepIndex = 4;
    }

    if (progress > 0) {
        bottomStatusLabel.setText(stepNames[currentStepIndex]);
    } else {
        bottomStatusLabel.setText(cleanMessage);
    }

    // Update Steps list UI
    for (int i = 0; i < 5; i++) {
        if (i < currentStepIndex) {
            stepPanels[i].setStyleName("build-progress-step done");
            HTML icon = (HTML) stepPanels[i].getWidget(0);
            icon.setHTML("<div class='build-progress-step-icon'><svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='3' stroke-linecap='round' stroke-linejoin='round'><polyline points='20 6 9 17 4 12'></polyline></svg></div>");
        } else if (i == currentStepIndex) {
            stepPanels[i].setStyleName("build-progress-step active");
            HTML icon = (HTML) stepPanels[i].getWidget(0);
            icon.setHTML("<div class='build-progress-step-icon'><svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='3' stroke-linecap='round' stroke-linejoin='round'><circle cx='12' cy='12' r='4' class='filled'></circle></svg></div>");
        } else {
            stepPanels[i].setStyleName("build-progress-step pending");
            HTML icon = (HTML) stepPanels[i].getWidget(0);
            icon.setHTML("<div class='build-progress-step-icon'><svg viewBox='0 0 24 24' fill='none' stroke='currentColor' stroke-width='3' stroke-linecap='round' stroke-linejoin='round'><circle cx='12' cy='12' r='8'></circle></svg></div>");
        }
    }
  }

  public void showDismissButton() {
    dismissButton.setVisible(true);
  }

  public int getProgressBarShow() {
    return progressBarShow;
  }
}
