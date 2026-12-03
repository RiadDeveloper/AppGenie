// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.widgets.properties;

import static com.google.appinventor.client.Ode.MESSAGES;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.event.dom.client.KeyDownHandler;
import com.google.gwt.event.dom.client.KeyPressEvent;
import com.google.gwt.event.dom.client.KeyPressHandler;
import com.google.gwt.event.dom.client.FocusEvent;
import com.google.gwt.event.dom.client.FocusHandler;
import com.google.gwt.event.logical.shared.ValueChangeEvent;
import com.google.gwt.event.logical.shared.ValueChangeHandler;
import com.google.appinventor.client.widgets.TextButton;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.ui.HorizontalPanel;
import com.google.gwt.user.client.ui.Panel;
import com.google.gwt.user.client.ui.PopupPanel;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.VerticalPanel;

/**
 * Property editor for situations where a property involves additional choices,
 * e.g. when choosing a layout, the choice of layout requires other dependent
 * properties to be set (e.g. table layout - number of rows and columns).
 *
 */
public abstract class AdditionalChoicePropertyEditor extends PropertyEditor {
  protected final TextBox summary;
  private final com.google.gwt.user.client.ui.FlowPanel mainPanel;
  protected final com.google.gwt.user.client.ui.FlowPanel summaryContainer;
  private final com.google.gwt.user.client.ui.FlowPanel rightPanel;
  protected PopupPanel popup;
  private TextButton okButton;

  protected AdditionalChoicePropertyEditor() {
    mainPanel = new com.google.gwt.user.client.ui.FlowPanel();
    mainPanel.setStyleName("ode-PropertyEditor-Main");

    summaryContainer = new com.google.gwt.user.client.ui.FlowPanel();
    summaryContainer.setStyleName("ode-AdditionalChoicePropertyBox");

    summary = new TextBox();
    summary.setReadOnly(true);
    summary.setStyleName("ode-AdditionalChoicePropertyLabel");
    summary.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        if (summary.isReadOnly()) {
          openAdditionalChoiceDialog();
        }
      }
    });

    summary.addFocusHandler(new FocusHandler() {
      @Override
      public void onFocus(FocusEvent event) {
        // Subclasses can implement selection if needed
      }
    });

    summary.addKeyDownHandler(new KeyDownHandler() {
      @Override
      public void onKeyDown(KeyDownEvent event) {
        if (event.getNativeKeyCode() == KeyCodes.KEY_ENTER) {
          if (summary.isReadOnly()) {
            openAdditionalChoiceDialog();
          } else {
            onSummaryValueEntered(summary.getText());
          }
        }
      }
    });

    summary.addValueChangeHandler(new com.google.gwt.event.logical.shared.ValueChangeHandler<String>() {
      @Override
      public void onValueChange(com.google.gwt.event.logical.shared.ValueChangeEvent<String> event) {
        if (!summary.isReadOnly()) {
          onSummaryValueEntered(event.getValue());
        }
      }
    });

    rightPanel = new com.google.gwt.user.client.ui.FlowPanel();
    rightPanel.setStyleName("ode-PropertyEditor-RightActionPanel");

    summaryContainer.addDomHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        summary.setFocus(true);
        if (summary.isReadOnly()) {
          openAdditionalChoiceDialog();
        }
      }
    }, ClickEvent.getType());

    summaryContainer.add(summary);
    summaryContainer.add(rightPanel);
    mainPanel.add(summaryContainer);
    initWidget(mainPanel);
  }

  @Override
  public void setPlaceholder(String placeholder) {
    summary.getElement().setAttribute("placeholder", placeholder);
  }

  protected void setSummaryReadOnly(boolean readOnly) {
    summary.setReadOnly(readOnly);
  }

  protected void onSummaryValueEntered(String text) {
  }

  protected void addRightWidget(com.google.gwt.user.client.ui.Widget widget) {
    rightPanel.add(widget);
  }

  public void setError(boolean error) {
    if (error) {
      summaryContainer.addStyleName("error");
    } else {
      summaryContainer.removeStyleName("error");
    }
  }

  protected void initAdditionalChoicePanel(Panel panel) {
    initAdditionalChoicePanel(panel, true);
  }

  protected void initAdditionalChoicePanel(Panel panel, boolean showButtons) {
    com.google.gwt.user.client.ui.FlowPanel contentPanel = new com.google.gwt.user.client.ui.FlowPanel();
    contentPanel.add(panel);

    if (showButtons) {
      HorizontalPanel buttonPanel = new HorizontalPanel();
      buttonPanel.setStyleName("ode-Popup-ButtonPanel");
      buttonPanel.setWidth("100%");
      buttonPanel.setHorizontalAlignment(HorizontalPanel.ALIGN_CENTER);

      TextButton cancelButton = new TextButton(MESSAGES.cancelButton());
      cancelButton.addClickHandler(new ClickHandler() {
        @Override
        public void onClick(ClickEvent event) {
          closeAdditionalChoiceDialog(false);
        }
      });
      okButton = new TextButton(MESSAGES.okButton());
      okButton.addClickHandler(new ClickHandler() {
        @Override
        public void onClick(ClickEvent event) {
          closeAdditionalChoiceDialog(true);
        }
      });

      buttonPanel.add(cancelButton);
      buttonPanel.add(okButton);
      contentPanel.add(buttonPanel);
    }

    popup = new PopupPanel(true, false);
    popup.setAutoHideEnabled(true);
    popup.setWidget(contentPanel);
    popup.setStylePrimaryName("ode-MultipleChoicePropertyEditor");
  }

  @Override
  protected void updateValue() {
    summary.setText(getPropertyValueSummary());
  }

  protected String getPropertyValueSummary() {
    return property.getValue();
  }

  protected void openAdditionalChoiceDialog() {
    summaryContainer.addStyleName("active");
    popup.setPopupPositionAndShow(new PopupPanel.PositionCallback() {
      public void setPosition(int offsetWidth, int offsetHeight) {
        int xPosition = summaryContainer.getAbsoluteLeft();
        int yPosition = summaryContainer.getAbsoluteTop() + summaryContainer.getOffsetHeight() + 8;

        if (xPosition + offsetWidth > Window.getClientWidth()) {
          xPosition = Window.getClientWidth() - offsetWidth - 10;
        }
        if (yPosition + offsetHeight > Window.getClientHeight()) {
          yPosition = summaryContainer.getAbsoluteTop() - offsetHeight - 4;
        }
        popup.setPopupPosition(xPosition, yPosition);
      }
    });

    popup.addCloseHandler(new com.google.gwt.event.logical.shared.CloseHandler<PopupPanel>() {
      @Override
      public void onClose(com.google.gwt.event.logical.shared.CloseEvent<PopupPanel> event) {
        summaryContainer.removeStyleName("active");
      }
    });
  }

  protected final boolean isOpen() {
    return popup != null && popup.isShowing();
  }

  protected final void closeAdditionalChoiceDialog(boolean ok) {
    if (ok) {
      if (!okAction()) {
        return;
      }
    } else {
      updateValue();
    }
    popup.hide();
  }

  protected abstract boolean okAction();

  protected void setOkButtonEnabled(boolean enabled) {
    if (okButton != null) {
      okButton.setEnabled(enabled);
    }
  }

  @Override
  public void setMultipleValues(boolean multiple) {
    super.setMultipleValues(multiple);
    if (multiple) {
      updateValue();
    }
  }

  protected void setSummaryVisibleLength(int length) {
    summary.setVisibleLength(length);
  }
}


