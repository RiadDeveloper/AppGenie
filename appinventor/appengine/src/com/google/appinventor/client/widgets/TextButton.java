// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2009-2011 Google, All Rights reserved
// Copyright 2011-2012 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.client.widgets;

import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.uibinder.client.ElementParserToUse;
import com.google.gwt.user.client.Command;
import com.google.gwt.user.client.ui.Button;
import com.google.gwt.user.client.ui.Image;
import com.google.appinventor.client.components.Icon;

/**
 * A PushButton that has a specific style.
 *
 * @author lizlooney@google.com (Liz Looney)
 */

@ElementParserToUse(className = "com.google.appinventor.client.widgets.TextButtonParser")
public class TextButton extends Button {

  protected String faIcon = null;

  public TextButton() {
    super();
    setStylePrimaryName("ode-TextButton");
  }

  public TextButton(String caption) {
    super();
    setHTML(caption);
    setStylePrimaryName("ode-TextButton");
  }

  public TextButton(Image image) {
    super();
    getElement().appendChild(image.getElement());
    setStylePrimaryName("ode-TextButton");
  }

  public TextButton(String caption, Icon icon) {
    super();
    super.setHTML(makeText(caption, icon));
    setStylePrimaryName("ode-TextButton");
  }

  public TextButton(String caption, Icon icon, String styleName) {
    super();
    super.setHTML(makeText(caption, icon));
    if (styleName == null || styleName.isEmpty()) {
      setStylePrimaryName("ode-TextButton");
    } else {
      setStylePrimaryName(styleName);
    }
  }

  public TextButton(String caption, Icon icon, String faIcon, String styleName) {
    super();
    this.faIcon = faIcon;
    super.setHTML(makeText(caption, icon));
    if (styleName == null || styleName.isEmpty()) {
      setStylePrimaryName("ode-TextButton");
    } else {
      setStylePrimaryName(styleName);
    }
  }

  public void setCommand(Command command) {
    this.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        command.execute();
      }
    });
  }

  @Override
  public String getText() {
    return super.getText();
  }

  @Override
  public void setText(String text) {
    super.setText(text);
  }

  @Override
  public String getHTML() {
    return super.getHTML();
  }

  @Override
  public void setHTML(String html) {
    super.setHTML(html);
  }

  public void setCaption(String caption) {
    this.setText(caption);
    this.setHTML(makeText(caption, null));
  }

  public String getFaIcon() {
    return faIcon;
  }

  public void setFaIcon(String faIcon) {
    this.faIcon = faIcon;
    this.setHTML(makeText(this.getText(), null));
  }

  public void setName(String name) {
    this.getElement().setAttribute("name", name);
  }

  public String getName() {
    return this.getElement().getAttribute("name");
  }

  protected String makeText(String caption, Icon icon) {
    StringBuilder html = new StringBuilder();
    if (icon != null) {
      html.append(icon.toString());
    }
    if (faIcon != null && !faIcon.isEmpty()) {
      html.append("<i class='btn-icon'>").append(faIcon).append("</i>");
    }
    if (caption != null && !caption.isEmpty()) {
      // If it looks like HTML (starts with < and ends with >), don't wrap it in span
      // to support legacy cases where developers put HTML in caption.
      if (caption.trim().startsWith("<") && caption.trim().endsWith(">")) {
        html.append(caption);
      } else {
        html.append("<span class='btn-label'>").append(caption).append("</span>");
      }
    }
    return html.toString();
  }
}
