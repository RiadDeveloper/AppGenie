package com.google.appinventor.client.widgets;

import com.google.gwt.event.dom.client.MouseOutEvent;
import com.google.gwt.event.dom.client.MouseOutHandler;
import com.google.gwt.event.dom.client.MouseOverEvent;
import com.google.gwt.event.dom.client.MouseOverHandler;
import com.google.gwt.user.client.ui.Label;
import com.google.gwt.user.client.ui.PopupPanel;
import com.google.gwt.user.client.ui.Widget;

/**
 * Custom tooltip implementation using GWT PopupPanel.
 */
public class CustomTooltip extends PopupPanel {

  public CustomTooltip(Widget target, String tooltipText) {
    super(true); // Auto-hide when clicked outside

    // Set tooltip style
    setStyleName("custom-tooltip");

    // Add text to tooltip
    setWidget(new Label(tooltipText));

    // Add MouseOverHandler
    target.addDomHandler(new MouseOverHandler() {
      @Override
      public void onMouseOver(MouseOverEvent event) {
        // Position tooltip directly below the target element
        int top = target.getAbsoluteTop() + target.getOffsetHeight() + 8;
        setPopupPosition(target.getAbsoluteLeft(), top);
        show();
      }
    }, MouseOverEvent.getType());

    // Add MouseOutHandler
    target.addDomHandler(new MouseOutHandler() {
      @Override
      public void onMouseOut(MouseOutEvent event) {
        hide();
      }
    }, MouseOutEvent.getType());
  }
}