package com.google.appinventor.client.wizards;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.explorer.folder.ProjectFolder;
import com.google.appinventor.client.widgets.LabeledTextBox;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.TextBox;

public class FolderDeleteDialogBox {

    interface FolderDeleteDialogBoxUiBinder extends UiBinder<Dialog, FolderDeleteDialogBox> {}
    private static FolderDeleteDialogBoxUiBinder uiBinder = GWT.create(FolderDeleteDialogBoxUiBinder.class);

    @UiField Dialog folderDeleteDialog;
    @UiField LabeledTextBox folderDeleteInputName;
    @UiField TextButton folderCancelButton;
    @UiField TextButton folderDeleteButton;
    @UiField Label folderConfirmationMessage;
    @UiField Label errorLabel;

    private final ProjectFolder folder;
    private final String folderName;

    public FolderDeleteDialogBox(ProjectFolder folder) {
        this.folder = folder;
        this.folderName = folder.getName();
        uiBinder.createAndBindUi(this);

        folderConfirmationMessage.setText("To delete this folder and all its contents, please enter the folder name: " + folderName);
        
        folderDeleteInputName.getTextBox().getElement().setAttribute("aria-label", 
            "Folder name input for deletion confirmation");

        folderCancelButton.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                folderDeleteDialog.hide();
            }
        });

        folderDeleteButton.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                handleDeleteAction();
            }
        });
    }

    private void handleDeleteAction() {
        String inputName = folderDeleteInputName.getText().trim();

        if (inputName.isEmpty() || !inputName.equals(folderName)) {
            triggerErrorShake();
        } else {
            // Call FolderManager to handle recursive deletion
            Ode.getInstance().getFolderManager().removeFolderPermanently(folder);
            folderDeleteDialog.hide();
        }
    }

    private void triggerErrorShake() {
        final TextBox tb = folderDeleteInputName.getTextBox();
        tb.addStyleName("ag-floating-input-error");
        tb.addStyleName("shake-error");
        
        new Timer() {
            @Override
            public void run() {
                tb.removeStyleName("shake-error");
            }
        }.schedule(400);
    }

    public void showDialog() {
        folderDeleteInputName.getTextBox().removeStyleName("ag-floating-input-error");
        folderDeleteInputName.getTextBox().setText("");
        folderDeleteDialog.center();
        folderDeleteDialog.show();
    }
}
