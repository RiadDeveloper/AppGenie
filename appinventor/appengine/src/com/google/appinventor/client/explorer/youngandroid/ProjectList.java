// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.explorer.youngandroid;

import com.google.appinventor.client.Ode;
import com.google.appinventor.client.explorer.folder.FolderManagerEventListener;
import com.google.appinventor.client.explorer.folder.ProjectFolder;
import com.google.appinventor.client.explorer.project.Project;
import com.google.appinventor.client.explorer.project.ProjectComparators;
import com.google.appinventor.client.explorer.project.ProjectManagerEventListener;
import com.google.appinventor.client.explorer.project.ProjectSelectionChangeHandler;
import com.google.appinventor.client.widgets.DropDownButton;
import com.google.gwt.core.client.GWT;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.KeyUpEvent;
import com.google.gwt.uibinder.client.UiBinder;
import com.google.gwt.uibinder.client.UiField;
import com.google.gwt.uibinder.client.UiHandler;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.CheckBox;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.InlineLabel;
import com.google.gwt.user.client.ui.TextBox;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * ProjectList displays all projects in a table format with sorting and
 * filtering capabilities.
 * 
 * The list shows project names, creation dates, and modification dates in a
 * sortable table.
 * It also provides functionality for:
 * - Selecting multiple projects
 * - Searching projects by name
 * - Sorting projects by different criteria
 * - Managing project folders
 */
public class ProjectList extends Composite implements FolderManagerEventListener, ProjectManagerEventListener {

  // UI Binder interface definition
  interface ProjectListUiBinder extends UiBinder<FlowPanel, ProjectList> {
  }

  // Constants and static fields
  private static final Logger LOG = Logger.getLogger(ProjectList.class.getName());
  private static final ProjectListUiBinder UI_BINDER = GWT.create(ProjectListUiBinder.class);

  /**
   * Enum defining available sort fields for projects
   */
  private enum SortField {
    NAME,
    DATE_CREATED,
    DATE_MODIFIED
  }

  /**
   * Enum defining sort orders
   */
  private enum SortOrder {
    ASCENDING,
    DESCENDING
  }

  // Instance fields for sorting and state management
  private SortField sortField;
  private SortOrder sortOrder;
  private ProjectFolder currentFolder;
  private boolean isTrash;
  private boolean projectsLoaded = false;

  // UI Fields bound by UiBinder
  @UiField
  CheckBox selectAllCheckBox;
  @UiField
  FlowPanel container;
  @UiField
  FlowPanel breadcrumbs;

  private DropDownButton sortDropdown;
  private TextBox searchBox;

  /**
   * Handles changes in the sort dropdown selection
   */
  private void onSortDropdownClick(String value) {
    if (sortDropdown == null) return;
    updateSortOrderFromDropdown(value);
    
    // Update selection indicators
    sortDropdown.setItemSelection("name-asc", value.equals("name-asc"));
    sortDropdown.setItemSelection("name-desc", value.equals("name-desc"));
    sortDropdown.setItemSelection("dateModified-asc", value.equals("dateModified-asc"));
    sortDropdown.setItemSelection("dateModified-desc", value.equals("dateModified-desc"));
    sortDropdown.setItemSelection("dateCreated-asc", value.equals("dateCreated-asc"));
    sortDropdown.setItemSelection("dateCreated-desc", value.equals("dateCreated-desc"));

    sortDropdown.setCaption(getSortLabel(value));
    refresh(true);
  }

  private String getSortLabel(String value) {
    switch (value) {
      case "name-asc": return "Name - Ascending";
      case "name-desc": return "Name - Descending";
      case "dateCreated-asc": return "Date Created - Oldest";
      case "dateCreated-desc": return "Date Created - Latest";
      case "dateModified-asc": return "Date Modified - Oldest";
      case "dateModified-desc": return "Date Modified - Latest";
      default: return "Sort By";
    }
  }

  /**
   * Handles search box input changes
   */
  private void onSearchBoxInput(KeyUpEvent event) {
    if (searchBox == null) return;
    String searchText = searchBox.getText().toLowerCase();

    // Filter projects by name
    List<Project> filteredProjects = currentFolder.getProjects().stream()
        .filter(project -> project.getProjectName().toLowerCase().contains(searchText))
        .collect(Collectors.toList());

    // Update UI with filtered projects
    container.clear();
    ProjectSelectionChangeHandler selectionEvent = new ProjectSelectionChangeHandler() {
      @Override
      public void onSelectionChange(boolean selected) {
        fireSelectionChangeEvent();
      }
    };

    currentFolder.clearProjectList();
    for (Project project : filteredProjects) {
      ProjectListItem item = createProjectListItem(project);
      item.setSelectionChangeHandler(selectionEvent);
      currentFolder.addProjectListItem(item);
      container.add(item);
    }
    
    Ode.getInstance().getProjectToolbar().updateButtons();
  }

  /**
   * Constructor - initializes the ProjectList with default settings
   */
  public ProjectList() {
    // Set default sort parameters
    sortField = SortField.DATE_MODIFIED;
    sortOrder = SortOrder.DESCENDING;

    // Initialize UI
    initWidget(UI_BINDER.createAndBindUi(this));

    // Register event listeners
    Ode.getInstance().getFolderManager().addFolderManagerEventListener(this);
    Ode.getInstance().getProjectManager().addProjectManagerEventListener(this);

    setIsTrash(false);
    
    // We try to link widgets here, but it might be too early if Toolbar isn't initialized
    linkExternalWidgets();
  }

  private void linkExternalWidgets() {
    ProjectToolbar pt = Ode.getInstance().getProjectToolbar();
    if (pt != null) {
      if (searchBox == null) {
        searchBox = pt.getSearchBox();
        if (searchBox != null) {
          searchBox.getElement().setAttribute("placeholder", "Search projects by name");
          searchBox.addKeyUpHandler(event -> onSearchBoxInput(event));
        }
      }
      if (sortDropdown == null) {
        sortDropdown = pt.getSortDropdown();
        if (sortDropdown != null) {
          sortDropdown.addStyleName("ode-SortDropdown");
          setupSortCommands();
          initializeDropdown();
        }
      }
    }
  }

  /**
   * Initializes the sort dropdown with default values
   */
  private void setupSortCommands() {
    sortDropdown.setCommandById("name-asc", () -> onSortDropdownClick("name-asc"));
    sortDropdown.setCommandById("name-desc", () -> onSortDropdownClick("name-desc"));
    sortDropdown.setCommandById("dateCreated-asc", () -> onSortDropdownClick("dateCreated-asc"));
    sortDropdown.setCommandById("dateCreated-desc", () -> onSortDropdownClick("dateCreated-desc"));
    sortDropdown.setCommandById("dateModified-asc", () -> onSortDropdownClick("dateModified-asc"));
    sortDropdown.setCommandById("dateModified-desc", () -> onSortDropdownClick("dateModified-desc"));
  }

  public void initializeDropdown() {
    String currentSort = getCurrentSortValue();
    sortDropdown.setCaption(getSortLabel(currentSort));
    sortDropdown.setItemSelection("name-asc", currentSort.equals("name-asc"));
    sortDropdown.setItemSelection("name-desc", currentSort.equals("name-desc"));
    sortDropdown.setItemSelection("dateModified-asc", currentSort.equals("dateModified-asc"));
    sortDropdown.setItemSelection("dateModified-desc", currentSort.equals("dateModified-desc"));
    sortDropdown.setItemSelection("dateCreated-asc", currentSort.equals("dateCreated-asc"));
    sortDropdown.setItemSelection("dateCreated-desc", currentSort.equals("dateCreated-desc"));
  }

  private String getCurrentSortValue() {
    if (sortField == SortField.NAME) {
      return (sortOrder == SortOrder.ASCENDING) ? "name-asc" : "name-desc";
    } else if (sortField == SortField.DATE_CREATED) {
      return (sortOrder == SortOrder.ASCENDING) ? "dateCreated-asc" : "dateCreated-desc";
    } else {
      return (sortOrder == SortOrder.ASCENDING) ? "dateModified-asc" : "dateModified-desc";
    }
  }

  /**
   * Checks if the dropdown value matches current sort criteria
   */
  private boolean matchesSortCriteria(String value) {
    // This method might become redundant or need to be re-evaluated based on the new currentComparator approach.
    // For now, keeping it as is, but it's not directly used by the new onSortDropdownClick logic.
    return (sortField == SortField.NAME && sortOrder == SortOrder.ASCENDING && value.equals("name-asc")) ||
        (sortField == SortField.NAME && sortOrder == SortOrder.DESCENDING && value.equals("name-desc")) ||
        (sortField == SortField.DATE_CREATED && sortOrder == SortOrder.ASCENDING && value.equals("dateCreated-asc")) ||
        (sortField == SortField.DATE_CREATED && sortOrder == SortOrder.DESCENDING && value.equals("dateCreated-desc"))
        ||
        (sortField == SortField.DATE_MODIFIED && sortOrder == SortOrder.ASCENDING && value.equals("dateModified-asc"))
        ||
        (sortField == SortField.DATE_MODIFIED && sortOrder == SortOrder.DESCENDING
            && value.equals("dateModified-desc"));
  }

  /**
   * Binds the UI elements using UiBinder
   */
  public void bindIU() {
    ProjectListUiBinder uibinder = GWT.create(ProjectListUiBinder.class);
    initWidget(uibinder.createAndBindUi(this));
    Ode.getInstance().getFolderManager().addFolderManagerEventListener(this);
    Ode.getInstance().getProjectManager().addProjectManagerEventListener(this);
  }

  /**
   * Updates sort order based on field selection
   */
  private void changeSortOrder(SortField clickedSortField) {
    if (sortField != clickedSortField) {
      sortField = clickedSortField;
      sortOrder = SortOrder.ASCENDING;
    } else {
      sortOrder = (sortOrder == SortOrder.ASCENDING) ? SortOrder.DESCENDING : SortOrder.ASCENDING;
    }
    // This method is likely to become redundant or need to be updated to use currentComparator
    // if the new sorting approach is fully adopted.
    refresh(true);
  }

  /**
   * Updates sort parameters based on dropdown selection
   */
  private void updateSortOrderFromDropdown(String selectedValue) {
    // This method is now redundant as its logic is integrated into onSortDropdownClick
    // and uses currentComparator directly.
    switch (selectedValue) {
      case "name-asc":
        sortField = SortField.NAME;
        sortOrder = SortOrder.ASCENDING;
        break;
      case "name-desc":
        sortField = SortField.NAME;
        sortOrder = SortOrder.DESCENDING;
        break;
      case "dateCreated-asc":
        sortField = SortField.DATE_CREATED;
        sortOrder = SortOrder.ASCENDING;
        break;
      case "dateCreated-desc":
        sortField = SortField.DATE_CREATED;
        sortOrder = SortOrder.DESCENDING;
        break;
      case "dateModified-asc":
        sortField = SortField.DATE_MODIFIED;
        sortOrder = SortOrder.ASCENDING;
        break;
      case "dateModified-desc":
        sortField = SortField.DATE_MODIFIED;
        sortOrder = SortOrder.DESCENDING;
        break;
    }
  }

  /**
   * Refreshes the project list
   */
  public void refresh() {
    refresh(false);
  }

  /**
   * Refreshes the project list with optional sorting
   */
  public void refresh(boolean needToSort) {
    List<Project> projects = currentFolder.getProjects();
    List<ProjectFolder> folders = currentFolder.getChildFolders();

    if (needToSort) {
      sortProjectsAndFolders(projects, folders);
    }

    updateUI(projects, folders, needToSort);
    updateBreadcrumbs();
  }

  public void setFolder(ProjectFolder folder) {
    this.currentFolder = folder;
    refresh(true);
  }

  public ProjectFolder getCurrentFolder() {
    return currentFolder;
  }

  private void updateBreadcrumbs() {
    breadcrumbs.clear();
    ProjectFolder temp = currentFolder;
    java.util.Stack<ProjectFolder> path = new java.util.Stack<>();
    while (temp != null) {
      path.push(temp);
      temp = temp.getParentFolder();
    }

    while (!path.isEmpty()) {
      final ProjectFolder f = path.pop();
      String label = f.getName();
      String icon = "folder";
      
      if ("*global*".equals(label)) {
        label = "My Projects";
        icon = "grid_view";
      } else if ("*trash*".equals(label)) {
        label = "Trash";
        icon = "delete_outline";
      }
      
      FlowPanel partContainer = new FlowPanel();
      partContainer.addStyleName("ode-BreadcrumbPart");
      
      InlineLabel iconLabel = new InlineLabel(icon);
      iconLabel.addStyleName("material-icons breadcrumb-icon");
      partContainer.add(iconLabel);
      
      InlineLabel textLabel = new InlineLabel(label);
      textLabel.addStyleName("breadcrumb-text");
      partContainer.add(textLabel);
      
      partContainer.addDomHandler(event -> setFolder(f), ClickEvent.getType());
      breadcrumbs.add(partContainer);

      if (!path.isEmpty()) {
        InlineLabel separator = new InlineLabel("chevron_right");
        separator.addStyleName("material-icons breadcrumb-separator");
        breadcrumbs.add(separator);
      }
    }
  }

  /**
   * Sorts projects and folders based on current criteria
   */
  private void sortProjectsAndFolders(List<Project> projects, List<ProjectFolder> folders) {
    Comparator<Project> projectComparator = getProjectComparator();
    Comparator<ProjectFolder> folderComparator = getFolderComparator();

    Collections.sort(projects, projectComparator);
    Collections.sort(folders, folderComparator);
  }

  private Comparator<Project> getProjectComparator() {
    switch (sortField) {
      case NAME:
        return (sortOrder == SortOrder.ASCENDING)
            ? ProjectComparators.COMPARE_BY_NAME_ASCENDING
            : ProjectComparators.COMPARE_BY_NAME_DESCENDING;
      case DATE_CREATED:
        return (sortOrder == SortOrder.ASCENDING)
            ? ProjectComparators.COMPARE_BY_DATE_CREATED_ASCENDING
            : ProjectComparators.COMPARE_BY_DATE_CREATED_DESCENDING;
      case DATE_MODIFIED:
      default:
        return (sortOrder == SortOrder.ASCENDING)
            ? ProjectComparators.COMPARE_BY_DATE_MODIFIED_ASCENDING
            : ProjectComparators.COMPARE_BY_DATE_MODIFIED_DESCENDING;
    }
  }

  private Comparator<ProjectFolder> getFolderComparator() {
    // This method still relies on sortField, which is now less directly controlled.
    // It might need to be updated to align with currentComparator if folder sorting
    // is also meant to be dynamic based on the dropdown.
    if (sortField == SortField.NAME) {
      return (sortOrder == SortOrder.ASCENDING)
          ? ProjectComparators.COMPARE_BY_FOLDER_NAME_ASCENDING
          : ProjectComparators.COMPARE_BY_FOLDER_NAME_DESCENDING;
    }
    return ProjectComparators.COMPARE_BY_FOLDER_NAME_ASCENDING;
  }

  /**
   * Updates the UI with current projects and folders
   */
  private void updateUI(List<Project> projects, List<ProjectFolder> folders, boolean needToSort) {
    container.clear();

    ProjectSelectionChangeHandler selectionEvent = new ProjectSelectionChangeHandler() {
      @Override
      public void onSelectionChange(boolean selected) {
        fireSelectionChangeEvent();
      }
    };

    Comparator<Project> projectComparator = getProjectComparator();
    Comparator<ProjectFolder> folderComparator = getFolderComparator();

    // Add folders to container
    for (final ProjectFolder childFolder : folders) {
      if (!"*trash*".equals(childFolder.getName())) {
        childFolder.setSelectionChangeHandler(selectionEvent);
        // We no longer call childFolder.refresh() here because we want flat navigation
        container.add(childFolder);
      }
    }

    // Add projects to container
    currentFolder.clearProjectList();
    for (final Project project : projects) {
      ProjectListItem item = createProjectListItem(project);
      item.setSelectionChangeHandler(selectionEvent);
      currentFolder.addProjectListItem(item);
      container.add(item);
    }

    selectAllCheckBox.setValue(false);

    // Update UI state
    Ode.getInstance().getProjectToolbar().updateButtons();
    if (isTrash && currentFolder.getProjects().isEmpty()) {
      Ode.getInstance().createEmptyTrashDialog(true);
    }
  }

  /**
   * Creates a new ProjectListItem for a given project
   */
  public ProjectListItem createProjectListItem(Project p) {
    return new ProjectListItem(p);
  }

  /**
   * Returns whether the "Select All" checkbox is selected
   */
  public boolean isSelected() {
    return selectAllCheckBox.getValue();
  }

  /**
   * Handles selection change events
   */
  public void fireSelectionChangeEvent() {
    int selectableFolders = currentFolder.getSelectableFolders(false).size();
    int visibleProjects = currentFolder.getVisibleProjects(false).size();
    int selectedFolders = currentFolder.getSelectedFolders().size();
    int selectedProjects = currentFolder.getSelectedProjects().size();

    selectAllCheckBox.setValue(
        selectableFolders + visibleProjects > 0 &&
            selectableFolders == selectedFolders &&
            visibleProjects == selectedProjects);

    Ode.getInstance().getProjectToolbar().updateButtons();
  }

  /**
   * Returns list of selected projects
   */
  public List<Project> getSelectedProjects() {
    return currentFolder.getSelectedProjects();
  }

  /**
   * Returns list of selected folders
   */
  public List<ProjectFolder> getSelectedFolders() {
    return currentFolder.getSelectedFolders();
  }

  /**
   * Handles "Select All" checkbox clicks
   */
  @UiHandler("selectAllCheckBox")
  protected void toggleAllItemSelection(ClickEvent e) {
    currentFolder.selectAll(selectAllCheckBox.getValue());
    fireSelectionChangeEvent();
  }

  /**
   * Returns count of selected projects
   */
  public int getSelectedProjectsCount() {
    return (currentFolder != null) ? currentFolder.getSelectedProjects().size() + currentFolder.getSelectedFolders().size() : 0;
  }

  /**
   * Checks if list contains any projects
   */
  public boolean listContainsProjects() {
    return currentFolder.containsAnyProjects();
  }

  /**
   * Returns count of non-trash projects
   */
  public int getMyProjectsCount() {
    if (currentFolder == null)
      return 0;

    return (int) currentFolder.getVisibleProjects().stream()
        .filter(project -> !project.isInTrash())
        .count();
  }

  /**
   * Sets whether this is a trash folder view
   */
  public void setIsTrash(boolean isTrash) {
    this.isTrash = isTrash;
    currentFolder = isTrash
        ? Ode.getInstance().getFolderManager().getTrashFolder()
        : Ode.getInstance().getFolderManager().getGlobalFolder();

    if (currentFolder != null) {
      refresh();
    }
  }

  // FolderManagerEventListener implementation
  @Override
  public void onFolderAdded(ProjectFolder folder) {
    refresh(true);
  }

  @Override
  public void onFolderRemoved(ProjectFolder folder) {
    refresh();
  }

  @Override
  public void onFolderRenamed(ProjectFolder folder) {
    refresh();
  }

  @Override
  public void onFoldersChanged() {
    refresh();
  }

  /**
   * Handles folder loading completion event
   */
  @Override
  public void onFoldersLoaded() {
    setIsTrash(isTrash);
  }

  /**
   * Handles project addition event
   * Only processes if projects are already loaded to prevent premature updates
   */
  @Override
  public void onProjectAdded(Project project) {
    if (projectsLoaded) {
      currentFolder.addProject(project);
      Ode.getInstance().getFolderManager().saveAllFolders();
      refresh(true);
    }
  }

  /**
   * Handles restoration of projects from trash
   * Moves project from trash to global folder and updates UI
   */
  @Override
  public void onTrashProjectRestored(Project project) {
    Ode.getInstance().getFolderManager().getGlobalFolder().addProject(project);
    Ode.getInstance().getFolderManager().getTrashFolder().removeProject(project);
    Ode.getInstance().getFolderManager().saveAllFolders();
    refresh();
  }

  /**
   * Handles moving projects to trash
   * Removes project from current folder and adds to trash
   */
  @Override
  public void onProjectTrashed(Project project) {
    currentFolder.removeProject(project);
    Ode.getInstance().getFolderManager().getTrashFolder().addProject(project);
    Ode.getInstance().getFolderManager().saveAllFolders();
    refresh();
  }

  /**
   * Handles project movement between folders
   */
  public void onProjectMoved(Project project) {
    refresh();
  }

  /**
   * Handles permanent project deletion
   * Removes project from folder and updates storage
   */
  @Override
  public void onProjectDeleted(Project project) {
    currentFolder.removeProject(project);
    Ode.getInstance().getFolderManager().saveAllFolders();
    refresh();
  }

  /**
   * Handles completion of project loading
   * Sets loaded flag and refreshes display with sorting
   */
  @Override
  public void onProjectsLoaded() {
    projectsLoaded = true;
    linkExternalWidgets();
    refresh(true);
  }
}
