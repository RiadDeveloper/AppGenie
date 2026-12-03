package com.google.appinventor.components.common;

import java.util.HashMap;
import java.util.Map;

public enum ComponentCategory {
  USERINTERFACE("User Interface", "fa-solid fa-laptop-code"),
  LAYOUT("Layout", "fa-solid fa-border-all"),
  MEDIA("Media", "fa-solid fa-compact-disc"),
  ANIMATION("Drawing and Animation", "fa-solid fa-paintbrush"),
  MAPS("Maps", "fa-solid fa-map-location-dot"),
  CHARTS("Charts", "fa-solid fa-chart-simple"),
  DATASCIENCE("Data Science", "fa-brands fa-nfc-symbol"),
  SENSORS("Sensors", "fa-solid fa-tower-broadcast"),
  SOCIAL("Social", "fa-solid fa-sitemap"),
  STORAGE("Storage", "fa-solid fa-hard-drive"),
  CONNECTIVITY("Connectivity", "fa-solid fa-wifi"),
  GOOGLE("Google", "fa-brands fa-google"),
  MONETIZATION("Monetization", "fa-solid fa-dollar-sign"),
  LEGOMINDSTORMS("LEGO® MINDSTORMS®", "fa-solid fa-microchip"),
  EXPERIMENTAL("Experimental", "fa-solid fa-bug"),
  EXTENSION("Extension", "fa-solid fa-puzzle-piece"),
  FUTURE("Future", "fa-solid fa-forward"),
  INTERNAL("Internal", "fa-solid fa-lock"),
  UNINITIALIZED("Uninitialized", "fa-solid fa-question");

  private static final Map<String, String> DOC_MAP = new HashMap<String, String>();
  
  static {
    DOC_MAP.put("User Interface", "userinterface");
    DOC_MAP.put("Layout", "layout");
    DOC_MAP.put("Media", "media");
    DOC_MAP.put("Drawing and Animation", "animation");
    DOC_MAP.put("Maps", "maps");
    DOC_MAP.put("Charts", "charts");
    DOC_MAP.put("Data Science", "datascience");
    DOC_MAP.put("Sensors", "sensors");
    DOC_MAP.put("Social", "social");
    DOC_MAP.put("Storage", "storage");
    DOC_MAP.put("Connectivity", "connectivity");
    DOC_MAP.put("Google", "google");
    DOC_MAP.put("Monetization", "monetization");
    DOC_MAP.put("LEGO® MINDSTORMS®", "legomindstorms");
    DOC_MAP.put("Experimental", "experimental");
    DOC_MAP.put("Extension", "extension");
    DOC_MAP.put("Future", "future");
  }

  private final String name;
  private final String icon;

  private ComponentCategory(String categoryName, String iconName) {
    name = categoryName;
    icon = iconName;
  }

  public String getName() {
    return name;
  }

  public String getDocName() {
    return DOC_MAP.get(name);
  }

  public String getIcon() {
    return icon;
  }
}