package com.stpms.ui;

import com.stpms.Application;
import com.stpms.controller.TaskController;
import com.stpms.controller.SubtaskController;
import com.stpms.controller.PomodoroSessionController;
import com.stpms.model.*;
import javafx.beans.property.SimpleStringProperty;
import javafx.scene.Scene;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;
import javafx.util.StringConverter;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import java.util.List;

public class TaskManagementView {

    private final TaskController taskController;
    private final SubtaskController subtaskController;
    private final PomodoroSessionController pomodoroSessionController;

    private final BorderPane root;
    private final TableView<Task> taskTable;

    private final TextField nameField;
    private final TextArea descriptionArea;
    private final ComboBox<TaskPriority> priorityBox;
    private final ComboBox<TaskCategory> categoryBox;
    private final DatePicker deadlinePicker;

    private TableView<Subtask> subtaskTable;
    private TextField subtaskNameField;

    private TableView<PomodoroSession> sessionTable;
    private ComboBox<PomodoroType> pomodoroTypeBox;
    private TextField plannedMinutesField;

    private Label selectedTaskNameLabel;
    private Label selectedTaskIdLabel;
    private Label selectedTaskStatusLabel;

    private Label subtaskParentNameLabel;
    private Label subtaskParentIdLabel;

    private Label pomodoroParentNameLabel;
    private Label pomodoroParentIdLabel;

    private boolean refreshingTasks = false;

    private static final DateTimeFormatter SESSION_TIME_FORMAT =
            DateTimeFormatter.ofPattern(
                    "dd MMM yyyy, HH:mm:ss"
            );

    public TaskManagementView(Application app) {
        this.taskController = app.getTaskController();
        this.subtaskController = app.getSubtaskController();
        this.pomodoroSessionController = app.getPomodoroSessionController();

        root = new BorderPane();
        taskTable = new TableView<>();

        nameField = new TextField();
        descriptionArea = new TextArea();
        priorityBox = new ComboBox<>();
        categoryBox = new ComboBox<>();
        deadlinePicker = new DatePicker();

        buildUI();

        taskTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldTask, newTask) -> {

                    updateSelectedTaskIndicator();
                    updateSubtaskParentIndicator();
                    updatePomodoroParentIndicator();

                    Long oldTaskId = oldTask == null
                            ? null
                            : oldTask.getTaskId();

                    Long newTaskId = newTask == null
                            ? null
                            : newTask.getTaskId();

                    if (!refreshingTasks &&
                            !java.util.Objects.equals(oldTaskId, newTaskId)) {
                        subtaskTable.getItems().clear();
                    }

                    if (!refreshingTasks &&
                            !java.util.Objects.equals(oldTaskId, newTaskId)) {
                        sessionTable.getItems().clear();
                    }
                });

        loadTasks();
    }

    public Parent getView() {
        return root;
    }

    private void buildUI() {
        Label titleLabel = new Label("STPMS");
        titleLabel.getStyleClass().add("app-title");

        Label subtitleLabel = new Label(
                "Smart Task & Productivity Management System"
        );
        subtitleLabel.getStyleClass().add("app-subtitle");

        VBox titleBox = new VBox(3, titleLabel, subtitleLabel);

        ToggleButton themeToggle = new ToggleButton("Light Mode");
        themeToggle.getStyleClass().add("theme-toggle");

        themeToggle.setOnAction(event -> {
            Scene scene = root.getScene();

            if (scene == null) {
                return;
            }

            if (themeToggle.isSelected()) {
                ThemeManager.applyTheme(
                        scene,
                        ThemeManager.Theme.LIGHT
                );
                themeToggle.setText("Dark Mode");
            } else {
                ThemeManager.applyTheme(
                        scene,
                        ThemeManager.Theme.DARK
                );
                themeToggle.setText("Light Mode");
            }
        });

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(15, titleBox, spacer, themeToggle);
        header.getStyleClass().add("app-header");

        root.setTop(header);

        buildTable();

        VBox taskFormBox = buildForm();

        ScrollPane taskFormScrollPane = new ScrollPane(taskFormBox);
        taskFormScrollPane.setFitToWidth(true);

        SplitPane taskSplitPane = new SplitPane();
        taskSplitPane.getItems().addAll(taskTable, taskFormScrollPane);
        taskSplitPane.setDividerPositions(0.6);

        TabPane tabPane = new TabPane();

        Tab taskTab = new Tab("Tasks", taskSplitPane);
        taskTab.setClosable(false);

        Tab subtaskTab = new Tab("Subtasks", buildSubtaskTab());
        subtaskTab.setClosable(false);

        Tab pomodoroTab = new Tab("Pomodoro", buildPomodoroTab());
        pomodoroTab.setClosable(false);

        tabPane.getTabs().addAll(taskTab, subtaskTab, pomodoroTab);

        root.setCenter(tabPane);
    }

    private void buildTable() {
        TableColumn<Task, Long> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(cellData.getValue().getTaskId()));

        TableColumn<Task, String> nameColumn = new TableColumn<>("Name");
        nameColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(cellData.getValue().getName()));

        TableColumn<Task, TaskStatus> statusColumn =
                new TableColumn<>("Status");
        statusColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().getStatus()
                )
        );
        statusColumn.setCellFactory(column ->
                createBadgeCell("status")
        );

        TableColumn<Task, TaskPriority> priorityColumn =
                new TableColumn<>("Priority");
        priorityColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().getPriority()
                )
        );
        priorityColumn.setCellFactory(column ->
                createBadgeCell("priority")
        );

        TableColumn<Task, String> categoryColumn = new TableColumn<>("Category");
        categoryColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getCategory() != null
                                ? cellData.getValue().getCategory().name()
                                : ""
                ));

        TableColumn<Task, String> deadlineColumn = new TableColumn<>("Deadline");
        deadlineColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getDeadline() != null
                                ? cellData.getValue().getDeadline().toString()
                                : ""
                ));

        taskTable.getColumns().addAll(idColumn, nameColumn, statusColumn, priorityColumn, categoryColumn, deadlineColumn);
        taskTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS);

        taskTable.setPlaceholder(
                new Label("No tasks found. Create a task to get started.")
        );

        taskTable.setFixedCellSize(36);

        idColumn.setMaxWidth(75);
        idColumn.setMinWidth(55);

        nameColumn.setMinWidth(160);
        statusColumn.setMinWidth(115);
        priorityColumn.setMinWidth(95);
        categoryColumn.setMinWidth(95);
        deadlineColumn.setMinWidth(110);
    }


    private Parent buildSubtaskTab() {

        subtaskTable = new TableView<>();

        TableColumn<Subtask, Long> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().getSubtaskId()
                )
        );

        TableColumn<Subtask, String> nameColumn =
                new TableColumn<>("Name");

        nameColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleStringProperty(
                        cellData.getValue().getName()
                )
        );

        TableColumn<Subtask, Boolean> completedColumn =
                new TableColumn<>("Completed");

        completedColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().isCompleted()
                )
        );

        subtaskTable.getColumns().addAll(
                idColumn,
                nameColumn,
                completedColumn
        );

        subtaskTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        subtaskTable.setPlaceholder(
                new Label("Select a task and load its subtasks.")
        );

        subtaskTable.setFixedCellSize(36);

        idColumn.setMinWidth(60);
        idColumn.setMaxWidth(100);
        nameColumn.setMinWidth(180);
        completedColumn.setMinWidth(120);

        // Parent task indicator

        Label parentTitle = new Label("CURRENT PARENT TASK");
        parentTitle.getStyleClass().add("section-subtitle");

        subtaskParentNameLabel =
                new Label("No parent task selected");

        subtaskParentNameLabel.getStyleClass()
                .add("selected-task-name");

        subtaskParentNameLabel.setWrapText(true);

        subtaskParentIdLabel =
                new Label("Select a task from the Tasks tab");

        subtaskParentIdLabel.getStyleClass()
                .add("selected-task-id");

        VBox parentTaskCard = new VBox(
                6,
                parentTitle,
                subtaskParentNameLabel,
                subtaskParentIdLabel
        );

        parentTaskCard.getStyleClass()
                .add("selected-task-card");

        // Subtask creation

        Label createTitle = new Label("Manage Subtasks");
        createTitle.getStyleClass().add("section-title");

        subtaskNameField = new TextField();
        subtaskNameField.setPromptText("Enter subtask name");

        Button addButton = new Button("Add Subtask");
        addButton.getStyleClass().add("primary-button");

        Button loadButton = new Button("Load Subtasks");
        loadButton.getStyleClass().add("secondary-button");

        var selectedParentProperty =
                taskTable.getSelectionModel()
                        .selectedItemProperty();

        addButton.disableProperty().bind(
                selectedParentProperty.isNull()
        );

        loadButton.disableProperty().bind(
                selectedParentProperty.isNull()
        );

        addButton.setMaxWidth(Double.MAX_VALUE);
        loadButton.setMaxWidth(Double.MAX_VALUE);

        addButton.setOnAction(e -> addSubtaskToSelectedTask());
        loadButton.setOnAction(e -> loadSubtasksForSelectedTask());

        VBox createSection = new VBox(
                12,
                createTitle,
                parentTaskCard,
                new Label("Subtask Name"),
                subtaskNameField,
                addButton,
                loadButton
        );

        createSection.getStyleClass().add("form-section");

        // Subtask actions

        Label actionsTitle =
                new Label("Selected Subtask Actions");

        actionsTitle.getStyleClass().add("section-title");

        Button completeButton = new Button("Complete");
        Button reopenButton = new Button("Reopen");
        Button deleteButton = new Button("Delete Subtask");

        // Disable actions when no subtask is selected
        var selectedSubtaskProperty =
                subtaskTable.getSelectionModel()
                        .selectedItemProperty();

        completeButton.disableProperty().bind(
                selectedSubtaskProperty.isNull()
        );

        reopenButton.disableProperty().bind(
                selectedSubtaskProperty.isNull()
        );

        deleteButton.disableProperty().bind(
                selectedSubtaskProperty.isNull()
        );

        completeButton.getStyleClass().add("success-button");
        reopenButton.getStyleClass().add("secondary-button");
        deleteButton.getStyleClass().add("danger-button");

        completeButton.setMaxWidth(Double.MAX_VALUE);
        reopenButton.setMaxWidth(Double.MAX_VALUE);
        deleteButton.setMaxWidth(Double.MAX_VALUE);

        completeButton.setOnAction(
                e -> completeSelectedSubtask()
        );
        completedColumn.setCellFactory(
                column -> createSubtaskCompletionCell()
        );

        reopenButton.setOnAction(
                e -> reopenSelectedSubtask()
        );

        deleteButton.setOnAction(
                e -> confirmDeleteSelectedSubtask()
        );

        GridPane actionGrid = new GridPane();
        actionGrid.setHgap(10);
        actionGrid.setVgap(10);

        ColumnConstraints column1 = new ColumnConstraints();
        column1.setPercentWidth(50);
        column1.setHgrow(Priority.ALWAYS);

        ColumnConstraints column2 = new ColumnConstraints();
        column2.setPercentWidth(50);
        column2.setHgrow(Priority.ALWAYS);

        actionGrid.getColumnConstraints().addAll(
                column1,
                column2
        );

        actionGrid.add(completeButton, 0, 0);
        actionGrid.add(reopenButton, 1, 0);
        actionGrid.add(deleteButton, 0, 1, 2, 1);

        VBox actionsSection = new VBox(
                12,
                actionsTitle,
                actionGrid
        );

        actionsSection.getStyleClass().add("form-section");

        // Right-side management panel

        VBox controls = new VBox(
                16,
                createSection,
                actionsSection
        );

        controls.getStyleClass().add("form-panel");
        controls.setPrefWidth(380);
        controls.setMinWidth(320);

        ScrollPane controlsScroll = new ScrollPane(controls);
        controlsScroll.setFitToWidth(true);
        controlsScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        // Main layout

        BorderPane pane = new BorderPane();
        pane.setCenter(subtaskTable);
        pane.setRight(controlsScroll);

        updateSubtaskParentIndicator();

        return pane;
    }

    private void updateSubtaskParentIndicator() {
        if (subtaskParentNameLabel == null ||
                subtaskParentIdLabel == null) {
            return;
        }

        Task selectedTask =
                taskTable.getSelectionModel().getSelectedItem();

        taskTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldTask, newTask) -> {
                    updateSelectedTaskIndicator();
                    updateSubtaskParentIndicator();
                });

        if (selectedTask == null) {
            subtaskParentNameLabel.setText("No parent task selected");
            subtaskParentIdLabel.setText(
                    "Select a task from the Tasks tab"
            );
            return;
        }

        subtaskParentNameLabel.setText(selectedTask.getName());
        subtaskParentIdLabel.setText(
                "Task #" + selectedTask.getTaskId()
        );
    }

    private Parent buildPomodoroTab() {

        sessionTable = new TableView<>();

        // Session table columns

        TableColumn<PomodoroSession, Long> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().getSessionId()
                )
        );

        TableColumn<PomodoroSession, Long> taskIdColumn =
                new TableColumn<>("Task ID");

        taskIdColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().getTaskId()
                )
        );

        TableColumn<PomodoroSession, String> typeColumn =
                new TableColumn<>("Type");

        typeColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getType() != null
                                ? formatEnum(cellData.getValue().getType())
                                : ""
                )
        );

        TableColumn<PomodoroSession, Integer> plannedColumn =
                new TableColumn<>("Planned Minutes");

        plannedColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().getPlannedMinutes()
                )
        );

        TableColumn<PomodoroSession, String> startColumn =
                new TableColumn<>("Start Time");

        startColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getStartTime() != null
                                ? cellData.getValue().getStartTime()
                                .format(SESSION_TIME_FORMAT)
                                : ""
                )
        );

        TableColumn<PomodoroSession, String> endColumn =
                new TableColumn<>("End Time");

        endColumn.setCellValueFactory(cellData ->
                new SimpleStringProperty(
                        cellData.getValue().getEndTime() != null
                                ? cellData.getValue()
                                .getEndTime()
                                .format(SESSION_TIME_FORMAT)
                                : ""
                )
        );

        TableColumn<PomodoroSession, Boolean> completedColumn =
                new TableColumn<>("Completed");

        completedColumn.setCellValueFactory(cellData ->
                new javafx.beans.property.SimpleObjectProperty<>(
                        cellData.getValue().isCompleted()
                )
        );

        completedColumn.setCellFactory(
                column -> createSessionCompletionCell()
        );

        sessionTable.getColumns().addAll(
                idColumn,
                taskIdColumn,
                typeColumn,
                plannedColumn,
                startColumn,
                endColumn,
                completedColumn
        );

        sessionTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_ALL_COLUMNS
        );

        sessionTable.setPlaceholder(
                new Label("Select a task and load its Pomodoro sessions.")
        );

        sessionTable.setFixedCellSize(36);

        idColumn.setMinWidth(55);
        taskIdColumn.setMinWidth(70);
        typeColumn.setMinWidth(90);
        plannedColumn.setMinWidth(110);
        startColumn.setMinWidth(150);
        endColumn.setMinWidth(150);
        completedColumn.setMinWidth(110);

        // Parent task indicator

        Label parentTitle = new Label("CURRENT PARENT TASK");
        parentTitle.getStyleClass().add("section-subtitle");

        pomodoroParentNameLabel =
                new Label("No parent task selected");

        pomodoroParentNameLabel.getStyleClass()
                .add("selected-task-name");

        pomodoroParentNameLabel.setWrapText(true);

        pomodoroParentIdLabel =
                new Label("Select a task from the Tasks tab");

        pomodoroParentIdLabel.getStyleClass()
                .add("selected-task-id");

        VBox parentTaskCard = new VBox(
                6,
                parentTitle,
                pomodoroParentNameLabel,
                pomodoroParentIdLabel
        );

        parentTaskCard.getStyleClass()
                .add("selected-task-card");

        // Session creation

        Label createTitle =
                new Label("Manage Pomodoro Sessions");

        createTitle.getStyleClass().add("section-title");

        pomodoroTypeBox = new ComboBox<>();
        pomodoroTypeBox.setItems(
                FXCollections.observableArrayList(
                        PomodoroType.values()
                )
        );
        pomodoroTypeBox.setValue(PomodoroType.FOCUS);
        pomodoroTypeBox.setMaxWidth(Double.MAX_VALUE);
        pomodoroTypeBox.setConverter(
                createEnumConverter(PomodoroType.class)
        );

        plannedMinutesField = new TextField();
        plannedMinutesField.setPromptText("Planned minutes");
        plannedMinutesField.setText("25");

        Button startButton =
                new Button("Start New Session");

        Button loadButton =
                new Button("Load Sessions");

        startButton.getStyleClass().add("primary-button");
        loadButton.getStyleClass().add("secondary-button");

        startButton.setMaxWidth(Double.MAX_VALUE);
        loadButton.setMaxWidth(Double.MAX_VALUE);

        startButton.setOnAction(
                e -> startNewSessionForSelectedTask()
        );

        loadButton.setOnAction(
                e -> loadSessionsForSelectedTask()
        );

        VBox createSection = new VBox(
                12,
                createTitle,
                parentTaskCard,
                new Label("Pomodoro Type"),
                pomodoroTypeBox,
                new Label("Planned Minutes"),
                plannedMinutesField,
                startButton,
                loadButton
        );

        createSection.getStyleClass().add("form-section");

        // Selected session actions

        Label actionsTitle =
                new Label("Selected Session Actions");

        actionsTitle.getStyleClass().add("section-title");

        Button completeButton =
                new Button("Complete Session");

        Button deleteButton =
                new Button("Delete Session");

        completeButton.getStyleClass().add("success-button");
        deleteButton.getStyleClass().add("danger-button");

        completeButton.setMaxWidth(Double.MAX_VALUE);
        deleteButton.setMaxWidth(Double.MAX_VALUE);

        completeButton.setOnAction(
                e -> completeSelectedSession()
        );

        deleteButton.setOnAction(
                e -> confirmDeleteSelectedSession()
        );

        var selectedParentProperty =
                taskTable.getSelectionModel()
                        .selectedItemProperty();

        startButton.disableProperty().bind(
                selectedParentProperty.isNull()
        );

        loadButton.disableProperty().bind(
                selectedParentProperty.isNull()
        );

        var selectedSessionProperty =
                sessionTable.getSelectionModel()
                        .selectedItemProperty();

        completeButton.disableProperty().bind(
                selectedSessionProperty.isNull()
        );

        deleteButton.disableProperty().bind(
                selectedSessionProperty.isNull()
        );

        VBox actionsSection = new VBox(
                12,
                actionsTitle,
                completeButton,
                deleteButton
        );

        actionsSection.getStyleClass().add("form-section");

        // Right-side panel

        VBox controls = new VBox(
                16,
                createSection,
                actionsSection
        );

        controls.getStyleClass().add("form-panel");
        controls.setPrefWidth(380);
        controls.setMinWidth(320);

        ScrollPane controlsScroll = new ScrollPane(controls);
        controlsScroll.setFitToWidth(true);
        controlsScroll.setHbarPolicy(
                ScrollPane.ScrollBarPolicy.NEVER
        );

        // Main layout

        BorderPane pane = new BorderPane();
        pane.setCenter(sessionTable);
        pane.setRight(controlsScroll);

        updatePomodoroParentIndicator();

        return pane;
    }

    private void updatePomodoroParentIndicator() {

        if (pomodoroParentNameLabel == null ||
                pomodoroParentIdLabel == null) {
            return;
        }

        Task selectedTask =
                taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            pomodoroParentNameLabel.setText(
                    "No parent task selected"
            );

            pomodoroParentIdLabel.setText(
                    "Select a task from the Tasks tab"
            );

            return;
        }

        pomodoroParentNameLabel.setText(
                selectedTask.getName()
        );

        pomodoroParentIdLabel.setText(
                "Task #" + selectedTask.getTaskId()
        );
    }

    private VBox buildForm() {
        Label formTitle = new Label("Create New Task");
        formTitle.getStyleClass().add("section-title");

        Label formSubtitle = new Label("Enter task details below");
        formSubtitle.getStyleClass().add("section-subtitle");

        nameField.setPromptText("Task name");

        descriptionArea.setPromptText("Task description");
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setWrapText(true);

        priorityBox.setItems(
                FXCollections.observableArrayList(TaskPriority.values())
        );
        priorityBox.setValue(TaskPriority.MEDIUM);
        priorityBox.setMaxWidth(Double.MAX_VALUE);
        priorityBox.setConverter(
                createEnumConverter(TaskPriority.class)
        );

        categoryBox.setItems(
                FXCollections.observableArrayList(TaskCategory.values())
        );
        categoryBox.setValue(TaskCategory.OTHERS);
        categoryBox.setMaxWidth(Double.MAX_VALUE);
        categoryBox.setConverter(
                createEnumConverter(TaskCategory.class)
        );

        deadlinePicker.setValue(LocalDate.now().plusDays(1));
        deadlinePicker.setMaxWidth(Double.MAX_VALUE);

        Button createButton = new Button("Create Task");
        createButton.getStyleClass().add("primary-button");
        createButton.setMaxWidth(Double.MAX_VALUE);
        createButton.setOnAction(e -> createTask());

        Button refreshButton = new Button("Refresh Tasks");
        refreshButton.getStyleClass().add("secondary-button");
        refreshButton.setMaxWidth(Double.MAX_VALUE);
        refreshButton.setOnAction(e -> {
            loadTasks();
            showAlert(
                    Alert.AlertType.INFORMATION,
                    "Refreshed",
                    "Tasks updated from database."
            );
        });

        VBox nameGroup = new VBox(6,
                new Label("Name"),
                nameField
        );

        VBox descriptionGroup = new VBox(6,
                new Label("Description"),
                descriptionArea
        );

        VBox priorityGroup = new VBox(6,
                new Label("Priority"),
                priorityBox
        );

        VBox categoryGroup = new VBox(6,
                new Label("Category"),
                categoryBox
        );

        HBox priorityCategoryRow = new HBox(
                12,
                priorityGroup,
                categoryGroup
        );

        HBox.setHgrow(priorityGroup, Priority.ALWAYS);
        HBox.setHgrow(categoryGroup, Priority.ALWAYS);

        priorityGroup.setMaxWidth(Double.MAX_VALUE);
        categoryGroup.setMaxWidth(Double.MAX_VALUE);

        VBox deadlineGroup = new VBox(6,
                new Label("Deadline"),
                deadlinePicker
        );

        VBox createSection = new VBox(
                12,
                formTitle,
                formSubtitle,
                nameGroup,
                descriptionGroup,
                priorityCategoryRow,
                deadlineGroup,
                createButton
        );

        createSection.getStyleClass().add("form-section");

        Label actionsTitle = new Label("Selected Task Actions");
        actionsTitle.getStyleClass().add("section-title");

        selectedTaskNameLabel = new Label("No task selected");
        selectedTaskNameLabel.getStyleClass().add("selected-task-name");
        selectedTaskNameLabel.setWrapText(true);

        selectedTaskIdLabel = new Label(
                "Select a task from the Tasks tab"
        );
        selectedTaskIdLabel.getStyleClass().add("selected-task-id");

        selectedTaskStatusLabel = new Label();
        selectedTaskStatusLabel.getStyleClass().add("selected-task-status");

        VBox selectedTaskInfo = new VBox(
                6,
                selectedTaskNameLabel,
                selectedTaskIdLabel,
                selectedTaskStatusLabel
        );

        selectedTaskInfo.getStyleClass().add("selected-task-card");

        Label actionsSubtitle = new Label(
                "Select a task from the table to manage its status"
        );
        actionsSubtitle.getStyleClass().add("section-subtitle");
        actionsSubtitle.setWrapText(true);

        Button startButton = new Button("Start");
        Button completeButton = new Button("Complete");
        Button reopenButton = new Button("Reopen");
        Button deleteButton = new Button("Delete");

        startButton.getStyleClass().add("secondary-button");
        completeButton.getStyleClass().add("success-button");
        reopenButton.getStyleClass().add("secondary-button");
        deleteButton.getStyleClass().add("danger-button");

        startButton.setMaxWidth(Double.MAX_VALUE);
        completeButton.setMaxWidth(Double.MAX_VALUE);
        reopenButton.setMaxWidth(Double.MAX_VALUE);
        deleteButton.setMaxWidth(Double.MAX_VALUE);

        startButton.setOnAction(e -> startSelectedTask());
        completeButton.setOnAction(e -> completeSelectedTask());
        reopenButton.setOnAction(e -> reopenSelectedTask());
        deleteButton.setOnAction(e -> confirmDeleteSelectedTask());

        var selectedTaskProperty =
                taskTable.getSelectionModel()
                        .selectedItemProperty();

        startButton.disableProperty().bind(
                selectedTaskProperty.isNull()
        );

        completeButton.disableProperty().bind(
                selectedTaskProperty.isNull()
        );

        reopenButton.disableProperty().bind(
                selectedTaskProperty.isNull()
        );

        deleteButton.disableProperty().bind(
                selectedTaskProperty.isNull()
        );

        GridPane actionsGrid = new GridPane();
        actionsGrid.setHgap(10);
        actionsGrid.setVgap(10);

        ColumnConstraints leftColumn = new ColumnConstraints();
        leftColumn.setPercentWidth(50);
        leftColumn.setHgrow(Priority.ALWAYS);

        ColumnConstraints rightColumn = new ColumnConstraints();
        rightColumn.setPercentWidth(50);
        rightColumn.setHgrow(Priority.ALWAYS);

        actionsGrid.getColumnConstraints().addAll(
                leftColumn,
                rightColumn
        );

        actionsGrid.add(startButton, 0, 0);
        actionsGrid.add(completeButton, 1, 0);
        actionsGrid.add(reopenButton, 0, 1);
        actionsGrid.add(deleteButton, 1, 1);

        VBox actionsSection = new VBox(
                12,
                actionsTitle,
                actionsSubtitle,
                selectedTaskInfo,
                actionsGrid,
                refreshButton
        );

        actionsSection.getStyleClass().add("form-section");

        VBox formBox = new VBox(
                16,
                createSection,
                actionsSection
        );

        formBox.getStyleClass().add("form-panel");

        return formBox;
    }


    private void createTask() {
        try {
            String name = nameField.getText().trim();
            String description = descriptionArea.getText().trim();
            TaskPriority priority = priorityBox.getValue();
            TaskCategory category = categoryBox.getValue();
            LocalDate deadline = deadlinePicker.getValue();

            if (name.isBlank()) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Task name cannot be empty.");
                return;
            }

            Task createdTask = taskController.createTask(name, description, priority, category, deadline);

            showAlert(Alert.AlertType.INFORMATION, "Success", "Task created successfully. ID: " + createdTask.getTaskId());

            clearForm();
            loadTasks();

        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to create task: " + ex.getMessage());
        }
    }

    private void loadTasks() {
        try {
            // Remember which task is currently selected
            Task previouslySelected =
                    taskTable.getSelectionModel().getSelectedItem();

            Long selectedTaskId = previouslySelected != null
                    ? previouslySelected.getTaskId()
                    : null;

            // Retrieve the latest tasks
            List<Task> tasks = taskController.getAllTasks();

            // Prevent selection listeners from reacting during refresh
            refreshingTasks = true;

            try {
                // Replace the table contents
                taskTable.setItems(
                        FXCollections.observableArrayList(tasks)
                );

                // Restore the previous selection if the task still exists
                if (selectedTaskId != null) {
                    for (Task task : tasks) {
                        if (java.util.Objects.equals(
                                task.getTaskId(),
                                selectedTaskId
                        )) {
                            taskTable.getSelectionModel().select(task);
                            break;
                        }
                    }
                }

            } finally {
                // Always release the guard, even if an error occurs
                refreshingTasks = false;
            }

            // If the previous task no longer exists, clear its subtasks
            if (taskTable.getSelectionModel().getSelectedItem() == null) {
                subtaskTable.getItems().clear();
            }

            // If the selected task no longer exists, clear its sessions
            if (taskTable.getSelectionModel().getSelectedItem() == null) {
                sessionTable.getItems().clear();
            }

            // Update the UI
            taskTable.refresh();
            updateSelectedTaskIndicator();

        } catch (Exception ex) {
            showAlert(
                    Alert.AlertType.ERROR,
                    "Error",
                    "Failed to load tasks: " + ex.getMessage()
            );
        }
    }

    private void startSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a task first.");
            return;
        }

        try {
            Task updatedTask = taskController.startTask(selectedTask.getTaskId());
            loadTasks();

            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Task started. New status: " + updatedTask.getStatus());

        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to start task: " + ex.getMessage());
        }
    }

    private void completeSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a task first.");
            return;
        }

        try {
            Task updatedTask = taskController.completeTask(selectedTask.getTaskId());
            loadTasks();

            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Task completed. New status: " + updatedTask.getStatus());

        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to complete task: " + ex.getMessage());
        }
    }

    private void reopenSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a task first.");
            return;
        }

        try {
            Task updatedTask = taskController.reopenTask(selectedTask.getTaskId());
            loadTasks();

            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Task reopened. New status: " + updatedTask.getStatus());

        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to reopen task: " + ex.getMessage());
        }
    }

    private void deleteSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();
        if (selectedTask == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a task first.");
            return;
        }

        try {
            boolean deleted = taskController.deleteTask(selectedTask.getTaskId());
            if (deleted) {
                loadTasks();
            }
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to delete task: " + ex.getMessage());
        }
    }

    private void loadSubtasksForSelectedTask() {

        Task selectedTask =
                taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            subtaskTable.getItems().clear();

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Task Selected",
                    "Please select a task from the Tasks tab first."
            );
            return;
        }

        Subtask previouslySelected =
                subtaskTable.getSelectionModel().getSelectedItem();

        Long selectedSubtaskId = previouslySelected != null
                ? previouslySelected.getSubtaskId()
                : null;

        try {
            List<Subtask> subtasks =
                    subtaskController.getSubtasksByTaskId(
                            selectedTask.getTaskId()
                    );

            subtaskTable.setItems(
                    FXCollections.observableArrayList(subtasks)
            );

            if (selectedSubtaskId != null) {
                for (Subtask subtask : subtasks) {

                    if (java.util.Objects.equals(
                            subtask.getSubtaskId(),
                            selectedSubtaskId
                    )) {
                        subtaskTable.getSelectionModel()
                                .select(subtask);
                        break;
                    }
                }
            }

            subtaskTable.refresh();

        } catch (Exception ex) {
            showAlert(
                    Alert.AlertType.ERROR,
                    "Error",
                    "Failed to load subtasks: " + ex.getMessage()
            );
        }
    }

    private void addSubtaskToSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            showAlert(Alert.AlertType.WARNING, "No Task Selected", "Please select a task first.");
            return;
        }

        String name = subtaskNameField.getText().trim();

        if (name.isBlank()) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "Subtask name cannot be empty.");
            return;
        }

        try {
            subtaskController.createSubtask(selectedTask.getTaskId(), name);
            subtaskNameField.clear();
            loadSubtasksForSelectedTask();
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to add subtask: " + ex.getMessage());
        }
    }

    private void completeSelectedSubtask() {
        Subtask selectedSubtask = subtaskTable.getSelectionModel().getSelectedItem();

        if (selectedSubtask == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a subtask first.");
            return;
        }

        try {
            subtaskController.completeSubtask(selectedSubtask.getSubtaskId());
            loadSubtasksForSelectedTask();
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to complete subtask: " + ex.getMessage());
        }
    }

    private void reopenSelectedSubtask() {
        Subtask selectedSubtask = subtaskTable.getSelectionModel().getSelectedItem();

        if (selectedSubtask == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a subtask first.");
            return;
        }

        try {
            subtaskController.reopenSubtask(selectedSubtask.getSubtaskId());
            loadSubtasksForSelectedTask();
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to reopen subtask: " + ex.getMessage());
        }
    }

    private void deleteSelectedSubtask() {
        Subtask selectedSubtask = subtaskTable.getSelectionModel().getSelectedItem();

        if (selectedSubtask == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a subtask first.");
            return;
        }

        try {
            subtaskController.deleteSubtask(selectedSubtask.getSubtaskId());
            loadSubtasksForSelectedTask();
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to delete subtask: " + ex.getMessage());
        }
    }

    private void loadSessionsForSelectedTask() {

        Task selectedTask =
                taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            sessionTable.getItems().clear();

            showAlert(
                    Alert.AlertType.WARNING,
                    "No Task Selected",
                    "Please select a task from the Tasks tab first."
            );
            return;
        }

        PomodoroSession previouslySelected =
                sessionTable.getSelectionModel().getSelectedItem();

        Long selectedSessionId = previouslySelected != null
                ? previouslySelected.getSessionId()
                : null;

        try {
            List<PomodoroSession> sessions =
                    pomodoroSessionController.getSessionsByTaskId(
                            selectedTask.getTaskId()
                    );

            sessionTable.setItems(
                    FXCollections.observableArrayList(sessions)
            );

            if (selectedSessionId != null) {
                for (PomodoroSession session : sessions) {
                    if (java.util.Objects.equals(
                            session.getSessionId(),
                            selectedSessionId
                    )) {
                        sessionTable.getSelectionModel()
                                .select(session);
                        break;
                    }
                }
            }

            sessionTable.refresh();

        } catch (Exception ex) {
            showAlert(
                    Alert.AlertType.ERROR,
                    "Error",
                    "Failed to load Pomodoro sessions: "
                            + ex.getMessage()
            );
        }
    }

    private void startNewSessionForSelectedTask() {
        Task selectedTask = taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            showAlert(Alert.AlertType.WARNING, "No Task Selected", "Please select a task first.");
            return;
        }

        try {
            PomodoroType type = pomodoroTypeBox.getValue();
            int plannedMinutes = Integer.parseInt(plannedMinutesField.getText().trim());

            if (plannedMinutes <= 0) {
                showAlert(Alert.AlertType.ERROR, "Validation Error", "Planned minutes must be greater than 0.");
                return;
            }

            PomodoroSession session = pomodoroSessionController.createSession(
                    selectedTask.getTaskId(),
                    type,
                    plannedMinutes
            );

            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Pomodoro session started. Session ID: " + session.getSessionId());

            loadSessionsForSelectedTask();

        } catch (NumberFormatException ex) {
            showAlert(Alert.AlertType.ERROR, "Validation Error", "Please enter a valid number for planned minutes.");
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to start pomodoro session: " + ex.getMessage());
        }
    }

    private void completeSelectedSession() {
        PomodoroSession selectedSession = sessionTable.getSelectionModel().getSelectedItem();

        if (selectedSession == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a pomodoro session first.");
            return;
        }

        try {
            PomodoroSession completedSession =
                    pomodoroSessionController.completeSession(selectedSession.getSessionId());

            showAlert(Alert.AlertType.INFORMATION, "Success",
                    "Session completed. Completed: " + completedSession.isCompleted());

            loadSessionsForSelectedTask();

        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to complete session: " + ex.getMessage());
        }
    }

    private void deleteSelectedSession() {
        PomodoroSession selectedSession = sessionTable.getSelectionModel().getSelectedItem();

        if (selectedSession == null) {
            showAlert(Alert.AlertType.WARNING, "No Selection", "Please select a pomodoro session first.");
            return;
        }

        try {
            boolean deleted = pomodoroSessionController.deleteSession(selectedSession.getSessionId());

            if (deleted) {
                showAlert(Alert.AlertType.INFORMATION, "Deleted", "Pomodoro session deleted successfully.");
                loadSessionsForSelectedTask();
            } else {
                showAlert(Alert.AlertType.WARNING, "Not Found", "Pomodoro session was not found.");
            }

        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Error", "Failed to delete session: " + ex.getMessage());
        }
    }

    private void clearForm() {
        nameField.clear();
        descriptionArea.clear();
        priorityBox.setValue(TaskPriority.MEDIUM);
        categoryBox.setValue(TaskCategory.OTHERS);
        deadlinePicker.setValue(LocalDate.now().plusDays(1));
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void updateSelectedTaskIndicator() {

        Task selectedTask =
                taskTable.getSelectionModel().getSelectedItem();

        if (selectedTaskNameLabel == null) {
            return;
        }

        if (selectedTask == null) {
            selectedTaskNameLabel.setText("No task selected");
            selectedTaskIdLabel.setText(
                    "Select a task from the Tasks tab"
            );
            selectedTaskStatusLabel.setText("");

            return;
        }

        selectedTaskNameLabel.setText(selectedTask.getName());

        selectedTaskIdLabel.setText(
                "Task #" + selectedTask.getTaskId()
        );

        selectedTaskStatusLabel.setText(
                formatEnum(selectedTask.getStatus())
        );
    }

    private String formatEnum(Enum<?> value) {
        if (value == null) {
            return "";
        }

        String[] words = value.name()
                .toLowerCase(java.util.Locale.ROOT)
                .split("_");

        StringBuilder formatted = new StringBuilder();

        for (String word : words) {
            if (!formatted.isEmpty()) {
                formatted.append(" ");
            }

            formatted.append(
                    Character.toUpperCase(word.charAt(0))
            ).append(word.substring(1));
        }

        return formatted.toString();
    }

    private <T> TableCell<Task, T> createBadgeCell(String prefix) {

        return new TableCell<>() {

            private final Label badge = new Label();

            {
                badge.getStyleClass().add("table-badge");
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);

                if (empty || item == null) {
                    setGraphic(null);
                    return;
                }

                badge.setText(
                        item instanceof Enum<?> enumValue
                                ? formatEnum(enumValue)
                                : item.toString()
                );

                badge.getStyleClass().removeIf(
                        style -> style.startsWith(prefix + "-")
                );

                if (item instanceof Enum<?> enumValue) {
                    badge.getStyleClass().add(
                            prefix + "-"
                                    + enumValue.name()
                                    .toLowerCase(java.util.Locale.ROOT)
                                    .replace("_", "-")
                    );
                }

                setGraphic(badge);
            }
        };
    }

    private void confirmDeleteSelectedTask() {

        Task selectedTask =
                taskTable.getSelectionModel().getSelectedItem();

        if (selectedTask == null) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "No Task Selected",
                    "Please select a task to delete."
            );
            return;
        }

        Alert confirmation = new Alert(
                Alert.AlertType.CONFIRMATION
        );

        confirmation.setTitle("Confirm Task Deletion");
        confirmation.setHeaderText("Delete selected task?");

        confirmation.setContentText(
                "Task: " + selectedTask.getName() +
                        "\nTask ID: " + selectedTask.getTaskId() +
                        "\n\nThis action cannot be undone."
        );

        ButtonType deleteButtonType = new ButtonType(
                "Delete Task",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelButtonType = new ButtonType(
                "Cancel",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        confirmation.getButtonTypes().setAll(
                deleteButtonType,
                cancelButtonType
        );

        Scene currentScene = taskTable.getScene();

        if (currentScene != null) {
            confirmation.getDialogPane()
                    .getStylesheets()
                    .setAll(currentScene.getStylesheets());
        }

        if (currentScene != null
                && currentScene.getWindow() != null) {
            confirmation.initOwner(currentScene.getWindow());
        }

        confirmation.showAndWait().ifPresent(response -> {
            if (response == deleteButtonType) {
                deleteSelectedTask();
            }
        });
    }

    private <E extends Enum<E>> StringConverter<E> createEnumConverter(
            Class<E> enumClass
    ) {
        return new StringConverter<>() {

            @Override
            public String toString(E value) {
                return value == null ? "" : formatEnum(value);
            }

            @Override
            public E fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }

                for (E constant : enumClass.getEnumConstants()) {
                    if (formatEnum(constant).equalsIgnoreCase(text)
                            || constant.name().equalsIgnoreCase(text)) {
                        return constant;
                    }
                }

                throw new IllegalArgumentException(
                        "Unknown enum value: " + text
                );
            }
        };
    }

    private TableCell<Subtask, Boolean> createSubtaskCompletionCell() {

        return new TableCell<>() {

            private final Label badge = new Label();

            {
                badge.getStyleClass().add("table-badge");
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Boolean completed, boolean empty) {
                super.updateItem(completed, empty);

                if (empty || completed == null) {
                    setGraphic(null);
                    return;
                }

                badge.getStyleClass().removeAll(
                        "subtask-completed",
                        "subtask-pending"
                );

                if (completed) {
                    badge.setText("Completed");
                    badge.getStyleClass().add("subtask-completed");
                } else {
                    badge.setText("Pending");
                    badge.getStyleClass().add("subtask-pending");
                }

                setGraphic(badge);
            }
        };
    }

    private void confirmDeleteSelectedSubtask() {

        Subtask selectedSubtask =
                subtaskTable.getSelectionModel().getSelectedItem();

        if (selectedSubtask == null) {
            showAlert(
                    Alert.AlertType.WARNING,
                    "No Subtask Selected",
                    "Please select a subtask to delete."
            );
            return;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Confirm Subtask Deletion");
        confirmation.setHeaderText("Delete selected subtask?");

        confirmation.setContentText(
                "Subtask: " + selectedSubtask.getName() +
                        "\nSubtask ID: " + selectedSubtask.getSubtaskId() +
                        "\n\nThis action cannot be undone."
        );

        ButtonType deleteType = new ButtonType(
                "Delete Subtask",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelType = new ButtonType(
                "Cancel",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        confirmation.getButtonTypes().setAll(
                deleteType,
                cancelType
        );

        Scene scene = subtaskTable.getScene();

        if (scene != null) {
            confirmation.getDialogPane()
                    .getStylesheets()
                    .setAll(scene.getStylesheets());

            if (scene.getWindow() != null) {
                confirmation.initOwner(scene.getWindow());
            }
        }

        confirmation.showAndWait().ifPresent(response -> {
            if (response == deleteType) {
                deleteSelectedSubtask();
            }
        });
    }

    private TableCell<PomodoroSession, Boolean>
    createSessionCompletionCell() {

        return new TableCell<>() {

            private final Label badge = new Label();

            {
                badge.getStyleClass().add("table-badge");
                setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
                setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            }

            @Override
            protected void updateItem(Boolean completed, boolean empty) {
                super.updateItem(completed, empty);

                if (empty || completed == null) {
                    setGraphic(null);
                    return;
                }

                badge.getStyleClass().removeAll(
                        "subtask-completed",
                        "subtask-pending"
                );

                if (completed) {
                    badge.setText("Completed");
                    badge.getStyleClass().add("subtask-completed");
                } else {
                    badge.setText("In Progress");
                    badge.getStyleClass().add("subtask-pending");
                }

                setGraphic(badge);
            }
        };
    }

    private void confirmDeleteSelectedSession() {

        PomodoroSession selectedSession =
                sessionTable.getSelectionModel().getSelectedItem();

        if (selectedSession == null) {
            return;
        }

        Alert confirmation =
                new Alert(Alert.AlertType.CONFIRMATION);

        confirmation.setTitle("Confirm Session Deletion");
        confirmation.setHeaderText("Delete selected Pomodoro session?");

        confirmation.setContentText(
                "Session ID: " + selectedSession.getSessionId() +
                        "\nTask ID: " + selectedSession.getTaskId() +
                        "\n\nThis action cannot be undone."
        );

        ButtonType deleteType = new ButtonType(
                "Delete Session",
                ButtonBar.ButtonData.OK_DONE
        );

        ButtonType cancelType = new ButtonType(
                "Cancel",
                ButtonBar.ButtonData.CANCEL_CLOSE
        );

        confirmation.getButtonTypes().setAll(
                deleteType,
                cancelType
        );

        Scene scene = sessionTable.getScene();

        if (scene != null) {
            confirmation.getDialogPane()
                    .getStylesheets()
                    .setAll(scene.getStylesheets());

            if (scene.getWindow() != null) {
                confirmation.initOwner(scene.getWindow());
            }
        }

        confirmation.showAndWait().ifPresent(response -> {
            if (response == deleteType) {
                deleteSelectedSession();
            }
        });
    }
}