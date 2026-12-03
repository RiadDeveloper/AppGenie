// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2021-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.explorer.folder;

import com.google.appinventor.client.explorer.folder.ProjectFolder;
import com.google.gwt.user.client.ui.TreeItem;

public class FolderTreeItem extends TreeItem {

  private ProjectFolder folder;

  public FolderTreeItem(ProjectFolder folder) {
    super();
    this.folder = folder;
    String folderName = folder.getName();
    if ("*global*".equals(folderName)) {
      folderName = "My Projects";
    }
    setHTML("<div class='folder-item-content'><i class='fa-light fa-folder folder-icon'></i><span>" + folderName + "</span></div>");
  }

  public ProjectFolder getFolder() {
    return folder;
  }
}
