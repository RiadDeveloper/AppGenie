package com.google.appinventor.client.editor.simple.palette;

import com.google.appinventor.client.widgets.properties.PropertiesPanel;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.gwt.user.client.ui.*;
import com.google.gwt.event.dom.client.ClickEvent;

import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CollapsablePanel extends Composite {
    private static final Logger LOG = Logger.getLogger(PropertiesPanel.class.getName());

    // UI elements
    private final VerticalPanel panel;
    private final HashMap<ComponentCategory, CustomDisclosurePanel> categoryPanels;
    private final HorizontalPanel mainLayout;
    private final ScrollPanel controlScrollPanel;
    private final ScrollPanel mainScrollPanel;
    private CustomDisclosurePanel selectedPanel = null; // Track the selected panel

    private class CustomDisclosurePanel extends Composite {
        private final VerticalPanel mainPanel = new VerticalPanel();
        private final HorizontalPanel headerPanel = new HorizontalPanel();
        private final SimplePanel contentPanel = new SimplePanel();
        private final HTML categoryIcon = new HTML();
        private final Label headerLabel = new Label();
        private boolean isOpen = false;
        private Widget originalContent;

        public CustomDisclosurePanel(String title, String iconName) {
            mainPanel.setStyleName("Component_category_button");
            headerPanel.setStyleName("Category_Details");
            categoryIcon.setStyleName("Component_category_icon");

            categoryIcon.setHTML("<div class=\"icon\"><i class=\"" + iconName + "\"></i></div>");
            headerLabel.setText(title);
            headerLabel.setStyleName("Component_category_name");

            headerPanel.add(categoryIcon);
            headerPanel.add(headerLabel);
            mainPanel.add(headerPanel);

            headerPanel.addDomHandler(event -> {
                try {
                    openInControlPanel(this);
                    updateSelection(this);
                } catch (Exception e) {
                    LOG.log(Level.SEVERE, "Error opening panel: " + title, e);
                }
            }, ClickEvent.getType());

            initWidget(mainPanel);
        }

        public void setContent(Widget content) {
            if (content == null) {
                LOG.warning("Attempted to set null content.");
                return;
            }
            this.originalContent = content;
            contentPanel.setWidget(content);
        }

        public Widget getContent() {
            return originalContent;
        }

        public void setSelected(boolean selected) {
            if (selected) {
                mainPanel.addStyleName("Component_category_selection");
            } else {
                mainPanel.removeStyleName("Component_category_selection");
            }
        }
    }

    public CollapsablePanel() {
        mainLayout = new HorizontalPanel();
        panel = new VerticalPanel();
        panel.setStyleName("Components_category_panel_list");

        mainScrollPanel = new ScrollPanel(panel);
        mainScrollPanel.setStyleName("Components_category_panel_list_scroll");

        controlScrollPanel = new ScrollPanel();
        controlScrollPanel.setStyleName("Components_panel_list");

        mainLayout.add(mainScrollPanel);
        mainLayout.add(controlScrollPanel);

        categoryPanels = new HashMap<>();
        initWidget(mainLayout);
    }

    public void add(VerticalPanel componentPanel, ComponentCategory category, String title) {
        if (componentPanel == null) {
            LOG.warning("Attempted to add a null panel.");
            return;
        }
        CustomDisclosurePanel innerPanel = new CustomDisclosurePanel(title, category.getIcon());
        innerPanel.setContent(componentPanel);
        categoryPanels.put(category, innerPanel);
        panel.add(innerPanel);
    }

    public void insert(VerticalPanel componentPanel, ComponentCategory category, String title, int insertIdx) {
        if (componentPanel == null) {
            LOG.warning("Attempted to insert a null panel.");
            return;
        }
        CustomDisclosurePanel innerPanel = new CustomDisclosurePanel(title, category.getIcon());
        innerPanel.setContent(componentPanel);
        categoryPanels.put(category, innerPanel);
        panel.insert(innerPanel, insertIdx);
    }

    private void openInControlPanel(CustomDisclosurePanel panel) {
        try {
            Widget content = panel.getContent();
            controlScrollPanel.clear();
            if (content != null) {
                controlScrollPanel.add(content);
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Error displaying content in control panel", e);
        }
    }

    public VerticalPanel getCategory(ComponentCategory category) {
        if (categoryPanels.containsKey(category)) {
            return (VerticalPanel) categoryPanels.get(category).getContent();
        }
        return null;
    }

    public void remove(VerticalPanel componentPanel, ComponentCategory category) {
        CustomDisclosurePanel categoryPanel = categoryPanels.get(category);
        if (categoryPanel != null) {
            categoryPanel.setContent(null);
            panel.remove(categoryPanel);
            categoryPanels.remove(category);
        }
    }

    public void clear() {
        categoryPanels.clear();
        panel.clear();
        controlScrollPanel.clear();
    }

    public void show(int idx) {
        if (idx >= 0 && idx < panel.getWidgetCount()) {
            CustomDisclosurePanel panelAtIdx = (CustomDisclosurePanel) panel.getWidget(idx);
            openInControlPanel(panelAtIdx);
            updateSelection(panelAtIdx);
        }
    }

    public void hide(int idx) {
        if (idx >= 0 && idx < panel.getWidgetCount()) {
            CustomDisclosurePanel panelAtIdx = (CustomDisclosurePanel) panel.getWidget(idx);
        }
    }

    public java.util.Set<ComponentCategory> getCategories() {
        return categoryPanels.keySet();
    }

    public void close(int idx) {
        if (idx >= 0 && idx < panel.getWidgetCount()) {
            CustomDisclosurePanel panelAtIdx = (CustomDisclosurePanel) panel.getWidget(idx);
            if (selectedPanel == panelAtIdx) {
                controlScrollPanel.clear();
                selectedPanel.setSelected(false);
                selectedPanel = null;
            }
        }
    }

    public VerticalPanel getCategoryPanel(ComponentCategory category) {
        return getCategory(category);
    }

    private void updateSelection(CustomDisclosurePanel panel) {
        if (selectedPanel != null) {
            selectedPanel.setSelected(false);
        }
        selectedPanel = panel;
        selectedPanel.setSelected(true);
    }
}