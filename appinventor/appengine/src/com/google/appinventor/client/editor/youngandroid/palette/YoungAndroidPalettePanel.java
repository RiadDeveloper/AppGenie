package com.google.appinventor.client.editor.youngandroid.palette;

import com.google.appinventor.client.editor.simple.components.i18n.ComponentTranslationTable;
import com.google.appinventor.client.editor.simple.SimpleComponentDatabase;
import com.google.appinventor.client.editor.simple.palette.AbstractPalettePanel;
import com.google.appinventor.client.editor.simple.palette.CollapsablePanel;
import com.google.appinventor.client.editor.simple.palette.SimpleComponentDescriptor;
import com.google.appinventor.client.editor.simple.palette.SimplePaletteItem;
import com.google.appinventor.client.editor.simple.palette.SimplePalettePanel;
import com.google.appinventor.client.editor.simple.palette.PaletteHelper;
import com.google.appinventor.client.editor.simple.components.MockComponent;
import com.google.appinventor.client.editor.youngandroid.YaFormEditor;
import com.google.appinventor.shared.simple.ComponentDatabaseChangeListener;
import com.google.appinventor.client.wizards.ComponentImportWizard;
import com.google.appinventor.client.boxes.PaletteBox;
import com.google.appinventor.components.common.ComponentCategory;
import com.google.appinventor.client.editor.simple.components.utils.PropertiesUtil;
import com.google.appinventor.common.version.AppInventorFeatures;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.Anchor;
import java.util.logging.Logger;
import java.util.logging.Level;
import com.google.gwt.core.client.JsArrayString;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.Style;
import com.google.gwt.event.dom.client.BlurEvent;
import com.google.gwt.event.dom.client.BlurHandler;
import com.google.gwt.event.dom.client.ChangeEvent;
import com.google.gwt.event.dom.client.ChangeHandler;
import com.google.gwt.event.dom.client.ClickEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.event.dom.client.KeyPressEvent;
import com.google.gwt.event.dom.client.KeyUpEvent;
import com.google.gwt.event.dom.client.KeyDownEvent;
import com.google.gwt.event.dom.client.KeyCodes;
import com.google.gwt.event.dom.client.KeyPressHandler;
import com.google.gwt.event.dom.client.KeyUpHandler;
import com.google.gwt.event.dom.client.KeyDownHandler;
import com.google.gwt.user.client.ui.Composite;
import com.google.gwt.user.client.ui.FlowPanel;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.HasHorizontalAlignment;
import com.google.gwt.user.client.ui.VerticalPanel;
import com.google.gwt.user.client.ui.TextBox;
import com.google.gwt.user.client.ui.Widget;

import jsinterop.annotations.JsOverlay;
import jsinterop.annotations.JsType;

import java.util.*;

import static com.google.appinventor.client.Ode.MESSAGES;

/**
 * Panel showing Simple components which can be dropped onto the Young Android
 * visual designer panel.
 *
 * @author lizlooney@google.com (Liz Looney)
 */
public class YoungAndroidPalettePanel extends Composite implements SimplePalettePanel, ComponentDatabaseChangeListener {

  // Component database: information about components (including their properties
  // and events)
  private final SimpleComponentDatabase COMPONENT_DATABASE;

  // Associated editor
  private final YaFormEditor editor;

  private final Map<ComponentCategory, PaletteHelper> paletteHelpers;

  private final CollapsablePanel stackPalette;

  private final YoungAndroidComponentFactory factory;

  // store Component Type along with SimplePaleteItem to enable removal of
  // components
  private final Map<String, SimplePaletteItem> simplePaletteItems;


  // panel that holds all palette items
  final VerticalPanel panel;
  // Map translated component names to English names
  private final Map<String, String> translationMap;

  // Search header components
  private final HTML searchButton;
  private final FlowPanel searchHeaderBox;
  private final TextBox searchText;
  private final HTML closeIcon;
  private final VerticalPanel searchResults;
  private boolean searchActive = false;

  private JsArrayString arrayString = (JsArrayString) JsArrayString.createArray();
  private String lastSearch = "";
  private Map<String, SimplePaletteItem> searchSimplePaletteItems = new HashMap<String, SimplePaletteItem>();

  @SuppressWarnings("checkstyle:LineLength")
  private native NativeArray filter(String match)/*-{
    return this.@com.google.appinventor.client.editor.youngandroid.palette.YoungAndroidPalettePanel::arrayString.filter(function(x) { return x.indexOf(match) >= 0 });
  }-*/;

  @SuppressWarnings("checkstyle:LineLength")
  private native void sort()/*-{
    this.@com.google.appinventor.client.editor.youngandroid.palette.YoungAndroidPalettePanel::arrayString.sort();
  }-*/;

  private Scheduler.ScheduledCommand rebuild = null;

  private AbstractPalettePanel.Filter paletteFilter = null;

  public void setFilter(AbstractPalettePanel.Filter filter, boolean selectFirst) {
    this.paletteFilter = filter;
    reloadComponents();
    if (selectFirst) {
      stackPalette.show(0);
    }
  }

  public interface Filter extends AbstractPalettePanel.Filter {
  }

  private void requestRebuildList() {
    if (rebuild != null) {
      return;
    }

    rebuild = new Scheduler.ScheduledCommand() {
      @Override
      public void execute() {
        arrayString.setLength(0);
        for (String s : translationMap.keySet()) {
          arrayString.push(s);
        }
        sort();
        // Refresh the list by repeating the search
        doSearch(true);
        rebuild = null;
      }
    };
    Scheduler.get().scheduleDeferred(rebuild);
  }

  public static class NativeArray extends JsArrayString {
    protected NativeArray() {
    }
  }

  /**
   * Creates a new component palette panel.
   *
   * @param editor parent editor of this panel
   */
  public YoungAndroidPalettePanel(YaFormEditor editor) {
    this.editor = editor;
    COMPONENT_DATABASE = SimpleComponentDatabase.getInstance(editor.getProjectId());

    stackPalette = new CollapsablePanel();
    stackPalette.setStylePrimaryName("ode-CollapsablePanel");

    factory = new YoungAndroidComponentFactory(editor);
    paletteHelpers = new HashMap<ComponentCategory, PaletteHelper>();
    // If a category has a palette helper, add it to the paletteHelpers map here.
    paletteHelpers.put(ComponentCategory.LEGOMINDSTORMS, new LegoPaletteHelper());
    simplePaletteItems = new HashMap<String, SimplePaletteItem>();
    translationMap = new HashMap<String, String>();
    panel = new VerticalPanel();
    panel.setWidth("100%");

    for (String component : COMPONENT_DATABASE.getComponentNames()) {
      String translationName = ComponentTranslationTable.getComponentName(component).toLowerCase();
      arrayString.push(translationName);
      translationMap.put(translationName, component);
    }

    // Header search components
    searchButton = new HTML("<i class=\"fa-solid fa-magnifying-glass\"></i>");
    searchButton.setStylePrimaryName("palette-header-search-btn");
    searchButton.setTitle(MESSAGES.searchComponents());

    searchHeaderBox = new FlowPanel();
    searchHeaderBox.setStylePrimaryName("palette-header-search-box");

    searchText = new TextBox();
    searchText.addStyleName("palette-header-search-input");
    searchText.getElement().setPropertyString("placeholder", MESSAGES.searchComponents());

    closeIcon = new HTML("<i class=\"fa-solid fa-xmark\"></i>");
    closeIcon.setStylePrimaryName("palette-header-search-close");
    closeIcon.setTitle("Clear search");

    searchHeaderBox.add(searchText);
    searchHeaderBox.add(closeIcon);

    setupSearchHandlers();
    initHeaderControls();

    searchResults = new VerticalPanel();
    searchResults.setWidth("100%");
    searchResults.setVisible(false);
    stackPalette.setWidth("100%");

    initWidget(panel);
    panel.add(searchResults);
    panel.add(stackPalette);

    for (ComponentCategory category : ComponentCategory.values()) {
      if (showCategory(category)) {
        addComponentCategory(category);
      }
    }
    stackPalette.show(0);
    initExtensionPanel();
  }

  /**
   * Set up event handlers for search functionality
   */
  private void setupSearchHandlers() {
    searchButton.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        openSearch();
      }
    });

    closeIcon.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        closeSearch();
      }
    });

    searchText.addKeyUpHandler(new KeyUpHandler() {
      @Override
      public void onKeyUp(KeyUpEvent event) {
        if (event.getNativeKeyCode() == KeyCodes.KEY_ESCAPE) {
          closeSearch();
          return;
        }
        doSearch();
      }
    });

    searchText.addKeyDownHandler(new KeyDownHandler() {
      @Override
      public void onKeyDown(KeyDownEvent event) {
        if (event.getNativeKeyCode() == KeyCodes.KEY_ESCAPE) {
          closeSearch();
        }
      }
    });

    searchText.addChangeHandler(new ChangeHandler() {
      @Override
      public void onChange(ChangeEvent event) {
        doSearch();
      }
    });

    // Global keyboard listener for '/' shortcut to open search and Escape to close
    Event.addNativePreviewHandler(new Event.NativePreviewHandler() {
      @Override
      public void onPreviewNativeEvent(Event.NativePreviewEvent event) {
        if (event.getTypeInt() == Event.ONKEYDOWN && isAttached() && isVisible()) {
          int keyCode = event.getNativeEvent().getKeyCode();
          if (keyCode == 191 && !isTextboxFocused() && !searchActive) { // '/' key
            event.cancel();
            event.getNativeEvent().preventDefault();
            openSearch();
          } else if (keyCode == KeyCodes.KEY_ESCAPE && searchActive) {
            event.cancel();
            closeSearch();
          }
        }
      }
    });
  }

  public void openSearch() {
    searchActive = true;
    PaletteBox paletteBox = PaletteBox.getPaletteBox();
    if (paletteBox != null) {
      paletteBox.setSearchMode(true);
    }
    searchButton.setVisible(false);
    searchHeaderBox.setVisible(true);
    searchText.setText("");
    lastSearch = "";
    stackPalette.setVisible(false);
    searchResults.clear();
    searchResults.setVisible(true);
    searchResults.setStyleName("palette__searchpanel--active");
    Scheduler.get().scheduleDeferred(new Scheduler.ScheduledCommand() {
      @Override
      public void execute() {
        searchText.setFocus(true);
      }
    });
  }

  public void closeSearch() {
    searchActive = false;
    searchText.setText("");
    lastSearch = "";
    searchHeaderBox.setVisible(false);
    searchButton.setVisible(true);
    PaletteBox paletteBox = PaletteBox.getPaletteBox();
    if (paletteBox != null) {
      paletteBox.setSearchMode(false);
    }
    searchResults.clear();
    searchResults.setVisible(false);
    searchResults.removeStyleName("palette__searchpanel--active");
    stackPalette.setVisible(true);
  }

  public void initHeaderControls() {
    PaletteBox paletteBox = PaletteBox.getPaletteBox();
    if (paletteBox != null && paletteBox.getHeaderControls() != null) {
      FlowPanel controls = paletteBox.getHeaderControls();
      controls.clear();
      controls.add(searchButton);
      controls.add(searchHeaderBox);
      searchHeaderBox.setVisible(false);
      searchButton.setVisible(true);
      paletteBox.setSearchMode(false);
    }
  }

  @Override
  protected void onAttach() {
    super.onAttach();
    initHeaderControls();
  }

  private void doSearch() {
    doSearch(false);
  }

  /**
   * Perform search and populate search results
   */
  private void doSearch(boolean force) {
    String search_str = searchText.getText().trim().toLowerCase();
    if (search_str.equals(lastSearch) && !force) {
      return;
    }

    searchResults.clear();
    if (search_str.length() != 0) {
      NativeArray allComponents = filter(search_str);
      for (int i = 0; i < allComponents.length(); i++) {
        String name = allComponents.get(i);
        if (translationMap.containsKey(name)) {
          final String codeName = translationMap.get(name);
          if (searchSimplePaletteItems.containsKey(codeName)) {
            searchResults.add(searchSimplePaletteItems.get(codeName));
          }
        }
      }
    }

    lastSearch = search_str;
  }

  private static boolean showCategory(ComponentCategory category) {
    if (category == ComponentCategory.UNINITIALIZED) {
      return false;
    }
    // We should only show FUTURE components if the future feature flag is
    // enabled...
    if (category == ComponentCategory.FUTURE &&
        !AppInventorFeatures.enableFutureFeatures()) {
      return false;
    }
    if (category == ComponentCategory.INTERNAL &&
        !AppInventorFeatures.showInternalComponentsCategory()) {
      return false;
    }
    return true;
  }


  public void loadComponents() {
    for (ComponentCategory category : ComponentCategory.values()) {
      if (showCategory(category)) {
        addComponentCategory(category);
      }
    }
    initExtensionPanel();
    for (String component : COMPONENT_DATABASE.getComponentNames()) {
      this.addComponent(component);
    }
    stackPalette.show(0);
  }

  public void reloadComponentsFromSet(Set<String> set) {
    clearComponents();
    initExtensionPanel();
    for (String component : set) {
      addComponent(component);
    }
    stackPalette.show(0);
  }

  @Override
  public void configureComponent(MockComponent mockComponent) {
    String componentType = mockComponent.getType();
    PropertiesUtil.populateProperties(mockComponent,
        COMPONENT_DATABASE.getPropertyDefinitions(componentType), editor);
  }

  /**
   * Loads a single Component to Palette. Used for adding Components.
   */
  @Override
  public void addComponent(String componentTypeName) {
    if (simplePaletteItems.containsKey(componentTypeName)) { // We are upgrading
      removeComponent(componentTypeName);
    }
    int version = COMPONENT_DATABASE.getComponentVersion(componentTypeName);
    String versionName = COMPONENT_DATABASE.getComponentVersionName(componentTypeName);
    String dateBuilt = COMPONENT_DATABASE.getComponentBuildDate(componentTypeName);
    String helpString = COMPONENT_DATABASE.getHelpString(componentTypeName);
    String helpUrl = COMPONENT_DATABASE.getHelpUrl(componentTypeName);
    String categoryDocUrlString = COMPONENT_DATABASE.getCategoryDocUrlString(componentTypeName);
    String categoryString = COMPONENT_DATABASE.getCategoryString(componentTypeName);
    Boolean showOnPalette = COMPONENT_DATABASE.getShowOnPalette(componentTypeName);
    Boolean nonVisible = COMPONENT_DATABASE.getNonVisible(componentTypeName);
    Boolean external = COMPONENT_DATABASE.getComponentExternal(componentTypeName);
    ComponentCategory category = ComponentCategory.valueOf(categoryString);
    if (showOnPalette && showCategory(category)
        && (paletteFilter == null || paletteFilter.shouldShowComponent(componentTypeName))) {
      String license = factory.getLicense(componentTypeName,
          COMPONENT_DATABASE.getComponentType(componentTypeName));
      SimplePaletteItem item = new SimplePaletteItem(
          new SimpleComponentDescriptor(componentTypeName, version, versionName, dateBuilt, license,
              helpString, helpUrl, categoryDocUrlString, showOnPalette, nonVisible, external, factory));
      item.setActiveEditor(editor);
      simplePaletteItems.put(componentTypeName, item);
      addPaletteItem(item, category);

      // Make a second copy for the search mechanism with category subtitle
      String categorySubtitle = ComponentCategory.EXTENSION.equals(category)
          ? MESSAGES.extensionComponentPallette()
          : ComponentTranslationTable.getCategoryName(category.getName());
      item = new SimplePaletteItem(
          new SimpleComponentDescriptor(componentTypeName, version, versionName, dateBuilt, license,
              helpString, helpUrl, categoryDocUrlString, showOnPalette, nonVisible, external, factory),
          categorySubtitle);
      item.setActiveEditor(editor);
      // Handle extensions
      if (external) {
        translationMap.put(componentTypeName.toLowerCase(), componentTypeName);
        requestRebuildList();
      }
      searchSimplePaletteItems.put(componentTypeName, item);
    }
  }

  public void removeComponent(String componentTypeName) {
    String categoryString = COMPONENT_DATABASE.getCategoryString(componentTypeName);
    ComponentCategory category = ComponentCategory.valueOf(categoryString);
    if (simplePaletteItems.containsKey(componentTypeName)) {
      removePaletteItem(simplePaletteItems.get(componentTypeName), category);
      simplePaletteItems.remove(componentTypeName);
    }
    if (category == ComponentCategory.EXTENSION) {
      searchSimplePaletteItems.remove(componentTypeName);
      translationMap.remove(componentTypeName);
      requestRebuildList();
    }
  }

  /*
   * Adds a component entry to the palette.
   */
  private void addPaletteItem(SimplePaletteItem component, ComponentCategory category) {
    VerticalPanel panel = stackPalette.getCategory(category);
    if (panel == null) {
      panel = addComponentCategory(category);
    }
    PaletteHelper paletteHelper = paletteHelpers.get(category);
    if (paletteHelper != null) {
      paletteHelper.addPaletteItem(panel, component);
    } else {
      panel.add(component);
    }
  }

  private VerticalPanel addComponentCategory(ComponentCategory category) {
    VerticalPanel panel = new VerticalPanel();
    panel.setWidth("100%");
    String title = "";
    if (ComponentCategory.EXTENSION.equals(category)) {
      title = MESSAGES.extensionComponentPallette();
    } else {
      title = ComponentTranslationTable.getCategoryName(category.getName());
    }
    stackPalette.add(panel, category, title);
    // When the categories are loaded, we want the first one open, which will almost
    // always be User Interface
    return panel;
  }

  private void removePaletteItem(SimplePaletteItem component, ComponentCategory category) {
    VerticalPanel panel = stackPalette.getCategory(category);
    panel.remove(component);
    if (panel.getWidgetCount() < 1) {
      stackPalette.remove(panel, category);
    }
  }

  private void initExtensionPanel() {
    Anchor addComponentAnchor = new Anchor(MESSAGES.importExtensionMenuItem());
    addComponentAnchor.setStylePrimaryName("ode-ExtensionAnchor");
    addComponentAnchor.addClickHandler(new ClickHandler() {
      @Override
      public void onClick(ClickEvent event) {
        new ComponentImportWizard().center();
      }
    });

    VerticalPanel categoryPanel = stackPalette.getCategory(ComponentCategory.EXTENSION);
    if (categoryPanel == null) {
      categoryPanel = addComponentCategory(ComponentCategory.EXTENSION);
    }
    categoryPanel.add(addComponentAnchor);
    categoryPanel.setCellHorizontalAlignment(
        addComponentAnchor, HasHorizontalAlignment.ALIGN_CENTER);
  }

  @Override
  public void onComponentTypeAdded(List<String> componentTypes) {
    for (String componentType : componentTypes) {
      this.addComponent(componentType);
    }
  }

  @Override
  public boolean beforeComponentTypeRemoved(List<String> componentTypes) {
    boolean result = true;
    for (String componentType : componentTypes) {
      this.removeComponent(componentType);
    }
    return result;
  }

  @Override
  public void onComponentTypeRemoved(Map<String, String> componentTypes) {

  }

  @Override
  public void onResetDatabase() {
    reloadComponents();
  }

  @Override
  public void clearComponents() {
    stackPalette.clear();
    for (PaletteHelper pal : paletteHelpers.values()) {
      pal.clear();
    }
    paletteHelpers.clear();
    simplePaletteItems.clear();
  }

  @Override
  public void reloadComponents() {
    clearComponents();
    loadComponents();
  }

  @Override
  public void setActiveEditor(com.google.appinventor.client.editor.simple.SimpleEditor editor) {
    // The editor is already set in the constructor for YoungAndroidPalettePanel
  }

  @Override
  public Widget getWidget() {
    return this;
  }

  @Override
  public MockComponent createMockComponent(String name, String type) {
    return factory.createMockComponent(name, type);
  }

  @Override
  public native boolean isTextboxFocused()/*-{
    var element = $doc.activeElement;
    return element.tagName === 'INPUT' && element.type === 'text' || element.tagName === 'TEXTAREA';
  }-*/;

}