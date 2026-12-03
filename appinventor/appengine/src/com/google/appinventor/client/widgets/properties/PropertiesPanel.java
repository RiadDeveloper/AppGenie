// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.widgets.properties;

import com.google.appinventor.client.explorer.project.ComponentDatabaseChangeListener;

import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.DisclosurePanel;
import com.google.gwt.user.client.ui.HorizontalPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.VerticalPanel;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Panel to display properties.
 *
 */
public class PropertiesPanel extends Composite 
    implements ComponentDatabaseChangeListener, PropertyChangeListener {

  // UI elements
  private final VerticalPanel panel;
  private final Map<String, VerticalPanel> propertyPanels;
  private final Map<String, DisclosurePanel> headers;
  private final Map<String, com.google.gwt.user.client.ui.FlowPanel> propertyContainers;
  private final Label titleLabel;
  private EditableProperties currentProperties;

  /**
   * Creates a new properties panel.
   */
  public PropertiesPanel() {
    // Initialize UI
    VerticalPanel outerPanel = new VerticalPanel();
    outerPanel.setWidth("100%");

    propertyPanels = new HashMap<String, VerticalPanel>();
    headers = new HashMap<String, DisclosurePanel>();
    propertyContainers = new HashMap<String, com.google.gwt.user.client.ui.FlowPanel>();

    panel = new VerticalPanel();
    panel.setWidth("100%");
    panel.setStylePrimaryName("ode-PropertiesPanel");

    titleLabel = new Label("Common properties");
    titleLabel.setStyleName("ode-PropertiesPanelTitle");
    outerPanel.add(titleLabel);
    outerPanel.add(panel);

    initWidget(outerPanel);
  }

  @Override
  public void onPropertyChange(String name, String newValue) {
    com.google.gwt.user.client.ui.FlowPanel container = propertyContainers.get(name);
    if (container != null) {
      if (newValue != null && !newValue.isEmpty() && !newValue.equals("None")) {
        container.addStyleName("has-value");
      } else {
        container.removeStyleName("has-value");
      }
    }
  }

  public void setPropertiesCaption(String caption) {
    titleLabel.setText("Common properties");
  }

  boolean hasValidDescription(EditableProperty p) {
    return p.getDescription() != null &&
        !p.getDescription().isEmpty() &&
        !p.getDescription().equals(p.getName());
  }

  private final VerticalPanel getContainer(String category) {
    if ( category == null || category.equals( "Internal" ) ) {
      return null;
    }
    if ( !propertyPanels.containsKey( category ) ) {
      VerticalPanel child = new VerticalPanel();
      child.setWidth( "100%" );
      propertyPanels.put( category, child );
      DisclosurePanel disclosure = new DisclosurePanel( category );
      disclosure.addStyleName("ode-PropertiesCategory");
      disclosure.add( child );
      disclosure.setOpen( !"Advanced".equals(category) );
      disclosure.setWidth( "100%" );
      headers.put( category, disclosure );
    }
    return propertyPanels.get( category );
  }

  private final void updateStackPanel() {
    // Sort the categories Alphabetically, except Advanced should always come last
    Set<String> categories = new TreeSet<String>(new Comparator<String>() {
      @Override
      public int compare(String o1, String o2) {
        if (o1.equals("Advanced")) {
          if (o2.equals("Advanced")) {
            return 0;
          } else {
            return 1;
          }
        } else if (o2.equals("Advanced")) {
          return -1;
        } else {
          return o1.compareTo(o2);
        }
      }
    });
    categories.addAll(headers.keySet());
    if (categories.isEmpty()) {
      HTML emptyState = new HTML(
        "<div class=\"ode-PropertiesEmptyState\">" +
        "<svg width=\"120\" height=\"120\" viewBox=\"0 0 200 200\" xmlns=\"http://www.w3.org/2000/svg\">" +
        "<g stroke-linecap=\"round\" stroke-linejoin=\"round\">" +
        "  <!-- Cartoon Ghost / Character -->" +
        "  <path d=\"M60 140 C60 60, 140 60, 140 140 C140 150, 126 155, 120 140 C110 120, 90 120, 80 140 C74 155, 60 150, 60 140 Z\" fill=\"#f9fafb\" stroke=\"#d1d5db\" stroke-width=\"6\"/>" +
        "  <!-- Eyes -->" +
        "  <circle cx=\"85\" cy=\"105\" r=\"6\" fill=\"#9ca3af\"/>" +
        "  <circle cx=\"115\" cy=\"105\" r=\"6\" fill=\"#9ca3af\"/>" +
        "  <!-- Confused/Ooh Mouth -->" +
        "  <circle cx=\"100\" cy=\"122\" r=\"4\" fill=\"none\" stroke=\"#9ca3af\" stroke-width=\"3\"/>" +
        "  <!-- Magnifying glass -->" +
        "  <circle cx=\"145\" cy=\"75\" r=\"28\" fill=\"#ffffff\" fill-opacity=\"0.6\" stroke=\"#e5e7eb\" stroke-width=\"8\"/>" +
        "  <line x1=\"165\" y1=\"95\" x2=\"192\" y2=\"122\" stroke=\"#d1d5db\" stroke-width=\"12\"/>" +
        "  <!-- Floating Question marks -->" +
        "  <text x=\"25\" y=\"70\" font-family=\"'Jost', sans-serif\" font-size=\"48\" font-weight=\"bold\" fill=\"#e5e7eb\">?</text>" +
        "</g>" +
        "</svg>" +
        "<p>No properties</p>" +
        "</div>"
      );
      panel.add(emptyState);
    } else {
      for ( String category : categories ) {
        panel.add( headers.get( category ) );
      }
    }
  }

  /**
   * Adds a new property to be displayed in the UI.
   *
   * @param property  new property to be shown
   */
  void addProperty(EditableProperty property) {
    VerticalPanel parent = getContainer(property.getCategory());
    if (parent != null) {
      PropertyEditor editor = property.getEditor();
      
      if (editor instanceof BooleanPropertyEditor) {
        // Row-style for checkboxes
        com.google.gwt.user.client.ui.FlowPanel row = new com.google.gwt.user.client.ui.FlowPanel();
        row.setStyleName("ode-PropertyRow");
        row.setWidth("100%");
        
        row.add(editor);
        Label label = new Label(property.getCaption().replaceAll("(?<=[a-z])(?=[A-Z])", " "));
        label.setStyleName("ode-PropertyLabel-InRow"); // Style this slightly differently if needed
        row.add(label);
        
        parent.add(row);
      } else {
        // Boxed-style for other inputs (Floating Label support)
        com.google.gwt.user.client.ui.FlowPanel container = new com.google.gwt.user.client.ui.FlowPanel();
        container.setStyleName("ode-PropertyContainer");
        propertyContainers.put(property.getName(), container);
        
        String value = property.getValue();
        if (value != null && !value.isEmpty() && !value.equals("None")) {
          container.addStyleName("has-value");
        }

        // Ensure editor has a placeholder space for :placeholder-shown CSS selector
        editor.setPlaceholder(" ");

        if (!editor.getStyleName().contains("PropertyEditor")) {
          editor.setStyleName("ode-PropertyEditor");
        }
        container.add(editor); // Editor FIRST for + selector in CSS

        Label label = new Label(property.getCaption());
        label.setStyleName("ode-PropertyLabel-InBox");
        container.add(label); // Label SECOND
        
        // Help icon has been removed from here by user request.
        parent.add(container);
      }
      parent.setWidth("100%");
    }
  }

  /**
   * Removes all properties from the properties panel.
   */
  public void clear() {
    if (currentProperties != null) {
      currentProperties.removePropertyChangeListener(this);
    }
    propertyPanels.clear();
    propertyContainers.clear();
    headers.clear();
    panel.clear();
  }

  /**
   * Shows a set of properties in the panel. Any previous content will be
   * removed.
   *
   * @param properties  properties to be shown
   */
  public void setProperties(EditableProperties properties) {
    clear();
    currentProperties = properties;
    currentProperties.addPropertyChangeListener(this);
    properties.addToPropertiesPanel(this);
    updateStackPanel();
  }

  @Override
  public void onComponentTypeAdded(List<String> componentTypes) {

  }

  @Override
  public boolean beforeComponentTypeRemoved(List<String> componentTypes) {
    return true;
  }

  @Override
  public void onComponentTypeRemoved(Map<String, String> componentTypes) {

  }

  @Override
  public void onResetDatabase() {

  }
}

