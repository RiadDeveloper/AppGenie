// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.editor.simple.components;

import com.google.appinventor.client.editor.simple.SimpleEditor;
import com.google.appinventor.components.common.ComponentConstants;
import com.google.gwt.user.client.ui.Widget;

/**
 * Mock CardView component.
 */
public final class MockCardView extends MockHVArrangement {

  /**
   * Component type name.
   */
  public static final String TYPE = "CardView";

  /**
   * Creates a new MockCardView component.
   *
   * @param editor  editor of source file the component belongs to
   */
  public MockCardView(SimpleEditor editor) {
    super(editor, TYPE, images.cardview(),
      ComponentConstants.LAYOUT_ORIENTATION_VERTICAL,
      ComponentConstants.NONSCROLLABLE_ARRANGEMENT);
    
    layoutWidget.addStyleName("ode-SimpleMockCardView");
    layoutWidget.getElement().getStyle().setProperty("boxSizing", "border-box");
    
    // Initial update for defaults
    updateContentPadding();
    updateStroke();
  }

  @Override
  public void onPropertyChange(String propertyName, String newValue) {
    super.onPropertyChange(propertyName, newValue);
    if (newValue == null) {
      return;
    }

    if (propertyName.equals("CornerRadius")) {
      setCornerRadius(newValue);
    } else if (propertyName.equals("Elevation")) {
      setElevation(newValue);
    } else if (propertyName.startsWith("ContentPadding")) {
      updateContentPadding();
    } else if (propertyName.equals("StrokeColor") || propertyName.equals("StrokeWidth")) {
      updateStroke();
    }
  }

  private void setCornerRadius(String radius) {
    if (radius != null && !radius.isEmpty()) {
      layoutWidget.getElement().getStyle().setProperty("borderRadius", radius + "px");
    }
  }

  private void setElevation(String elevation) {
    if (elevation == null || elevation.isEmpty()) {
      layoutWidget.getElement().getStyle().setProperty("boxShadow", "none");
      return;
    }
    try {
      int e = Integer.parseInt(elevation);
      if (e > 0) {
        // Dual layer shadow as seen in the user's screenshot
        String shadow = "rgba(0, 0, 0, 0.2) 0px " + e + "px " + e + "px 0px, " +
                        "rgba(0, 0, 0, 0.2) 0px " + e + "px " + (e * 10) + "px 0px";
        layoutWidget.getElement().getStyle().setProperty("boxShadow", shadow);
      } else {
        layoutWidget.getElement().getStyle().setProperty("boxShadow", "none");
      }
    } catch (NumberFormatException e) {
      layoutWidget.getElement().getStyle().setProperty("boxShadow", "none");
    }
  }

  private void updateContentPadding() {
    // As per user request, padding is ignored in the designer mockup (set to 0)
    // but the properties remain available and will work at runtime.
    layoutWidget.getElement().getStyle().setProperty("padding", "0px");
    
    // Position the rootPanel to fill the card completely in the designer
    // We use setWidth/setHeight ("100%") to ensure it fills the container.
    rootPanel.setWidth("100%");
    rootPanel.setHeight("100%");
    rootPanel.getElement().getStyle().setProperty("left", "0px");
    rootPanel.getElement().getStyle().setProperty("top", "0px");
    rootPanel.getElement().getStyle().clearProperty("right");
    rootPanel.getElement().getStyle().clearProperty("bottom");
    
    refreshForm();
  }

  private void updateStroke() {
    if (!hasProperty("StrokeColor") || !hasProperty("StrokeWidth")) {
      return;
    }
    
    String colorCode = getPropertyValue("StrokeColor");
    String width = getPropertyValue("StrokeWidth");
    
    if (colorCode == null || width == null || width.equals("0") || width.isEmpty()) {
       layoutWidget.getElement().getStyle().setProperty("border", "none");
    } else {
       // Convert App Inventor color code to CSS hex color
       String hexColor;
       if (colorCode.startsWith("&H")) {
         // Format: &HAARRGGBB
         String raw = colorCode.substring(2);
         if (raw.length() == 8) {
           hexColor = raw.substring(2); // Only need RRGGBB for standard CSS border
         } else {
           hexColor = raw;
         }
       } else {
         try {
           long colorLong = Long.parseLong(colorCode);
           String fullHex = Long.toHexString(colorLong);
           // Take the last 6 characters for RRGGBB
           if (fullHex.length() >= 6) {
             hexColor = fullHex.substring(fullHex.length() - 6);
           } else {
             hexColor = fullHex;
             while (hexColor.length() < 6) hexColor = "0" + hexColor;
           }
         } catch (NumberFormatException e) {
           hexColor = "CCCCCC";
         }
       }
       layoutWidget.getElement().getStyle().setProperty("border", width + "px solid #" + hexColor);
    }
  }

  @Override
  protected void setBackgroundColorProperty(String text) {
    if (com.google.appinventor.client.editor.simple.components.MockComponentsUtil.isDefaultColor(text)) {
      text = "&HFFFFFFFF";
    }
    super.setBackgroundColorProperty(text);
  }
}
