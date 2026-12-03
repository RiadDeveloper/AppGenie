package com.google.appinventor.client.actions;

import com.google.appinventor.client.Ode;
import com.google.appinventor.shared.rpc.project.ProjectNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidAssetNode;
import com.google.appinventor.shared.rpc.project.youngandroid.YoungAndroidAssetsFolder;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.*;
import com.google.gwt.http.client.URL;
import com.google.gwt.user.client.ui.*;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.Window;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.client.explorer.project.ProjectChangeListener;
import com.google.appinventor.client.utils.Downloader;
import com.google.appinventor.shared.storage.StorageUtil;
import com.google.appinventor.client.OdeAsyncCallback;
import com.google.gwt.media.client.Video;
import com.google.gwt.user.client.Command;
import com.google.gwt.dom.client.Style;
import com.google.appinventor.client.ErrorReporter;
import com.google.appinventor.client.utils.Uploader;
import com.google.appinventor.client.youngandroid.TextValidators;
import com.google.appinventor.shared.rpc.ServerLayout;
import com.google.appinventor.shared.rpc.UploadResponse;

import static com.google.appinventor.client.Ode.MESSAGES;

public class AssetDialogboxAction implements ProjectChangeListener, Command {
    private YoungAndroidAssetsFolder assetsFolder;
    private Project project;
    private static AssetDialogboxAction instance;
    private DialogBox assetDialog;
    private VerticalPanel assetListContent;
    private TextButton closeButton;
    private TextButton uploadButton;
    private Label previewLabel;
    private Image previewImage;
    private Video previewVideo;
    private Label noPreviewLabel;
    private VerticalPanel previewPanel;
    private ScrollPanel scrollPanel;

    private void clearPreview() {
        previewLabel.setVisible(true);
        previewLabel.setText("Click on a file to preview");
        previewImage.setVisible(false);
        previewImage.setUrl(""); // Clear the image source
        if (previewVideo != null) {
            previewVideo.pause(); // Stop video playback
            previewVideo.setVisible(false);
            previewVideo.setSrc(""); // Clear the video source
        }
        noPreviewLabel.setVisible(false);
    }

    private void showDialog() {

        // Get the current project ID before showing dialog
        long currentProjectId = Ode.getInstance().getCurrentYoungAndroidProjectId();
        Project currentProject = Ode.getInstance().getProjectManager().getProject(currentProjectId);

        // Update project reference if needed
        if (currentProject != null && !currentProject.equals(project)) {
            setProject(currentProject);
        }
        if (assetDialog == null) {
            assetDialog = new DialogBox(false, true);
            assetDialog.setStyleName("ode-DialogBox");
            assetDialog.setGlassEnabled(true);
            assetDialog.setAnimationEnabled(true);
            assetDialog.setWidth("600px");
            assetDialog.setHeight("450px");

            // Custom Title Header
            HorizontalPanel headerPanel = new HorizontalPanel();
            headerPanel.setStyleName("asset-dialog-header");
            headerPanel.setWidth("100%");

            Label titleLabel = new Label("Assets Manager");
            titleLabel.setStyleName("asset-dialog-title");

            closeButton = new TextButton();
            closeButton.setFaIcon("\uf00d");
            closeButton.setStyleName("close-button");
            closeButton.addClickHandler(event -> {
                clearPreview(); // Clear preview before hiding
                assetDialog.hide();
            });

            headerPanel.add(titleLabel);
            headerPanel.add(closeButton);
            headerPanel.setCellHorizontalAlignment(titleLabel, HasHorizontalAlignment.ALIGN_LEFT);
            headerPanel.setCellHorizontalAlignment(closeButton, HasHorizontalAlignment.ALIGN_RIGHT);
            headerPanel.setCellVerticalAlignment(titleLabel, HasVerticalAlignment.ALIGN_MIDDLE);
            headerPanel.setCellVerticalAlignment(closeButton, HasVerticalAlignment.ALIGN_MIDDLE);

            // Main content panel
            HorizontalPanel mainPanel = new HorizontalPanel();
            mainPanel.setWidth("100%");
            mainPanel.setHeight("100%");

            // Left panel - Asset list
            VerticalPanel leftPanel = new VerticalPanel();
            leftPanel.setStyleName("assets-manager__left-panel");

            scrollPanel = new ScrollPanel();
            scrollPanel.setStyleName("asset-list-scroll");
            scrollPanel.setHeight("350px");

            assetListContent = new VerticalPanel();
            assetListContent.setStyleName("asset-list");
            scrollPanel.add(assetListContent);

            leftPanel.add(scrollPanel);

            // Right panel - Preview section
            VerticalPanel rightPanel = new VerticalPanel();
            rightPanel.setStyleName("assets-manager__right-panel");

            // Preview panel inside right panel
            previewPanel = new VerticalPanel();
            previewPanel.setStyleName("assets-manager__preview-panel");

            previewLabel = new Label("Click on a file to preview");
            previewLabel.setStyleName("asset-preview-label");

            previewImage = new Image();
            previewImage.setStyleName("asset-preview-image");
            previewImage.setVisible(false);

            noPreviewLabel = new Label("Preview is not available for this file type");
            noPreviewLabel.setStyleName("no-preview-label");
            noPreviewLabel.setVisible(false);

            previewPanel.add(previewLabel);
            previewPanel.add(previewImage);
            previewPanel.add(noPreviewLabel);

            // Upload button at the bottom
            uploadPanelContainer = new AbsolutePanel();
            uploadPanelContainer.setStyleName("upload-panel-container");
            uploadPanelContainer.setWidth("100%");

            VerticalPanel uploadPanel = new VerticalPanel();
            uploadPanel.setHorizontalAlignment(HasHorizontalAlignment.ALIGN_CENTER);

            uploadButton = new TextButton("Upload asset");
            uploadButton.setStyleName("upload-button");

            Label dragDropLabel = new Label("Or drag files here to upload");
            dragDropLabel.setStyleName("upload-drag-drop-label");

            uploadPanel.add(uploadButton);
            uploadPanel.add(dragDropLabel);
            uploadPanelContainer.add(uploadPanel);
            
            rightPanel.add(previewPanel);
            rightPanel.add(uploadPanelContainer);

            // Add panels to main layout
            mainPanel.add(leftPanel);
            mainPanel.add(rightPanel);

            AbsolutePanel wrapper = new AbsolutePanel();
            wrapper.setStyleName("asset-dialog-wrapper");

            VerticalPanel containerPanel = new VerticalPanel();
            containerPanel.add(headerPanel);
            containerPanel.add(mainPanel);
            containerPanel.setWidth("100%");

            wrapper.add(containerPanel);

            dropOverlay = new AbsolutePanel();
            dropOverlay.setStyleName("asset-drop-overlay");
            HTML feedMeHtml = new HTML(
                "<div class=\"feed-me-container\">" +
                "<div class=\"feed-me-text\">Feed me!</div>" +
                "<div class=\"ghost-box\">" +
                  "<svg width=\"120\" height=\"120\" viewBox=\"0 0 100 100\" fill=\"none\" xmlns=\"http://www.w3.org/2000/svg\">" + 
                    "<path d=\"M20 90 V50 C20 30, 80 30, 80 50 V90 Q72.5 80, 65 90 T50 90 T35 90 T20 90\" fill=\"#512da8\"/>" + 
                    "<circle cx=\"35\" cy=\"45\" r=\"4\" fill=\"white\"/>" + 
                    "<circle cx=\"65\" cy=\"45\" r=\"4\" fill=\"white\"/>" + 
                    "<path d=\"M35 65 L40 55 L45 65 L50 55 L55 65 L60 55 L65 65\" stroke=\"white\" stroke-width=\"2\" stroke-linecap=\"round\" stroke-linejoin=\"round\" fill=\"none\"/>" +
                  "</svg>" +
                  "<div class=\"rumble-bubble\">RUMBLE</div>" +
                "</div>" +
                "</div>"
            );
            dropOverlay.add(feedMeHtml);
            
            wrapper.add(dropOverlay, 0, 0);

            assetDialog.setWidget(wrapper);
            assetDialog.getCaption().asWidget().removeFromParent();

            // Set up drag and drop file uploader covering the upload area
            setupFileUpload();

            addDragDropListeners(wrapper.getElement());

            // Initialize with current project
            project = Ode.getInstance().getProjectManager()
                    .getProject(Ode.getInstance().getCurrentYoungAndroidProjectId());
            if (project != null) {
                ProjectNode assets = project.getRootNode().findNode("assets");
                if (assets instanceof YoungAndroidAssetsFolder) {
                    assetsFolder = (YoungAndroidAssetsFolder) assets;
                    refreshAssetList();
                }
            }
        }

        // Always refresh asset list when showing dialog
        clearPreview();
        refreshAssetList();
        assetDialog.center();
        assetDialog.show();
    }

    @Override
    public void execute() {
        showDialog();
    }

    public static AssetDialogboxAction getInstance() {
        if (instance == null) {
            instance = new AssetDialogboxAction();
        }
        return instance;
    }

    public void setProject(Project project) {
        this.project = project;
        if (project != null) {
            ProjectNode assets = project.getRootNode().findNode("assets");
            if (assets instanceof YoungAndroidAssetsFolder) {
                this.assetsFolder = (YoungAndroidAssetsFolder) assets;
                if (assetDialog != null && assetDialog.isShowing()) {
                    refreshAssetList();
                }
            }
        }
    }

    private void refreshAssetList() {
        if (assetListContent != null) {
            assetListContent.clear();

            // Verify current project
            long currentProjectId = Ode.getInstance().getCurrentYoungAndroidProjectId();
            if (project == null || project.getProjectId() != currentProjectId) {
                Project currentProject = Ode.getInstance().getProjectManager().getProject(currentProjectId);
                setProject(currentProject);
            }

            if (assetsFolder != null) {
                for (ProjectNode node : assetsFolder.getChildren()) {
                    if (node instanceof YoungAndroidAssetNode) {
                        assetListContent.add(createAssetListItem((YoungAndroidAssetNode) node));
                    }
                }
            }
        }
    }

    private Widget createAssetListItem(YoungAndroidAssetNode assetNode) {
        // Create a focus panel for click handling
        FocusPanel focusPanel = new FocusPanel();
        focusPanel.setStyleName("asset-item-focus");

        HorizontalPanel assetItem = new HorizontalPanel();
        assetItem.setStyleName("asset-item");

        // Asset name with icon
        HorizontalPanel namePanel = new HorizontalPanel();
        namePanel.setStyleName("asset-name-panel");

        String nodeName = assetNode.getName();
        if (nodeName.length() > 20) {
            nodeName = nodeName.substring(0, 8) + "..." + nodeName.substring(nodeName.length() - 9,
                    nodeName.length());
        }
        Label assetName = new Label(nodeName);
        assetName.setStyleName("asset-name");
        namePanel.add(assetName);

        // Action buttons
        HorizontalPanel actionPanel = new HorizontalPanel();
        actionPanel.setStyleName("asset-action-panel");
        actionPanel.setWidth("30%");

        TextButton downloadButton = new TextButton();
        downloadButton.setStyleName("asset-download-icon");
        downloadButton.setTitle("Download");
        downloadButton.setFaIcon("\uf019");
        downloadButton.addClickHandler(event -> {
            event.stopPropagation(); // Prevent triggering the parent's click
            handleDownloadAsset(assetNode);
        });

        TextButton deleteButton = new TextButton();
        deleteButton.setStyleName("asset-delete-icon");
        deleteButton.setTitle("Delete");
        deleteButton.setFaIcon("\uf1f8");
        deleteButton.addClickHandler(event -> {
            event.stopPropagation(); // Prevent triggering the parent's click
            handleDeleteAsset(assetNode);
        });

        actionPanel.add(downloadButton);
        actionPanel.add(deleteButton);

        assetItem.add(namePanel);
        assetItem.add(actionPanel);

        // Add the asset item to the focus panel
        focusPanel.add(assetItem);

        // Add click handler for preview to the focus panel
        focusPanel.addClickHandler(event -> showPreview(assetNode));

        return focusPanel;
    }

    private AbsolutePanel dropOverlay;
    private AbsolutePanel uploadPanelContainer;
    private FileUpload currentFileUpload;

    public void showGhostOverlay() {
        if (dropOverlay != null) {
            dropOverlay.addStyleName("active");
        }
        if (currentFileUpload != null) {
            currentFileUpload.addStyleName("asset-dialog-fullscreen-upload");
        }
    }

    public void hideGhostOverlay() {
        if (dropOverlay != null) {
            dropOverlay.removeStyleName("active");
        }
        if (currentFileUpload != null) {
            currentFileUpload.removeStyleName("asset-dialog-fullscreen-upload");
        }
    }

    private native void addDragDropListeners(com.google.gwt.dom.client.Element elem) /*-{
        var dragTimer;
        var that = this;
        elem.addEventListener('dragover', function(e) {
            if (e.dataTransfer.types && (e.dataTransfer.types.indexOf('Files') >= 0 || e.dataTransfer.types.indexOf('text/uri-list') >= 0)) {
                e.preventDefault();
                that.@com.google.appinventor.client.actions.AssetDialogboxAction::showGhostOverlay()();
                window.clearTimeout(dragTimer);
            }
        });
        elem.addEventListener('dragleave', function(e) {
            dragTimer = window.setTimeout(function() {
                that.@com.google.appinventor.client.actions.AssetDialogboxAction::hideGhostOverlay()();
            }, 50);
        });
        elem.addEventListener('drop', function(e) {
            that.@com.google.appinventor.client.actions.AssetDialogboxAction::hideGhostOverlay()();
        });
    }-*/;

    private void setupFileUpload() {
        if (project == null || assetsFolder == null) {
            return;
        }

        if (currentFileUpload != null) {
            currentFileUpload.removeFromParent();
        }

        currentFileUpload = new FileUpload();
        currentFileUpload.setName("uploadFile");
        currentFileUpload.setStyleName("upload-drag-drop-input");
        
        currentFileUpload.addChangeHandler(new ChangeHandler() {
            @Override
            public void onChange(ChangeEvent event) {
                String uploadFilename = currentFileUpload.getFilename();
                if (!uploadFilename.isEmpty()) {
                    final String filename = makeValidFilename(uploadFilename);
                    if (!TextValidators.isValidCharFilename(filename)) {
                        Window.alert(MESSAGES.malformedFilename());
                        setupFileUpload();
                        return;
                    }
                    if (!TextValidators.isValidLengthFilename(filename)) {
                        Window.alert(MESSAGES.filenameBadSize());
                        setupFileUpload();
                        return;
                    }

                    String uploadUrl = GWT.getModuleBaseURL() + ServerLayout.UPLOAD_SERVLET + "/" +
                            ServerLayout.UPLOAD_FILE + "/" + project.getProjectId() + "/" +
                            assetsFolder.getFileId() + "/" + filename;

                    ErrorReporter.reportInfo(MESSAGES.fileUploadingMessage(filename));
                    Uploader.getInstance().upload(currentFileUpload, uploadUrl,
                            new OdeAsyncCallback<UploadResponse>(MESSAGES.fileUploadError()) {
                                @Override
                                public void onSuccess(UploadResponse uploadResponse) {
                                    if (uploadResponse.getStatus() == UploadResponse.Status.SUCCESS) {
                                        ErrorReporter.hide();
                                        String uploadedFileId = assetsFolder.getFileId() + "/" + filename;
                                        YoungAndroidAssetNode uploadedFileNode = new YoungAndroidAssetNode(filename,
                                                uploadedFileId);
                                        uploadedFileNode = (YoungAndroidAssetNode) project.addNode(assetsFolder,
                                                uploadedFileNode);
                                        Ode.getInstance().updateModificationDate(project.getProjectId(),
                                                uploadResponse.getModificationDate());
                                        refreshAssetList();
                                    }
                                    setupFileUpload();
                                }

                                @Override
                                public void onFailure(Throwable caught) {
                                    super.onFailure(caught);
                                    setupFileUpload();
                                }
                            });
                }
            }
        });

        uploadPanelContainer.add(currentFileUpload, 0, 0);
    }

    private String makeValidFilename(String uploadFilename) {
        // Strip leading path off filename.
        // We need to support both Unix ('/') and Windows ('\\') separators.
        String filename = uploadFilename.substring(
                Math.max(uploadFilename.lastIndexOf('/'), uploadFilename.lastIndexOf('\\')) + 1);
        // Strip out whitespace from the filename
        filename = filename.replaceAll("\\s", "");
        return filename;
    }

    private void showPreview(YoungAndroidAssetNode assetNode) {
        if (assetNode == null) {
            previewLabel.setVisible(true);
            previewImage.setVisible(false);
            if (previewVideo != null) {
                previewVideo.pause(); // Stop video playback
                previewVideo.setVisible(false);
            }
            noPreviewLabel.setVisible(false);
            previewLabel.setText("No asset selected");
            return;
        }

        String fileName = assetNode.getName().toLowerCase();
        if (fileName.endsWith(".png") || fileName.endsWith(".jpg") ||
                fileName.endsWith(".jpeg") || fileName.endsWith(".gif")) {

            previewLabel.setVisible(false);
            previewImage.setVisible(true);
            noPreviewLabel.setVisible(false);

            if (previewVideo != null) {
                previewVideo.pause(); // Ensure video stops playing
                previewVideo.setVisible(false);
            }

            final Ode ode = Ode.getInstance();
            String filePath = StorageUtil.getFilePath(project.getProjectId(), assetNode.getFileId());
            String baseUrl = GWT.getHostPageBaseURL();
            String previewUrl = baseUrl + "ode/" + filePath;

            previewImage.setUrl(previewUrl);
            previewImage.setWidth("auto");
            previewImage.setHeight("270px");

        } else if (fileName.endsWith(".mp4") || fileName.endsWith(".webm") ||
                fileName.endsWith(".ogg") || fileName.endsWith(".mov")) {

            previewLabel.setVisible(false);
            previewImage.setVisible(false);
            noPreviewLabel.setVisible(false);

            if (previewVideo == null) {
                previewVideo = Video.createIfSupported();
                if (previewVideo != null) {
                    previewVideo.setStyleName("asset-preview-video");
                    previewVideo.setControls(true);
                    previewVideo.setWidth("100%");
                    previewVideo.setHeight("230px");
                    previewPanel.insert(previewVideo, 2); // Insert after videoPreviewLabel
                }
            }

            if (previewVideo != null) {
                previewVideo.setVisible(true);
                final Ode ode = Ode.getInstance();
                String filePath = StorageUtil.getFilePath(project.getProjectId(), assetNode.getFileId());
                String baseUrl = GWT.getHostPageBaseURL();
                String previewUrl = baseUrl + "ode/" + filePath;

                previewVideo.setSrc(previewUrl);
            } else {
                previewLabel.setVisible(true);
                previewLabel.setText("Video preview is not supported in your browser");
            }
        } else {
            previewLabel.setVisible(false);
            previewImage.setVisible(false);
            if (previewVideo != null) {
                previewVideo.pause(); // Ensure video stops playing
                previewVideo.setVisible(false);
            }
            noPreviewLabel.setVisible(true);
        }
    }

    private void handleDownloadAsset(YoungAndroidAssetNode assetNode) {
        if (assetNode == null || project == null) {
            Window.alert("Error: Asset or project not found");
            return;
        }

        try {
            final Ode ode = Ode.getInstance();
            String filePath = StorageUtil.getFilePath(project.getProjectId(), assetNode.getFileId());

            ode.getProjectService().load(project.getProjectId(), assetNode.getFileId(),
                    new OdeAsyncCallback<String>(MESSAGES.downloadFileError()) {
                        @Override
                        public void onSuccess(String result) {
                            if (result != null && !result.isEmpty()) {
                                Downloader.getInstance().download(filePath);
                            } else {
                                Window.alert("Error: File not found or is empty.");
                            }
                        }
                    });
        } catch (Exception e) {
            Window.alert("Error downloading asset: " + e.getMessage());
        }
    }

    private void handleDeleteAsset(YoungAndroidAssetNode assetNode) {
        if (assetNode == null || project == null) {
            Window.alert("Error: Asset or project not found");
            return;
        }

        boolean confirm = Window.confirm(
                "Are you sure you want to delete this file?\n" +
                        "This action will permanently remove the file from the AppGenie server. Additionally, parts of your application may still reference this file, requiring you to update them manually.\n\n"
                        +
                        "File Name: '" + assetNode.getName() + "'");

        if (confirm) {
            final Ode ode = Ode.getInstance();

            ode.getProjectService().deleteFile(
                    ode.getSessionId(),
                    project.getProjectId(),
                    assetNode.getFileId(),
                    new OdeAsyncCallback<Long>(MESSAGES.deleteFileError()) {
                        @Override
                        public void onSuccess(Long date) {
                            project.deleteNode(assetNode);
                            if (assetsFolder != null) {
                                assetsFolder.removeChild(assetNode);
                            }
                            ode.updateModificationDate(project.getProjectId(), date);
                            refreshAssetList();
                            clearPreview();
                        }
                    });
        }
    }

    @Override
    public void onProjectLoaded(Project project) {
        if (project != null) {
            refreshAssetList();
        }
    }

    @Override
    public void onProjectNodeAdded(Project project, ProjectNode node) {
        if (node instanceof YoungAndroidAssetNode) {
            refreshAssetList();
        }
    }

    @Override
    public void onProjectNodeRemoved(Project project, ProjectNode node) {
        if (node instanceof YoungAndroidAssetNode) {
            refreshAssetList();
        }
    }
}