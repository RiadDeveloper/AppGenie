package com.google.appinventor.client.explorer.youngandroid;

import static com.google.appinventor.client.Ode.MESSAGES;
import static com.google.gwt.i18n.client.DateTimeFormat.PredefinedFormat.DATE_TIME_MEDIUM;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.OdeMessages;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.client.explorer.project.ProjectSelectionChangeHandler;
import com.google.appinventor.client.wizards.ProjectDeleteDialogBox;
import com.google.appinventor.shared.rpc.ServerLayout;
import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.Element;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiFactory;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;
import com.google.gwt.user.client.Window;
import com.google.appinventor.client.utils.Promise;
import com.google.appinventor.client.settings.project.ProjectSettings;
import com.google.appinventor.shared.settings.SettingsConstants;
import com.google.gwt.user.client.ui.CheckBox;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.user.client.ui.Label;

import com.google.appinventor.client.widgets.TextButton;
import java.util.Date;

public class ProjectListItem extends Composite {
    interface ProjectListItemUiBinder extends UiBinder<FlowPanel, ProjectListItem> {}

    private static final ProjectListItemUiBinder UI_BINDER = GWT.create(ProjectListItemUiBinder.class);

    @UiField FlowPanel containerCover;
    @UiField FlowPanel container;
    @UiField Label nameLabel;
    @UiField Image projectIcon; // Project application icon
    @UiField Label dateModifiedLabel;
    @UiField Label dateCreatedLabel;
    @UiField CheckBox checkBox;
    @UiField TextButton downloadButton;
    @UiField TextButton moveButton;
    @UiField TextButton deleteButton;

    private final Project project;
    private ProjectSelectionChangeHandler changeHandler;

    public ProjectListItem(Project project) {
        initWidget(UI_BINDER.createAndBindUi(this));
        this.project = project;

        // Set download URL in data attribute
        this.getElement().setAttribute("data-exporturl",
            "application/octet-stream:" + project.getProjectName() + ".aia:" +
            GWT.getModuleBaseURL() + ServerLayout.DOWNLOAD_SERVLET_BASE +
            ServerLayout.DOWNLOAD_PROJECT_SOURCE + "/" + project.getProjectId());

        configureDraggable(this.getElement());

        DateTimeFormat dateTimeFormat = DateTimeFormat.getFormat(DATE_TIME_MEDIUM);
        Date dateCreated = new Date(project.getDateCreated());
        Date dateModified = new Date(project.getDateModified());

        nameLabel.setText(project.getProjectName());

        // Load project icon
        projectIcon.setUrl(GWT.getHostPageBaseURL() + "static/images/app_build_default_logo.png"); // Default icon
        
        ProjectSettings settings = project.getSettings();
        if (settings == null) {
            project.loadProjectNodes(); // This triggers settings load
            settings = project.getSettings();
        }

        if (settings != null) {
            settings.loadSettings().then(s -> {
                String iconFilename = s.getSettings(SettingsConstants.PROJECT_YOUNG_ANDROID_SETTINGS)
                    .getPropertyValue(SettingsConstants.YOUNG_ANDROID_SETTINGS_ICON);
                if (iconFilename != null && !iconFilename.isEmpty()) {
                    String iconUrl = GWT.getModuleBaseURL() + ServerLayout.DOWNLOAD_SERVLET_BASE + 
                        ServerLayout.DOWNLOAD_FILE + "/" + project.getProjectId() + "/assets/" + iconFilename;
                    projectIcon.setUrl(iconUrl);
                }
                return Promise.resolve(s);
            });
        }

        dateModifiedLabel.setText(dateTimeFormat.format(dateModified));
        dateCreatedLabel.setText(dateTimeFormat.format(dateCreated));

        container.addDomHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                Element target = event.getNativeEvent().getEventTarget().cast();
                if (!isButtonClicked(target)) {
                    // Show the loading dialog when the project begins to open
                    Ode.getInstance().getLoadingDialog().showDialog();
        
                    // Open the project
                    Ode.getInstance().openYoungAndroidProjectInDesigner(project);
                }
            }
        }, ClickEvent.getType());        
    }

    private boolean isButtonClicked(Element target) {
        return target == downloadButton.getElement() || target == deleteButton.getElement() || target == moveButton.getElement();
    }

    public void setSelectionChangeHandler(ProjectSelectionChangeHandler changeHandler) {
        this.changeHandler = changeHandler;
    }

    public boolean isSelected() {
        return checkBox.getValue();
    }

    public void setSelected(boolean selected) {
        checkBox.setValue(selected);
        if (selected) {
            container.addStyleDependentName("Highlighted");
        } else {
            container.removeStyleDependentName("Highlighted");
        }
    }

    public Project getProject() {
        return project;
    }

    @UiFactory
    public OdeMessages getMessages() {
        return MESSAGES;
    }

    @SuppressWarnings("unused")
    @UiHandler("checkBox")
    void toggleItemSelection(ClickEvent e) {
        setSelected(checkBox.getValue());
        changeHandler.onSelectionChange(checkBox.getValue());
    }

    @SuppressWarnings("unused")
    @UiHandler("downloadButton")
    void handleDownloadButtonClick(ClickEvent e) {
        e.stopPropagation();
        String downloadUrl = GWT.getModuleBaseURL() + ServerLayout.DOWNLOAD_SERVLET_BASE +
                             ServerLayout.DOWNLOAD_PROJECT_SOURCE + "/" + project.getProjectId();
        Window.Location.assign(downloadUrl);
    }

    @SuppressWarnings("unused")
    @UiHandler("deleteButton")
    void handleDeleteButtonClick(ClickEvent e) {
        e.stopPropagation();
        ProjectDeleteDialogBox deleteDialog = new ProjectDeleteDialogBox(project.getProjectName(), project.getProjectId());
        deleteDialog.showDialog();
    }

    @SuppressWarnings("unused")
    @UiHandler("moveButton")
    void handleMoveButtonClick(ClickEvent e) {
        e.stopPropagation();
        new com.google.appinventor.client.wizards.MoveProjectsWizard(project);
    }
    private static native void configureDraggable(Element el)/*-{
        if (el.getAttribute('draggable') != 'true') {
            el.setAttribute('draggable', 'true');
            el.addEventListener('dragstart', function(e) {
                e.dataTransfer.setData('DownloadURL', this.dataset.exporturl);
            });
        }
    }-*/;
}