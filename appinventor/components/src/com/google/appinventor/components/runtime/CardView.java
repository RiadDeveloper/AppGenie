// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.content.Context;
import android.view.ViewGroup;
import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.DesignerProperty;
import com.google.appinventor.components.annotations.PropertyCategory;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.annotations.SimpleProperty;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.ComponentConstants;
import com.google.appinventor.components.common.PropertyTypeConstants;
import com.google.appinventor.components.common.YaVersion;
import com.google.appinventor.components.annotations.SimpleEvent;
import com.google.appinventor.components.annotations.UsesLibraries;
import com.google.appinventor.components.runtime.util.ViewUtil;
import com.google.appinventor.components.runtime.EventDispatcher;
import android.view.View;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;

/**
 * A container that displays its children in a card-like view with elevation and rounded corners.
 */
@DesignerComponent(version = YaVersion.CARDVIEW_COMPONENT_VERSION,
    description = "A visible component that lets the user group other components as a Card. Cards are panels with a set elevation and border radius, meant to draw the user's attention to their content.",
    category = ComponentCategory.LAYOUT,
    iconName = "images/cardview.png")
@UsesLibraries(libraries = "cardview.jar, cardview.aar")
@SimpleObject
public class CardView extends HVArrangement {

  // No separate field needed, we use frameContainer from super class
  private int cornerRadius = 2;
  private int elevation = 2;
  private int contentPaddingLeft = 8;
  private int contentPaddingTop = 8;
  private int contentPaddingRight = 8;
  private int contentPaddingBottom = 8;
  private boolean fullClickable = false;
  private int strokeColor = Component.COLOR_LTGRAY;
  private int strokeWidth = 0;
  private int touchColor = Component.COLOR_LTGRAY;
  private int backgroundColor;

  public CardView(ComponentContainer container) {
    super(container, ComponentConstants.LAYOUT_ORIENTATION_VERTICAL, false);
    
    // Set defaults from screenshot
    CornerRadius(2);
    Elevation(2);
    ContentPaddingLeft(8);
    ContentPaddingTop(8);
    ContentPaddingRight(8);
    ContentPaddingBottom(8);
    StrokeColor(Component.COLOR_LTGRAY);
    StrokeWidth(0);
    TouchColor(Component.COLOR_LTGRAY);
    
    getCardView().setUseCompatPadding(true);
    getCardView().setPreventCornerOverlap(false);
    
    // Re-apply background color now that cardView is not null
    BackgroundColor(Component.COLOR_WHITE);

    getCardView().setOnClickListener(new View.OnClickListener() {
      @Override
      public void onClick(View v) {
        if (fullClickable) {
          Click();
        }
      }
    });

    getCardView().setOnLongClickListener(new View.OnLongClickListener() {
      @Override
      public boolean onLongClick(View v) {
        if (fullClickable) {
          LongClick();
          return true;
        }
        return false;
      }
    });

    getCardView().setOnTouchListener(new View.OnTouchListener() {
      @Override
      public boolean onTouch(View v, android.view.MotionEvent event) {
        if (fullClickable) {
          switch (event.getAction()) {
            case android.view.MotionEvent.ACTION_DOWN:
              TouchDown();
              break;
            case android.view.MotionEvent.ACTION_UP:
            case android.view.MotionEvent.ACTION_CANCEL:
              TouchUp();
              break;
          }
        }
        return false; // Return false to allow click/long click to work
      }
    });
  }

  @SimpleEvent(description = "Event raised when the card is clicked.")
  public void Click() {
    EventDispatcher.dispatchEvent(this, "Click");
  }

  @SimpleEvent(description = "Event raised when the card is long clicked.")
  public void LongClick() {
    EventDispatcher.dispatchEvent(this, "LongClick");
  }

  @SimpleEvent(description = "Event raised when the user touches down on the card.")
  public void TouchDown() {
    EventDispatcher.dispatchEvent(this, "TouchDown");
  }

  @SimpleEvent(description = "Event raised when the user touches up or cancels a touch on the card.")
  public void TouchUp() {
    EventDispatcher.dispatchEvent(this, "TouchUp");
  }

  private androidx.cardview.widget.CardView getCardView() {
    return (androidx.cardview.widget.CardView) frameContainer;
  }

  @Override
  protected ViewGroup createFrameContainer(Context context) {
    return new WrappedCardView(context);
  }

  private class WrappedCardView extends androidx.cardview.widget.CardView {
    private final Paint strokePaint;
    private final RectF strokeRect = new RectF();

    public WrappedCardView(Context context) {
      super(context);
      strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
      strokePaint.setStyle(Paint.Style.STROKE);
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
      super.dispatchDraw(canvas);
      if (strokeWidth > 0) {
        strokePaint.setColor(strokeColor);
        float sw = ViewUtil.calculatePixels(this, strokeWidth);
        strokePaint.setStrokeWidth(sw);
        
        // The stroke is drawn centered on the border line. 
        // We offset it by half the width to stay inside the view bounds.
        float halfWidth = sw / 2f;
        strokeRect.set(halfWidth, halfWidth, getWidth() - halfWidth, getHeight() - halfWidth);
        
        float radius = ViewUtil.calculatePixels(this, cornerRadius);
        canvas.drawRoundRect(strokeRect, radius, radius, strokePaint);
      }
    }
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "2")
  @SimpleProperty(description = "The corner radius of the card.", category = PropertyCategory.APPEARANCE)
  public void CornerRadius(int radius) {
    cornerRadius = radius;
    if (getCardView() != null) {
      getCardView().setRadius(ViewUtil.calculatePixels(getCardView(), radius));
    }
  }

  @SimpleProperty
  public int CornerRadius() {
    return cornerRadius;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "2")
  @SimpleProperty(description = "The elevation of the card.", category = PropertyCategory.APPEARANCE)
  public void Elevation(int elevation) {
    this.elevation = elevation;
    if (getCardView() != null) {
      getCardView().setCardElevation(ViewUtil.calculatePixels(getCardView(), elevation));
    }
  }

  @SimpleProperty
  public int Elevation() {
    return elevation;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "8")
  @SimpleProperty(description = "Padding on the left of the card content.", category = PropertyCategory.APPEARANCE)
  public void ContentPaddingLeft(int padding) {
    contentPaddingLeft = padding;
    updatePadding();
  }

  @SimpleProperty
  public int ContentPaddingLeft() {
    return contentPaddingLeft;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "8")
  @SimpleProperty(description = "Padding on the top of the card content.", category = PropertyCategory.APPEARANCE)
  public void ContentPaddingTop(int padding) {
    contentPaddingTop = padding;
    updatePadding();
  }

  @SimpleProperty
  public int ContentPaddingTop() {
    return contentPaddingTop;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "8")
  @SimpleProperty(description = "Padding on the right of the card content.", category = PropertyCategory.APPEARANCE)
  public void ContentPaddingRight(int padding) {
    contentPaddingRight = padding;
    updatePadding();
  }

  @SimpleProperty
  public int ContentPaddingRight() {
    return contentPaddingRight;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "8")
  @SimpleProperty(description = "Padding on the bottom of the card content.", category = PropertyCategory.APPEARANCE)
  public void ContentPaddingBottom(int padding) {
    contentPaddingBottom = padding;
    updatePadding();
  }

  @SimpleProperty
  public int ContentPaddingBottom() {
    return contentPaddingBottom;
  }

  private void updatePadding() {
    if (getCardView() != null) {
      getCardView().setContentPadding(
          ViewUtil.calculatePixels(getCardView(), contentPaddingLeft),
          ViewUtil.calculatePixels(getCardView(), contentPaddingTop),
          ViewUtil.calculatePixels(getCardView(), contentPaddingRight),
          ViewUtil.calculatePixels(getCardView(), contentPaddingBottom)
      );
    }
  }


  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_BOOLEAN,
      defaultValue = "False")
  @SimpleProperty(description = "If true, the whole card is clickable.", category = PropertyCategory.APPEARANCE)
  public void FullClickable(boolean clickable) {
    fullClickable = clickable;
    if (getCardView() != null) {
      getCardView().setClickable(clickable);
      getCardView().setFocusable(clickable);
    }
  }

  @SimpleProperty
  public boolean FullClickable() {
    return fullClickable;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_LTGRAY)
  @SimpleProperty(description = "The color of the card border.", category = PropertyCategory.APPEARANCE)
  public void StrokeColor(int argb) {
    strokeColor = argb;
    if (getCardView() != null) {
      getCardView().invalidate();
    }
  }

  @SimpleProperty
  public int StrokeColor() {
    return strokeColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_NON_NEGATIVE_INTEGER,
      defaultValue = "0")
  @SimpleProperty(description = "The width of the card border.", category = PropertyCategory.APPEARANCE)
  public void StrokeWidth(int width) {
    strokeWidth = width;
    if (getCardView() != null) {
      getCardView().invalidate();
    }
  }

  @SimpleProperty
  public int StrokeWidth() {
    return strokeWidth;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_LTGRAY)
  @SimpleProperty(description = "The color of the highlight when the card is touched.",
      category = PropertyCategory.ADVANCED)
  public void TouchColor(int argb) {
    touchColor = argb;
  }

  @SimpleProperty
  public int TouchColor() {
    return touchColor;
  }

  @Override
  public int BackgroundColor() {
    return backgroundColor;
  }

  @DesignerProperty(editorType = PropertyTypeConstants.PROPERTY_TYPE_COLOR,
      defaultValue = Component.DEFAULT_VALUE_COLOR_WHITE)
  @SimpleProperty(category = PropertyCategory.APPEARANCE, description = "Specifies the background color of the card.")
  @Override
  public void BackgroundColor(int argb) {
    backgroundColor = argb;
    if (getCardView() == null) {
      return;
    }
    if (argb == Component.COLOR_DEFAULT) {
      getCardView().setCardBackgroundColor(Component.COLOR_WHITE); // Match default White if COLOR_DEFAULT
    } else {
      getCardView().setCardBackgroundColor(argb);
    }
  }
}
