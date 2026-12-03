// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client;

import com.google.gwt.dom.client.Element;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.WindowResizeListener;
import com.google.gwt.user.client.WindowScrollListener;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.PopupPanel;

/**
 * This class is used to display popup error messages along the center
 * top edge of the UI.  It can also display the messages in an
 * alternate CSS style, so they can serve as information messages, as
 * opposed to error messages.
 *
 * @author halabelson@google.com (Hal Abelson)
 */
public final class ErrorReporter {
  /**
   * Popup that shows error or info messages
   */

  // Styles for error and info messages.  These are defined in Ya.css
  private static final String ERROR_SPAN_ENCLOSER_START = "<span class=\"ode-ErrorMessage\">";
  private static final String INFO_SPAN_ENCLOSER_START = "<span class=\"ode-InfoMessage\">";
  private static final String SPAN_ENCLOSER_END = "</span><a class=\"ode-ErrorReporter-Dismiss\">Dismiss</a>";


  private static class ErrorPopup extends PopupPanel {

    // Label holding error message
    private final HTML messageLabel;
    private final Timer hideTimer;

    /**
     * Initializes the ErrorPopup.
     */
    ErrorPopup() {
      super(false); // disable auto-hide on click outside
      setStyleName("ode-ErrorReporter-Popup");

      messageLabel = new HTML();
      setWidget(messageLabel);

      hideTimer = new Timer() {
        @Override
        public void run() {
          ErrorPopup.this.hide(false);
        }
      };

      // Handle the Dismiss link click manually
      messageLabel.addClickHandler(new ClickHandler() {
        @Override
        public void onClick(ClickEvent event) {
          Element target = Element.as(event.getNativeEvent().getEventTarget());
          if (target.getClassName() != null && target.getClassName().contains("ode-ErrorReporter-Dismiss")) {
            hide(false);
          }
        }
      });

      // Position the message at bottom center when the window is resized.
      Window.addWindowResizeListener(new WindowResizeListener() {
        @Override
        public void onWindowResized(int width, int height) {
          positionBottomCenter();
        }
      });

      // Reposition the message when scrolling.
      Window.addWindowScrollListener(new WindowScrollListener() {
        @Override
        public void onWindowScrolled(int scrollLeft, int scrollTop) {
          positionBottomCenter();
        }
      });
    }

    @Override
    public void hide(boolean autoClosed) {
      hideTimer.cancel();
      super.hide(autoClosed);
    }

    /**
     * Sets the message to be shown and resets the auto-hide timer.
     *
     * @param html message HTML
     */
    void showMessage(String html) {
      messageLabel.setHTML(html);
      hideTimer.cancel();
      
      // Position the popup before showing it to prevent flashing.
      setPopupPositionAndShow(new PopupPanel.PositionCallback() {
        @Override
        public void setPosition(int offsetWidth, int offsetHeight) {
          positionBottomCenter();
        }
      });

      // Automatically hide after 5 seconds
      hideTimer.schedule(5000);
    }

    /**
     * Positions the popup at the bottom-center of the UI.
     */
    private void positionBottomCenter() {
      int marginFromBottom = 15;
      int left = Window.getScrollLeft() + (Window.getClientWidth() - getOffsetWidth()) / 2;
      int top = Window.getScrollTop() + Window.getClientHeight() - getOffsetHeight() - marginFromBottom;
      setPopupPosition(left, top);
    }
  }

  // Singleton instance of the popup
  private static final ErrorPopup POPUP = new ErrorPopup();


  private static void reportMessage(String message) {
    if (!Ode.isWindowClosing()) {
      POPUP.showMessage(message);
    }
  }

   /**
   * Reports an error along the top edge center of the UI.
   *
   * @param message  error message
   */
  public static void reportError(String message) {
    reportMessage(ERROR_SPAN_ENCLOSER_START + message + SPAN_ENCLOSER_END);
  }

  /**
   * Reports information  along the top edge center of the UI.
   *
   * @param message  information message
   */

  // The reportInfo methods overloads the error message system to display messages that
  // aren't errors.    This is a bit of a hack, but it's convenient because it guarantees
  // that the information messages won't collide with error messages.

  public static void reportInfo(String message) {
    reportMessage(INFO_SPAN_ENCLOSER_START + message + SPAN_ENCLOSER_END);
  }

  /**
   * Hides the error popup.
   */
  public static void hide() {
    if (!Ode.isWindowClosing()) {
      POPUP.hide(false);
    }
  }
}
