// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.gwt.user.client.ui.SimplePanel;

/**
 * Mock SpaceView component.
 */
public final class MockSpaceView extends MockVisibleComponent {

  /**
   * Component type name.
   */
  public static final String TYPE = "SpaceView";

  // Widget for the designer
  private final SimplePanel widget;

  /**
   * Creates a new MockSpaceView component.
   *
   * @param editor  editor of source file the component belongs to
   */
  public MockSpaceView(SimpleEditor editor) {
    super(editor, TYPE, images.space());

    widget = new SimplePanel();
    widget.setStylePrimaryName("ode-SimpleMockSpaceView");
    
    initComponent(widget);
  }

  @Override
  public int getPreferredWidth() {
    return 24;
  }

  @Override
  public int getPreferredHeight() {
    return 24;
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
  }
}
