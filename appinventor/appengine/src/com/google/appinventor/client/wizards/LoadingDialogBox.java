package com.google.appinventor.client.wizards;

import com.google.gwt.user.client.ui.DialogBox;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.Image;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.core.client.GWT;
import com.google.gwt.user.client.ui.Widget;
import com.google.gwt.animation.client.AnimationScheduler;
import com.google.gwt.user.client.Timer;

public class LoadingDialogBox {

    interface LoadingDialogBoxUiBinder extends UiBinder<Widget, LoadingDialogBox> {}
    private static LoadingDialogBoxUiBinder uiBinder = GWT.create(LoadingDialogBoxUiBinder.class);

    // Reference to the DialogBox defined in XML
    @UiField DialogBox loadingDialog;

    public LoadingDialogBox() {
        // Initialize and bind the UI from the XML file
        uiBinder.createAndBindUi(this);

    }

    // Show the loading dialog
    public void showDialog() {
        loadingDialog.center();
        loadingDialog.show();
    }

    // Hide the loading dialog with a delay of 3 seconds
    public void hideDialog() {
        Timer timer = new Timer() {
            @Override
            public void run() {
                loadingDialog.hide();
            }
        };
        timer.schedule(3000); // Delay of 3 seconds
    }
}