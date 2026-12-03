// -*- mode: java; c-basic-offset: 2; -*-
// Copyright 2024 MIT, All rights reserved
// Released under the Apache License, Version 2.0
// http://www.apache.org/licenses/LICENSE-2.0

package com.google.appinventor.components.runtime;

import android.widget.Space;

import com.google.appinventor.components.annotations.DesignerComponent;
import com.google.appinventor.components.annotations.SimpleObject;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.components.common.YaVersion;

/**
 * A visible component that takes up space but doesn't show anything.
 * Useful for adding padding or spacing between other components.
 */
@SimpleObject
@DesignerComponent(
    category = ComponentCategory.LAYOUT,
    description = "A component that takes up space but doesn't show anything. " +
        "Useful for adding padding or spacing between other components.",
    iconName = "images/space.png",
    version = YaVersion.SPACEVIEW_COMPONENT_VERSION
)
public final class SpaceView extends AndroidViewComponent implements Component {

    private final Space spaceView;

    public SpaceView(ComponentContainer container) {
        super(container);

        spaceView = new Space(container.$context());

        container.$add(this);
    }

    @Override
    public Space getView() {
        return spaceView;
    }
}
