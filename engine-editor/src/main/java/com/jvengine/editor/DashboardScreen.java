package com.jvengine.editor;

import com.jvengine.core.project.ProjectTemplate;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.*;
import javafx.scene.shape.Circle;
import javafx.scene.shape.SVGPath;

import java.util.List;

public final class DashboardScreen extends BorderPane {

    private static final String ENGINE_VERSION = "v0.1.0";

    public interface Actions {
        void onNewProject(ProjectTemplate template);
        void onOpenProject();
        void onOpenRecentProject(String path);
        void onRemoveRecentProject(String path);
        void onShowSettings();
    }

    private final RecentProjectsManager recentManager;
    private final Actions actions;
    private VBox recentListContainer;

    public DashboardScreen(RecentProjectsManager recentManager, Actions actions) {
        this.recentManager = recentManager;
        this.actions = actions;
        getStyleClass().add("dashboard-root");
        build();
    }

    private void build() {
        setTop(buildHeader());
        setCenter(buildBody());
    }

    // -- Header ---------------------------------------------------------------

    private HBox buildHeader() {
        HBox header = new HBox(12);
        header.getStyleClass().add("dash-header");
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(16, 28, 16, 28));

        VBox brandBox = new VBox(0);
        Label logo = new Label("JVEngine");
        logo.getStyleClass().add("dash-logo");
        Label tagline = new Label("Java + Vulkan Game Engine");
        tagline.getStyleClass().add("dash-tagline");
        brandBox.getChildren().addAll(logo, tagline);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label versionLabel = new Label(ENGINE_VERSION);
        versionLabel.getStyleClass().add("dash-version");

        StackPane settingsBtn = createIconButton(
                "M12 15.5A3.5 3.5 0 0 1 8.5 12 3.5 3.5 0 0 1 12 8.5a3.5 3.5 0 0 1 3.5 3.5 3.5 3.5 0 0 1-3.5 3.5m7.43-2.53c.04-.32.07-.64.07-.97s-.03-.66-.07-1l2.11-1.63c.19-.15.24-.42.12-.64l-2-3.46c-.12-.22-.39-.31-.61-.22l-2.49 1c-.52-.4-1.08-.73-1.69-.98l-.38-2.65C14.46 2.18 14.25 2 14 2h-4c-.25 0-.46.18-.5.42l-.37 2.65c-.63.25-1.17.59-1.69.98l-2.49-1c-.23-.09-.49 0-.61.22l-2 3.46c-.13.22-.07.49.12.64L4.57 11c-.04.34-.07.67-.07 1s.03.65.07.97l-2.11 1.66c-.19.15-.25.42-.12.64l2 3.46c.12.22.39.3.61.22l2.49-1.01c.52.4 1.08.73 1.69.98l.38 2.65c.03.24.25.42.5.42h4c.25 0 .46-.18.5-.42l.37-2.65c.63-.26 1.17-.59 1.69-.98l2.49 1.01c.22.08.49 0 .61-.22l2-3.46c.12-.22.07-.49-.12-.64L19.43 12.97Z",
                "Settings",
                () -> actions.onShowSettings()
        );
        settingsBtn.getStyleClass().add("dash-icon-btn");

        header.getChildren().addAll(brandBox, spacer, versionLabel, settingsBtn);
        return header;
    }

    // -- Body -----------------------------------------------------------------

    private HBox buildBody() {
        HBox body = new HBox(0);
        body.getStyleClass().add("dash-body");

        VBox leftColumn = buildLeftColumn();
        HBox.setHgrow(leftColumn, Priority.ALWAYS);

        VBox rightColumn = buildRightColumn();
        rightColumn.setMinWidth(320);
        rightColumn.setPrefWidth(380);
        rightColumn.setMaxWidth(440);

        body.getChildren().addAll(leftColumn, rightColumn);
        return body;
    }

    // -- Left Column ----------------------------------------------------------

    private VBox buildLeftColumn() {
        VBox left = new VBox(28);
        left.getStyleClass().add("dash-left");
        left.setPadding(new Insets(32, 36, 32, 36));

        left.getChildren().addAll(
                buildQuickActions(),
                buildTemplatesSection(),
                buildLearnSection()
        );

        ScrollPane scroll = new ScrollPane(left);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("dash-scroll");

        VBox wrapper = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        return wrapper;
    }

    private HBox buildQuickActions() {
        HBox actions = new HBox(14);
        actions.setAlignment(Pos.CENTER_LEFT);

        StackPane newBtn = buildActionButton(
                "M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2Z",
                "New Project",
                "Create a project from a template",
                "dash-action-primary"
        );
        newBtn.setOnMouseClicked(e -> this.actions.onNewProject(null));

        StackPane openBtn = buildActionButton(
                "M20 6h-8l-2-2H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2Z",
                "Import Project",
                "Open a .jvproj project file",
                "dash-action-secondary"
        );
        openBtn.setOnMouseClicked(e -> this.actions.onOpenProject());

        actions.getChildren().addAll(newBtn, openBtn);
        return actions;
    }

    private StackPane buildActionButton(String iconPath, String title,
                                        String subtitle, String styleClass) {
        VBox content = new VBox(4);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(20, 32, 20, 32));

        SVGPath icon = new SVGPath();
        icon.setContent(iconPath);
        icon.getStyleClass().add("dash-action-icon");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("dash-action-title");

        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("dash-action-subtitle");

        content.getChildren().addAll(icon, titleLabel, subtitleLabel);

        StackPane card = new StackPane(content);
        card.getStyleClass().addAll("dash-card", styleClass);
        return card;
    }

    private VBox buildTemplatesSection() {
        VBox section = new VBox(12);

        Label header = new Label("Templates");
        header.getStyleClass().add("dash-section-header");

        GridPane grid = new GridPane();
        grid.setHgap(12);
        grid.setVgap(12);

        List<ProjectTemplate> templates = ProjectTemplate.ALL;
        for (int i = 0; i < templates.size(); i++) {
            ProjectTemplate t = templates.get(i);
            StackPane card = buildTemplateCard(t);
            grid.add(card, i % 2, i / 2);
            GridPane.setHgrow(card, Priority.ALWAYS);
        }

        for (int col = 0; col < 2; col++) {
            ColumnConstraints cc = new ColumnConstraints();
            cc.setPercentWidth(50);
            grid.getColumnConstraints().add(cc);
        }

        section.getChildren().addAll(header, grid);
        return section;
    }

    private StackPane buildTemplateCard(ProjectTemplate template) {
        VBox content = new VBox(6);
        content.setPadding(new Insets(14, 16, 14, 16));

        HBox topRow = new HBox(8);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label name = new Label(template.name());
        name.getStyleClass().add("dash-template-name");

        Label badge = new Label(template.mode());
        badge.getStyleClass().addAll("dash-badge",
                template.is2D() ? "dash-badge-2d" : "dash-badge-3d");

        Region badgeSpacer = new Region();
        HBox.setHgrow(badgeSpacer, Priority.ALWAYS);
        topRow.getChildren().addAll(name, badgeSpacer, badge);

        Label desc = new Label(template.description());
        desc.getStyleClass().add("dash-template-desc");
        desc.setWrapText(true);

        HBox tagsRow = new HBox(6);
        tagsRow.getStyleClass().add("dash-tags-row");
        for (String tag : template.tags()) {
            Label tagLabel = new Label(tag);
            tagLabel.getStyleClass().add("dash-tag");
            tagsRow.getChildren().add(tagLabel);
        }

        content.getChildren().addAll(topRow, desc, tagsRow);

        StackPane card = new StackPane(content);
        card.getStyleClass().addAll("dash-card", "dash-template-card");
        card.setOnMouseClicked(e -> actions.onNewProject(template));
        return card;
    }

    private VBox buildLearnSection() {
        VBox section = new VBox(10);

        Label header = new Label("Learn");
        header.getStyleClass().add("dash-section-header");

        HBox row = new HBox(12);

        StackPane gettingStarted = buildLearnItem(
                "M21 5c-1.11-.35-2.33-.5-3.5-.5-1.95 0-4.05.4-5.5 1.5-1.45-1.1-3.55-1.5-5.5-1.5S2.45 4.9 1 6v14.65c0 .25.25.5.5.5.1 0 .15-.05.25-.05C3.1 20.45 5.05 20 6.5 20c1.95 0 4.05.4 5.5 1.5 1.35-.85 3.8-1.5 5.5-1.5 1.65 0 3.35.3 4.75 1.05.1.05.15.05.25.05.25 0 .5-.25.5-.5V6c-.6-.45-1.25-.75-2-1Z",
                "Getting Started",
                "Set up your first scene"
        );
        StackPane docs = buildLearnItem(
                "M14 2H6c-1.1 0-2 .9-2 2v16c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V8l-6-6ZM6 20V4h7v5h5v11H6Z",
                "Documentation",
                "Engine API reference"
        );
        StackPane examples = buildLearnItem(
                "M9.4 16.6L4.8 12l4.6-4.6L8 6l-6 6 6 6 1.4-1.4Zm5.2 0l4.6-4.6-4.6-4.6L16 6l6 6-6 6-1.4-1.4Z",
                "Examples",
                "Sample projects and code"
        );

        row.getChildren().addAll(gettingStarted, docs, examples);
        HBox.setHgrow(gettingStarted, Priority.ALWAYS);
        HBox.setHgrow(docs, Priority.ALWAYS);
        HBox.setHgrow(examples, Priority.ALWAYS);

        section.getChildren().addAll(header, row);
        return section;
    }

    private StackPane buildLearnItem(String iconPath, String title, String subtitle) {
        VBox content = new VBox(4);
        content.setAlignment(Pos.CENTER);
        content.setPadding(new Insets(16, 12, 16, 12));

        SVGPath icon = new SVGPath();
        icon.setContent(iconPath);
        icon.getStyleClass().add("dash-learn-icon");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("dash-learn-title");

        Label subtitleLabel = new Label(subtitle);
        subtitleLabel.getStyleClass().add("dash-learn-subtitle");

        content.getChildren().addAll(icon, titleLabel, subtitleLabel);

        StackPane card = new StackPane(content);
        card.getStyleClass().addAll("dash-card", "dash-learn-card");
        return card;
    }

    // -- Right Column (Recent Projects) ---------------------------------------

    private VBox buildRightColumn() {
        VBox right = new VBox(0);
        right.getStyleClass().add("dash-right");

        HBox header = new HBox(8);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(32, 24, 16, 24));

        Label title = new Label("Recent Projects");
        title.getStyleClass().add("dash-section-header");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        List<RecentProjectsManager.RecentProject> recents = recentManager.projects();

        if (!recents.isEmpty()) {
            Label clearBtn = new Label("Clear All");
            clearBtn.getStyleClass().add("dash-clear-btn");
            clearBtn.setOnMouseClicked(e -> {
                recentManager.clear();
                refreshRecentList();
            });
            header.getChildren().addAll(title, spacer, clearBtn);
        } else {
            header.getChildren().addAll(title, spacer);
        }

        recentListContainer = new VBox(0);
        populateRecentList();

        ScrollPane scroll = new ScrollPane(recentListContainer);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("dash-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        right.getChildren().addAll(header, scroll);
        return right;
    }

    public void refreshRecentList() {
        if (recentListContainer != null) {
            populateRecentList();
        }
    }

    private void populateRecentList() {
        recentListContainer.getChildren().clear();

        List<RecentProjectsManager.RecentProject> recents = recentManager.projects();

        if (recents.isEmpty()) {
            recentListContainer.getChildren().add(buildEmptyState());
            return;
        }

        for (RecentProjectsManager.RecentProject rp : recents) {
            recentListContainer.getChildren().add(buildRecentProjectRow(rp));
        }
    }

    private VBox buildEmptyState() {
        VBox empty = new VBox(12);
        empty.setAlignment(Pos.CENTER);
        empty.setPadding(new Insets(60, 24, 60, 24));

        SVGPath icon = new SVGPath();
        icon.setContent("M20 6h-8l-2-2H4c-1.1 0-2 .9-2 2v12c0 1.1.9 2 2 2h16c1.1 0 2-.9 2-2V8c0-1.1-.9-2-2-2Zm-2 10H6v-2h12v2Zm0-4H6v-2h12v2Z");
        icon.getStyleClass().add("dash-empty-icon");

        Label title = new Label("No Recent Projects");
        title.getStyleClass().add("dash-empty-title");

        Label desc = new Label("Create a new project or open an\nexisting one to get started.");
        desc.getStyleClass().add("dash-empty-desc");
        desc.setTextAlignment(javafx.scene.text.TextAlignment.CENTER);

        empty.getChildren().addAll(icon, title, desc);
        return empty;
    }

    private HBox buildRecentProjectRow(RecentProjectsManager.RecentProject rp) {
        HBox row = new HBox(10);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(10, 24, 10, 24));
        row.getStyleClass().add("dash-recent-row");

        Circle indicator = new Circle(4);
        indicator.getStyleClass().addAll("dash-recent-indicator",
                "2D".equals(rp.mode()) ? "dash-indicator-2d" : "dash-indicator-3d");

        VBox info = new VBox(2);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label name = new Label(rp.name());
        name.getStyleClass().add("dash-recent-name");

        Label path = new Label(rp.shortPath());
        path.getStyleClass().add("dash-recent-path");

        info.getChildren().addAll(name, path);

        Label time = new Label(rp.lastOpenedDisplay());
        time.getStyleClass().add("dash-recent-time");

        StackPane removeBtn = new StackPane();
        removeBtn.getStyleClass().add("dash-recent-remove");
        Label x = new Label("×");
        x.getStyleClass().add("dash-recent-remove-x");
        removeBtn.getChildren().add(x);
        removeBtn.setOnMouseClicked(e -> {
            e.consume();
            recentManager.remove(rp.path());
            refreshRecentList();
        });
        Tooltip.install(removeBtn, new Tooltip("Remove from recent"));

        row.getChildren().addAll(indicator, info, time, removeBtn);
        row.setOnMouseClicked(e -> {
            if (e.getTarget() == removeBtn || removeBtn.isHover()) return;
            actions.onOpenRecentProject(rp.path());
        });
        return row;
    }

    // -- Helpers ---------------------------------------------------------------

    private StackPane createIconButton(String svgContent, String tooltip,
                                       Runnable onClick) {
        SVGPath icon = new SVGPath();
        icon.setContent(svgContent);
        icon.getStyleClass().add("dash-header-icon");
        icon.setScaleX(0.75);
        icon.setScaleY(0.75);

        StackPane btn = new StackPane(icon);
        btn.setPrefSize(32, 32);
        btn.setMaxSize(32, 32);
        btn.setOnMouseClicked(e -> onClick.run());
        Tooltip.install(btn, new Tooltip(tooltip));
        return btn;
    }
}
