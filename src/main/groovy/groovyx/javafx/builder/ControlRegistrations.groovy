/*
 * SPDX-License-Identifier: Apache-2.0
 *
 * Copyright 2011-2021 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License")
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package groovyx.javafx.builder

import groovy.util.Factory
import groovyx.javafx.components.ColorButton
import groovyx.javafx.components.ColorField
import groovyx.javafx.components.ColorPanel
import groovyx.javafx.components.ColorSelector
import groovyx.javafx.components.DateTimePicker
import groovyx.javafx.components.RichTextEditor
import groovyx.javafx.components.SettingsPane
import groovyx.javafx.components.TimePicker
import groovyx.javafx.event.GroovyEventHandler
import groovyx.javafx.factory.*
import javafx.scene.control.*

// v1.1 component factories (in factory/ package, imported via groovyx.javafx.factory.*)

/**
 * Trait providing control, menu, ribbon, and component widget factory registrations.
 */
trait ControlRegistrations {

    abstract void registerFactory(String name, Factory factory)
    abstract void safeRegisterFactory(String name, Factory factory)

    void registerControls() {
        // labeled
        registerFactory "button", new LabeledFactory(Button)
        registerFactory "checkBox", new LabeledFactory(CheckBox)
        registerFactory "label", new LabeledFactory(Label)
        registerFactory "choiceBox", new LabeledFactory(ChoiceBox)
        registerFactory "hyperlink", new LabeledFactory(Hyperlink)
        registerFactory "tooltip", new LabeledFactory(Tooltip)
        registerFactory "radioButton", new LabeledFactory(RadioButton)
        registerFactory "toggleButton", new LabeledFactory(ToggleButton)

        registerFactory "onSelect", new CellFactory()
        registerFactory "cellFactory", new CellFactory()
        registerFactory "onAction", new ClosureHandlerFactory(GroovyEventHandler)

        // regular controls
        registerFactory "scrollBar", new ControlFactory(ScrollBar)
        registerFactory "slider", new ControlFactory(Slider)
        registerFactory "separator", new ControlFactory(Separator)
        registerFactory "listView", new ListViewFactory()
        registerFactory "textArea", new ControlFactory(TextArea)
        registerFactory "textField", new ControlFactory(TextField)
        registerFactory "passwordField", new ControlFactory(PasswordField)
        registerFactory "progressBar", new ControlFactory(ProgressBar)
        registerFactory "progressIndicator", new ControlFactory(ProgressIndicator)
        registerFactory "scrollPane", new ScrollPaneFactory()
        registerFactory "comboBox", new ControlFactory(ComboBox)

        // context menus (node + attachment handled in ControlFactory)
        registerFactory "contextMenu", new ContextMenuFactory()

        registerFactory "accordion", new AccordionFactory()
        registerFactory "splitPane", new SplitPaneFactory()
        registerFactory "tabPane", new TabPaneFactory()
        registerFactory "titledPane", new ControlFactory(TitledPane)
        registerFactory "dividerPosition", new DividerPositionFactory(DividerPosition)
        registerFactory "tab", new TabFactory(Tab)
        registerFactory "toolBar", new ToolBarFactory()
        registerFactory "buttonBar", new ButtonBarFactory()
        registerFactory "colorPicker", new ControlFactory(ColorPicker)
        registerFactory "pagination", new ControlFactory(Pagination)
        registerFactory "datePicker", new ControlFactory(DatePicker)
        registerFactory "spinner", new ControlFactory(Spinner)

        registerFactory "treeView", new ControlFactory(TreeView)
        registerFactory "treeItem", new TreeItemFactory(TreeItem)

        registerFactory "tableView", new TableFactory(TableView)
        registerFactory "tableColumn", new TableFactory(TableColumn)

        registerFactory "title", new TitledFactory(TitledNode)
        registerFactory "content", new TitledFactory(TitledContent)

        registerFactory "graphic", new GraphicFactory(Graphic)

        // tree events
        TreeItemFactory.treeItemEvents.each { String name, eventType ->
            registerFactory name, new ClosureHandlerFactory(GroovyEventHandler)
        }

        registerFactory "onEditCancel", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onEditCommit", new ClosureHandlerFactory(GroovyEventHandler)
        registerFactory "onEditStart", new ClosureHandlerFactory(GroovyEventHandler)
    }

    void registerMenus() {
        registerFactory "menuBar", new MenuFactory(MenuBar)
        registerFactory "menuButton", new MenuFactory(MenuButton)
        registerFactory "splitMenuButton", new MenuFactory(SplitMenuButton)

        registerFactory "menu", new MenuItemFactory(Menu)
        registerFactory "menuItem", new MenuItemFactory(MenuItem)
        registerFactory "checkMenuItem", new MenuItemFactory(CheckMenuItem)
        registerFactory "customMenuItem", new MenuItemFactory(CustomMenuItem)
        registerFactory "separatorMenuItem", new MenuItemFactory(SeparatorMenuItem)
        registerFactory "radioMenuItem", new MenuItemFactory(RadioMenuItem)
    }

    void registerRibbon() {
        registerFactory "ribbon", new RibbonFactory()
        registerFactory "ribbonTab", new RibbonTabFactory()
        registerFactory "ribbonGroup", new RibbonGroupFactory()

        // optional niceties / aliases
        registerFactory "quickAccess", new RibbonQuickAccessFactory()
        registerFactory "backstage", new RibbonBackstageFactory()
    }

    void registerComponentWidgets() {
        CardFactory cardFactory = new CardFactory()
        registerFactory "card", cardFactory
        cardFactory.registerFactory "cardHeader", new CardSectionFactory("cardHeader")
        cardFactory.registerFactory "cardBody", new CardSectionFactory("cardBody")
        cardFactory.registerFactory "cardFooter", new CardSectionFactory("cardFooter")

        registerFactory "badge", new BadgeFactory()
        registerFactory "icon", new IconFactory()
        registerFactory "toggleSwitch", new ToggleSwitchFactory()
        registerFactory "field", new FormFieldFactory()
        registerFactory "formLayout", new FormLayoutFactory()
        registerFactory "responsivePane", new ResponsivePaneFactory()
        registerFactory "carousel", new CarouselFactory()
        registerFactory "slide", new CarouselSlideFactory()
        registerFactory "node", new ExistingNodeFactory()
        registerFactory("paletteView", new PaletteViewFactory())
        registerFactory("iconButton", new IconButtonFactory())
        registerFactory("iconToggleButton", new IconToggleButtonFactory())

        // v1.1 components
        registerFactory("commandBar", new CommandBarFactory())
        registerFactory("splitButton", new SplitButtonFactory())
        registerFactory("numberField", new NumberFieldFactory())
        registerFactory("maskedField", new MaskedFieldFactory())
        registerFactory("dataGrid", new DataGridFactory())
        registerFactory("checkTreeView", new CheckTreeViewFactory())
        registerFactory("checkTreeItem", new CheckTreeItemFactory())
        registerFactory("breadcrumb", new BreadcrumbFactory())
        registerFactory("crumb", new BreadcrumbItemFactory())
        registerFactory("tagInput", new TagInputFactory())

        // Reactive store (non-visual)
        registerFactory("store", new StoreFactory())

        // v1.2 components
        registerFactory("stepper",                  new StepperFactory())
        registerFactory("step",                     new StepperStepFactory())
        registerFactory("currencyField",            new CurrencyFieldFactory())
        registerFactory("progressRing",             new ProgressRingFactory())
        registerFactory("keyboardShortcutRegistry", new KeyboardShortcutRegistryFactory())
        registerFactory("shortcut",                 new ShortcutFactory())

        // v1.2 notification wiring (Notification + services)
        registerFactory("notification",             new NotificationFactory())
        registerFactory("notificationService",      new NotificationServiceFactory())
        registerFactory("popupModuleService",       new PopupModuleServiceFactory())

        // v1.4 components
        registerFactory("dialog",                   new DialogFactory())
        registerFactory("popover",                  new PopoverFactory())
        registerFactory("treeTableView",            new TreeTableFactory(TreeTableView))
        registerFactory("treeTableColumn",          new TreeTableFactory(TreeTableColumn))
        registerFactory("timePicker",               new TimePickerFactory(TimePicker))
        registerFactory("dateTimePicker",           new TimePickerFactory(DateTimePicker))
        registerFactory("colorPanel",               new ColorPanelFactory(ColorPanel))
        registerFactory("colorField",               new ColorPanelFactory(ColorField))
        // v1.5 components
        registerFactory("colorSelector",            new ColorPanelFactory(ColorSelector))
        registerFactory("colorButton",              new ColorPanelFactory(ColorButton))
        registerFactory("sectionPane",              new SectionPaneFactory())
        registerFactory("editTable",                new EditTableFactory())
        ["text", "choice", "check"].each { String kind -> registerFactory(kind + "Column", new EditTableFactory.Column(kind)) }
        registerFactory("richTextEditor",           new PlainNodeFactory(RichTextEditor))
        registerFactory("settingsPane",             new PlainNodeFactory(SettingsPane))

        registerFactory("propertySheet",            new PropertySheetFactory())
        registerFactory("propertyItem",             new PropertySheetFactory.Item())
    }
}
