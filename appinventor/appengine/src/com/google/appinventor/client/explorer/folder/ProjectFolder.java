package com.google.appinventor.client.explorer.folder;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.client.explorer.project.ProjectSelectionChangeHandler;
import com.google.appinventor.client.explorer.youngandroid.ProjectList;
import com.google.appinventor.client.explorer.youngandroid.ProjectListItem;
import com.google.appinventor.client.boxes.ProjectListBox;
import com.google.appinventor.client.widgets.TextButton;
import com.google.appinventor.client.components.Icon;
import com.google.appinventor.client.UiStyleFactory;
import com.google.gwt.core.client.GWT;
import com.google.gwt.dom.client.Element;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.json.client.JSONArray;
import com.google.gwt.json.client.JSONNumber;
import com.google.gwt.json.client.JSONObject;
import com.google.gwt.json.client.JSONString;
import com.google.gwt.json.client.JSONValue;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;
import com.google.gwt.user.client.ui.CheckBox;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.FocusPanel;
import com.google.gwt.user.client.ui.Label;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class ProjectFolder extends Composite {
  interface ProjectFolderUiBinder extends UiBinder<FlowPanel, ProjectFolder> { }
  private static final ProjectFolderUiBinder UI_BINDER = GWT.create(ProjectFolderUiBinder.class);

  private static final DateTimeFormat DATE_FORMAT = DateTimeFormat.getFormat(DateTimeFormat.PredefinedFormat.DATE_TIME_MEDIUM);

  private String name;
  private final long dateCreated;
  private long dateModified;
  private final List<ProjectFolder> children;
  private final List<Project> projects;
  private final List<ProjectListItem> projectListItems;
  private ProjectSelectionChangeHandler selectionChangeHandler;
  private ProjectFolder parent;
  protected boolean isExpanded = false;

  @UiField protected FlowPanel container;
  @UiField protected FlowPanel childrenContainer;
  @UiField protected Label nameLabel;
  @UiField protected Label dateModifiedLabel;
  @UiField protected Label dateCreatedLabel;
  @UiField protected CheckBox checkBox;
  @UiField protected Icon expandButton;
  @UiField protected FocusPanel expandbuttonFocusPanel;
  @UiField protected TextButton deleteButton;
  @UiField protected TextButton renameButton;
  @UiField protected TextButton moveButton;

  public ProjectFolder(String name, long dateCreated, long dateModified, ProjectFolder parent) {
    initWidget(UI_BINDER.createAndBindUi(this));
    this.name = name;
    nameLabel.setText(name);
    this.dateCreated = dateCreated;
    this.dateCreatedLabel.setText(DATE_FORMAT.format(new Date(dateCreated)));
    this.dateModified = dateModified;
    this.dateModifiedLabel.setText(DATE_FORMAT.format(new Date(dateModified)));
    this.parent = parent;
    this.children = new ArrayList<>();
    this.projects = new ArrayList<>();
    this.projectListItems = new ArrayList<>();

    container.addDomHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        Element target = event.getNativeEvent().getEventTarget().cast();
        if (target != checkBox.getElement() && target != deleteButton.getElement() && target != expandButton.getElement() && target != expandbuttonFocusPanel.getElement() && target != renameButton.getElement() && target != moveButton.getElement()) {
          Ode.getInstance().getProjectList().setFolder(ProjectFolder.this);
        }
      }
    }, ClickEvent.getType());

    if ("*trash*".equals(name) || "*global*".equals(name)) {
      deleteButton.setVisible(false);
      renameButton.setVisible(false);
      moveButton.setVisible(false);
    }
  }

  public ProjectFolder(String name, long dateCreated, ProjectFolder parent) {
    this(name, dateCreated, dateCreated, parent);
  }

  public ProjectFolder(JSONObject json, ProjectFolder parent, UiStyleFactory uiFactory) {
    this(json.get(FolderJSONKeys.NAME).isString().stringValue(),
        (long) json.get(FolderJSONKeys.DATE_CREATED).isNumber().doubleValue(),
        (long) json.get(FolderJSONKeys.DATE_MODIFIED).isNumber().doubleValue(),
        parent);

    JSONArray projectIds = json.get(FolderJSONKeys.PROJECTS).isArray();
    for (int i = 0; i < projectIds.size(); i++) {
      long projectId = (long) projectIds.get(i).isNumber().doubleValue();
      Project project = Ode.getInstance().getProjectManager().getProject(projectId);
      if (project != null) {
        addProject(project);
      }
    }

    JSONArray childFolders = json.get(FolderJSONKeys.CHILD_FOLDERS).isArray();
    for (int i = 0; i < childFolders.size(); i++) {
      children.add(uiFactory.createProjectFolder(childFolders.get(i).isObject(), this));
    }
  }

  public String getName() {
    return name;
  }

  public void setName(String name) {
    this.name = name;
    this.nameLabel.setText(name);
    this.dateModified = System.currentTimeMillis();
    this.dateModifiedLabel.setText(DATE_FORMAT.format(new Date(dateModified)));
  }

  public long getDateCreated() {
    return dateCreated;
  }

  public long getDateModified() {
    return dateModified;
  }

  public List<ProjectFolder> getChildFolders() {
    return children;
  }

  public List<Project> getProjects() {
    return projects;
  }

  public ProjectFolder getParentFolder() {
    return parent;
  }

  public void addChildFolder(ProjectFolder folder) {
    if (folder.parent != null) {
      folder.parent.removeChildFolder(folder);
    }
    children.add(folder);
    folder.parent = this;
  }

  public void removeChildFolder(ProjectFolder folder) {
    children.remove(folder);
    if (folder.parent == this) {
      folder.parent = null;
    }
  }

  public void addProject(Project project) {
    if (!projects.contains(project)) {
      if (project.getHomeFolder() != null) {
        project.getHomeFolder().removeProject(project);
      }
      projects.add(project);
      project.setHomeFolder(this);
    }
  }

  public void removeProject(Project project) {
    projects.remove(project);
    if (project.getHomeFolder() == this) {
      project.setHomeFolder(null);
    }
  }

  public void clearProjectList() {
    projectListItems.clear();
  }

  public void addProjectListItem(ProjectListItem item) {
    projectListItems.add(item);
  }

  public ProjectFolder getChildFolder(String name) {
    for (ProjectFolder child : children) {
      if (child.getName().equals(name)) {
        return child;
      }
    }
    return null;
  }

  public void setSelectionChangeHandler(ProjectSelectionChangeHandler handler) {
    this.selectionChangeHandler = handler;
  }

  @UiHandler("checkBox")
  void handleCheckBoxClick(ClickEvent event) {
    setSelected(checkBox.getValue());
    if (selectionChangeHandler != null) {
      selectionChangeHandler.onSelectionChange(checkBox.getValue());
    }
  }

  @UiHandler("deleteButton")
  void handleDeleteButtonClick(ClickEvent event) {
    event.stopPropagation();
    new com.google.appinventor.client.wizards.FolderDeleteDialogBox(this).showDialog();
  }

  @UiHandler("renameButton")
  void handleRenameButtonClick(ClickEvent event) {
    event.stopPropagation();
    new com.google.appinventor.client.wizards.RenameFolderDialogBox(this);
  }

  @UiHandler("moveButton")
  void handleMoveButtonClick(ClickEvent event) {
    event.stopPropagation();
    new com.google.appinventor.client.wizards.MoveProjectsWizard(this);
  }

  @UiHandler("expandbuttonFocusPanel")
  void handleExpandClick(ClickEvent event) {
    event.stopPropagation();
    toggleState();
  }

  private void toggleState() {
    isExpanded = !isExpanded;
    if (isExpanded) {
      expandButton.setIcon("expand_more");
      childrenContainer.removeStyleName("ode-ProjectRowHidden");
    } else {
      expandButton.setIcon("expand_less");
      childrenContainer.addStyleName("ode-ProjectRowHidden");
    }
  }

  public void setSelected(boolean selected) {
    checkBox.setValue(selected);
    if (selected) {
      container.addStyleName("ode-ProjectRowHighlighted");
    } else {
      container.removeStyleName("ode-ProjectRowHighlighted");
    }
    for (ProjectListItem item : projectListItems) {
      item.setSelected(selected);
    }
    for (ProjectFolder folder : children) {
      folder.setSelected(selected);
    }
  }

  public boolean isSelected() {
    return checkBox.getValue();
  }

  public List<ProjectFolder> getSelectableFolders(boolean recurse) {
    List<ProjectFolder> selectable = new ArrayList<>();
    for (ProjectFolder folder : children) {
      if (!"*trash*".equals(folder.getName())) {
        selectable.add(folder);
        if (recurse) {
          selectable.addAll(folder.getSelectableFolders(true));
        }
      }
    }
    return selectable;
  }

  public List<Project> getVisibleProjects(boolean recurse) {
    List<Project> visible = new ArrayList<>(projects);
    if (recurse) {
      for (ProjectFolder folder : children) {
        visible.addAll(folder.getVisibleProjects(true));
      }
    }
    return visible;
  }

  public List<Project> getVisibleProjects() {
    return getVisibleProjects(true);
  }

  public List<ProjectFolder> getSelectedFolders() {
    List<ProjectFolder> selected = new ArrayList<>();
    for (ProjectFolder folder : children) {
      if (folder.isSelected()) {
        selected.add(folder);
      }
      selected.addAll(folder.getSelectedFolders());
    }
    return selected;
  }

  public List<Project> getSelectedProjects() {
    List<Project> selected = new ArrayList<>();
    for (ProjectListItem item : projectListItems) {
      if (item.isSelected()) {
        selected.add(item.getProject());
      }
    }
    for (ProjectFolder folder : children) {
      selected.addAll(folder.getSelectedProjects());
    }
    return selected;
  }

  public boolean containsAnyProjects() {
    if (!projects.isEmpty()) return true;
    for (ProjectFolder folder : children) {
      if (folder.containsAnyProjects()) return true;
    }
    return false;
  }

  public void selectAll(boolean selected) {
    setSelected(selected);
  }

  public void clearCache() {
    // Implement cache clearing if necessary
  }

  public boolean isInTrash() {
    if ("*trash*".equals(name)) return true;
    if (parent != null) return parent.isInTrash();
    return false;
  }

  public List<ProjectFolder> getNestedFolders() {
    List<ProjectFolder> nested = new ArrayList<>();
    for (ProjectFolder child : children) {
      nested.add(child);
      nested.addAll(child.getNestedFolders());
    }
    return nested;
  }

  public List<Project> getNestedProjects() {
    List<Project> nested = new ArrayList<>(projects);
    for (ProjectFolder child : children) {
      nested.addAll(child.getNestedProjects());
    }
    return nested;
  }

  public void deleteFromTrash() {
    for (Project project : new ArrayList<>(projects)) {
      project.deleteFromTrash();
    }
    for (ProjectFolder child : new ArrayList<>(children)) {
      child.deleteFromTrash();
    }
    if (parent != null) {
      parent.removeChildFolder(this);
    }
  }

  public JSONObject toJSON() {
    JSONObject json = new JSONObject();
    json.put(FolderJSONKeys.NAME, new JSONString(name));
    json.put(FolderJSONKeys.DATE_CREATED, new JSONNumber(dateCreated));
    json.put(FolderJSONKeys.DATE_MODIFIED, new JSONNumber(dateModified));

    JSONArray projectArray = new JSONArray();
    for (int i = 0; i < projects.size(); i++) {
      projectArray.set(i, new JSONNumber(projects.get(i).getProjectId()));
    }
    json.put(FolderJSONKeys.PROJECTS, projectArray);

    JSONArray folderArray = new JSONArray();
    for (int i = 0; i < children.size(); i++) {
      folderArray.set(i, children.get(i).toJSON());
    }
    json.put(FolderJSONKeys.CHILD_FOLDERS, folderArray);

    return json;
  }

  public void refresh(Comparator<Project> projectComparator, Comparator<ProjectFolder> folderComparator, boolean needToSort) {
    // No longer populating childrenContainer for flat navigation view
    // Labels are updated in setName() and constructor
  }
}
