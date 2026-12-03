package com.google.appinventor.client.wizards;

import com.google.appinventor.client.Ode;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.Label;
import com.google.appinventor.client.widgets.LabeledTextBox;
import com.google.appinventor.client.widgets.TextButton;

public class ProjectDeleteDialogBox {

    interface ProjectDeleteDialogBoxUiBinder extends UiBinder<DialogBox, ProjectDeleteDialogBox> {}
    private static ProjectDeleteDialogBoxUiBinder uiBinder = GWT.create(ProjectDeleteDialogBoxUiBinder.class);

    @UiField DialogBox projectDeleteDialog;
    @UiField LabeledTextBox projectDeleteInputName;
    @UiField TextButton projectCancelButton;
    @UiField TextButton projectDeleteButton;
    @UiField Label ProjectConfirmationMessage;


    private final String projectName;
    private final long projectId;

    public ProjectDeleteDialogBox(String projectName, long projectId) {
        this.projectName = projectName;
        this.projectId = projectId;
        uiBinder.createAndBindUi(this);

        // Set the confirmation message to match exactly as requested (from the screenshot)
        ProjectConfirmationMessage.setText("If you delete project it can't be recovered later. Confirm by entering the project name : " + projectName);
        
        projectDeleteInputName.getTextBox().getElement().setAttribute("aria-label", 
            "Project name input for deletion confirmation");

        // Cancel button hides the dialog
        projectCancelButton.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                projectDeleteDialog.hide();
            }
        });

        // Delete button triggers the delete confirmation
        projectDeleteButton.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                handleDeleteAction();
            }
        });
    }

    // Handle delete action with input validation
    private void handleDeleteAction() {
        String inputName = projectDeleteInputName.getText().trim();

        if (inputName.isEmpty() || !inputName.equals(projectName)) {
            triggerErrorShake();
        } else {
            // Call service to delete project if name matches
            Ode.getInstance().getProjectService().deleteProject(projectId, new AsyncCallback<Void>() {
                @Override
                public void onFailure(Throwable caught) {
                    com.google.gwt.user.client.Window.alert("An error occurred while deleting the project. Please try again.");
                }

                @Override
                public void onSuccess(Void result) {
                    Ode.getInstance().getProjectManager().removeDeletedProject(projectId);
                    projectDeleteDialog.hide();
                }
            });
        }
    }

    // Visually shake the text box on error
    private void triggerErrorShake() {
        final com.google.gwt.user.client.ui.TextBox tb = projectDeleteInputName.getTextBox();
        tb.addStyleName("ag-floating-input-error");
        tb.addStyleName("shake-error");
        
        new com.google.gwt.user.client.Timer() {
            @Override
            public void run() {
                tb.removeStyleName("shake-error");
            }
        }.schedule(400);
    }

    // Display dialog box, resetting error styling
    public void showDialog() {
        projectDeleteInputName.getTextBox().removeStyleName("ag-floating-input-error");
        projectDeleteInputName.getTextBox().setText("");
        projectDeleteDialog.center();
        projectDeleteDialog.show();
    }
}