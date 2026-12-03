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
import com.google.gwt.user.client.ui.DialogBox;

public class RenameFolderDialogBox {

    interface RenameFolderDialogBoxUiBinder extends UiBinder<Dialog, RenameFolderDialogBox> {}
    private static RenameFolderDialogBoxUiBinder uiBinder = GWT.create(RenameFolderDialogBoxUiBinder.class);

    @UiField Dialog renameDialog;
    @UiField LabeledTextBox inputName;
    @UiField TextButton cancelButton;
    @UiField TextButton renameButton;

    private final ProjectFolder folder;

    public RenameFolderDialogBox(ProjectFolder folder) {
        this.folder = folder;
        uiBinder.createAndBindUi(this);

        inputName.setText(folder.getName());
        inputName.getTextBox().getElement().setAttribute("aria-label", "New folder name");

        cancelButton.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                renameDialog.hide();
            }
        });

        renameButton.addClickHandler(new ClickHandler() {
            @Override
            public void onClick(ClickEvent event) {
                handleRenameAction();
            }
        });
        
        renameDialog.center();
    }

    private void handleRenameAction() {
        String newName = inputName.getText().trim();
        if (!newName.isEmpty() && !newName.equals(folder.getName())) {
            folder.setName(newName);
            Ode.getInstance().getFolderManager().saveAllFolders();
            Ode.getInstance().getFolderManager().fireFolderRenamed(folder);
        }
        renameDialog.hide();
    }
}
