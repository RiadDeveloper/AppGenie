// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2023 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.boxes;

import static com.google.appinventor.client.Ode.MESSAGES;

import com.google.appinventor.client.editor.designer.DesignerRootComponent;
import com.google.appinventor.client.editor.simple.components.MockForm;
import com.google.appinventor.client.explorer.SourceStructureExplorer;
import com.google.appinventor.client.widgets.boxes.Box;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HorizontalPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.appinventor.client.widgets.CustomTooltip;

/**
 * Box implementation for source structure explorer.
 */
public class SourceStructureBox extends Box implements ISourceStructureBox {
  // Singleton source structure explorer box instance
  private static final SourceStructureBox INSTANCE = new SourceStructureBox();
  // Singleton source structure explorer child instance
  private static ISourceStructureBox SUBINSTANCE;

  private TextButton renameButton;
  private TextButton deleteButton;
  private HorizontalPanel buttonPanel;
  
  /**
   * Return the singleton source structure explorer box.
   *
   * @return  source structure explorer box
   */
  public static SourceStructureBox getSourceStructureBox() {
    return INSTANCE;
  }

  /**
   * Creates new source structure explorer box.
   */
  private SourceStructureBox() {
    super(MESSAGES.sourceStructureBoxCaption(),
        300,    // height
        false,  // minimizable
        false); // removable

    // Creates the child instance according to the enabled features.
    SUBINSTANCE = new SourceStructureBoxFilter(this);

    initializeButtons();
    setContent(SUBINSTANCE.getSourceStructureExplorer());
  }

  /**
   * Initialize the buttons and button panel
   */
  private void initializeButtons() {
    // Create button panel
    buttonPanel = new HorizontalPanel();
    buttonPanel.setStyleName("ode-PanelButtons");
    buttonPanel.setSpacing(4);

    // Create rename button with Font Awesome icon
    renameButton = new TextButton("", null, "\uf303", "Component_Rename_Button");
    renameButton.setEnabled(false);
    renameButton.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        // Call the handler method in SourceStructureExplorer
        SourceStructureExplorer explorer = getSourceStructureExplorer();
        if (explorer != null) {
          explorer.handleRenameAction();
        }
      }
    });
    // Add tooltip for rename button
    new CustomTooltip(renameButton, "Rename");
    buttonPanel.add(renameButton);
    buttonPanel.setCellHorizontalAlignment(renameButton, HorizontalPanel.ALIGN_RIGHT);

    // Create delete button with Font Awesome icon
    deleteButton = new TextButton("", null, "\uf2ed", "Component_Delete_Button");
    deleteButton.setEnabled(false);
    deleteButton.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        // Call the handler method in SourceStructureExplorer
        SourceStructureExplorer explorer = getSourceStructureExplorer();
        if (explorer != null) {
          explorer.handleDeleteAction();
        }
      }
    });
    // Add tooltip for delete button
    new CustomTooltip(deleteButton, "Delete");
    buttonPanel.add(deleteButton);
    buttonPanel.setCellHorizontalAlignment(deleteButton, HorizontalPanel.ALIGN_LEFT);

    // Add button panel to header
    getHeaderContainer().add(buttonPanel);
  }

  /**
   * Returns source structure explorer associated with box.
   *
   * @return source structure explorer
   */
  public SourceStructureExplorer getSourceStructureExplorer() {
    return SUBINSTANCE.getSourceStructureExplorer();
  }

  /**
   * Returns the rename button for the source structure explorer.
   *
   * @return rename button
   */
  public TextButton getRenameButton() {
    return renameButton;
  }

  /**
   * Returns the delete button for the source structure explorer.
   *
   * @return delete button
   */
  public TextButton getDeleteButton() {
    return deleteButton;
  }

  /**
   * Calls the child box and renders it according to its behaviour.
   * @param root current form
   */
  @Override
  public void show(DesignerRootComponent root) {
    if (root != null) {
      try {
        // Make sure the box is visible first
        getSourceStructureBox().setVisible(true);
        
        // Set the content
        setContent(SUBINSTANCE.getSourceStructureExplorer());
        
        // Update the tree
        SourceStructureExplorer explorer = getSourceStructureExplorer();
        if (explorer != null) {
          explorer.updateTree(root.buildComponentsTree(),
              root.getLastSelectedComponent().getSourceStructureExplorerItem());
        }
      } catch (Exception e) {
        // Log error to help with debugging
        System.err.println("Error in SourceStructureBox.show: " + e.getMessage());
      }
    }
  }

  /**
   * Returns the header container for the source structure box (used by childs).
   * @return FlowPanel header container
   */
  @Override
  public FlowPanel getHeaderContainer() {
    return super.getHeaderContainer();
  }
}
