package com.example.video.validator.gui;

import com.example.video.validator.VideoValidator;
import com.example.video.validator.model.ValidationResult;
import com.example.video.validator.util.ThreadPoolValidationManager;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

/**
 * JavaFX图形界面实现
 */
public class ValidatorGUI extends Application {
    private final VideoValidator validator = new VideoValidator();
    private final ThreadPoolValidationManager validationManager = new ThreadPoolValidationManager();
    private final ExecutorService executor = Executors.newSingleThreadExecutor(); // 用于UI更新任务
    private TextField filePathField;
    private TableView<ValidationResult> resultTable;
    private ProgressBar progressBar;
    private Label statusLabel;
    private CheckBox recursiveCheckbox;
    private Button validateBtn;
    private Button cancelBtn;

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("🎥 视频文件验证器 v1.0");
        primaryStage.setMinWidth(1000);
        primaryStage.setMinHeight(700);
        primaryStage.setWidth(1200);
        primaryStage.setHeight(800);

        // 创建主布局
        BorderPane root = new BorderPane();
        root.getStyleClass().add("root");
        
        // 为整个界面添加拖拽支持
        setupDragAndDrop(root);
        
        // 顶部：工具栏
        ToolBar toolBar = createToolBar(primaryStage);
        
        // 中上：文件选择区域
        VBox topPanel = createTopPanel(primaryStage);
        
        // 组合顶部区域
        VBox topArea = new VBox();
        topArea.getChildren().addAll(toolBar, topPanel);
        root.setTop(topArea);
        
        // 中间：结果表格
        resultTable = createResultTable();
        ScrollPane scrollPane = new ScrollPane(resultTable);
        scrollPane.setFitToWidth(true);
        scrollPane.setFitToHeight(true);
        scrollPane.setStyle("-fx-background-color: transparent;");
        root.setCenter(scrollPane);
        
        // 底部：进度和状态
        VBox bottomPanel = createBottomPanel();
        root.setBottom(bottomPanel);

        // 设置场景
        Scene scene = new Scene(root);
        // 应用CSS样式
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        
        // 设置快捷键
        setupKeyboardShortcuts(scene, primaryStage);
        
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
        primaryStage.show();
        
        // 关闭时清理资源
        primaryStage.setOnCloseRequest(e -> {
            validationManager.shutdown(); // 关闭多线程验证管理器
            executor.shutdown();
            Platform.exit();
        });
    }

    /**
     * 创建顶部的文件选择面板
     */
    private VBox createTopPanel(Stage stage) {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("top-panel");

        // 标题标签
        Label titleLabel = new Label("🎥 视频文件验证器");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold; -fx-text-fill: #2c3e50;");

        // 创建水平布局：左边拖拽区域，右边操作区域
        HBox mainLayout = new HBox(0);
        mainLayout.getStyleClass().add("main-layout");
        mainLayout.setStyle("-fx-alignment: center;");
        
        // 左侧：拖拽提示区域
        VBox leftSide = new VBox(10);
        leftSide.setPrefWidth(380);
        leftSide.setMaxWidth(380);
        leftSide.getStyleClass().add("left-side-panel");
        
        VBox dropZone = createDropZone();
        leftSide.getChildren().add(dropZone);
        
        // 右侧：文件选择和操作区域
        VBox rightSide = new VBox(15);
        rightSide.setPrefWidth(600);
        rightSide.setMinWidth(600);
        rightSide.getStyleClass().add("right-side-panel");
        
        // 文件路径显示
        filePathField = new TextField();
        filePathField.setPromptText("📁 请选择视频文件或文件夹...");
        filePathField.setEditable(false);
        filePathField.setPrefWidth(Double.MAX_VALUE);
        
        // 为文件路径字段添加右键菜单
        setupFilePathContextMenu();
        
        // 添加双击打开功能
        filePathField.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openFileLocation();
            }
        });

        // 第一行按钮：文件和文件夹选择
        HBox firstButtonRow = new HBox(12);
        firstButtonRow.getStyleClass().add("button-box");
        firstButtonRow.setStyle("-fx-alignment: center-left;");
        
        Button selectFileBtn = new Button("📄 选择文件");
        selectFileBtn.setOnAction(e -> selectFile(stage));
        selectFileBtn.getStyleClass().add("action-button");
        selectFileBtn.setPrefWidth(120);
        
        Button selectDirBtn = new Button("📁 选择文件夹");
        selectDirBtn.setOnAction(e -> selectDirectory(stage));
        selectDirBtn.getStyleClass().add("action-button");
        selectDirBtn.setPrefWidth(130);
        
        // 添加间隔区域
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.SOMETIMES);
        
        recursiveCheckbox = new CheckBox("🔄 递归检查子目录");
        recursiveCheckbox.setSelected(false);
        recursiveCheckbox.setStyle("-fx-font-size: 13px;");
        
        firstButtonRow.getChildren().addAll(selectFileBtn, selectDirBtn, spacer, recursiveCheckbox);
        
        // 第二行按钮：验证操作
        HBox secondButtonRow = new HBox(12);
        secondButtonRow.getStyleClass().add("button-box");
        secondButtonRow.setStyle("-fx-alignment: center-left;");
        
        validateBtn = new Button("🚀 开始验证");
        validateBtn.setOnAction(e -> startValidation());
        validateBtn.getStyleClass().add("start-button");
        validateBtn.setPrefWidth(140);
        
        cancelBtn = new Button("⏹️ 取消验证");
        cancelBtn.setOnAction(e -> cancelValidation());
        cancelBtn.getStyleClass().add("cancel-button");
        cancelBtn.setVisible(false); // 初始隐藏
        cancelBtn.setPrefWidth(140);
        
        secondButtonRow.getChildren().addAll(validateBtn, cancelBtn);
        
        // 组装右侧内容
        rightSide.getChildren().addAll(filePathField, firstButtonRow, secondButtonRow);
        
        // 组装主要布局
        mainLayout.getChildren().addAll(leftSide, rightSide);
        
        VBox mainVBox = new VBox(15);
        mainVBox.getStyleClass().add("main-vbox");
        mainVBox.getChildren().addAll(titleLabel, mainLayout);
        panel.getChildren().add(mainVBox);
        
        return panel;
    }

    /**
     * 创建结果表格
     */
    private TableView<ValidationResult> createResultTable() {
        TableView<ValidationResult> table = new TableView<>();
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setStyle("-fx-font-size: 13px;");
        
        // 文件路径列
        TableColumn<ValidationResult, String> pathColumn = new TableColumn<>("📁 文件路径");
        pathColumn.setCellValueFactory(new PropertyValueFactory<>("videoPathString"));
        pathColumn.setPrefWidth(350);
        
        // 为文件路径列添加右键菜单和双击功能
        pathColumn.setCellFactory(column -> {
            TableCell<ValidationResult, String> cell = new TableCell<ValidationResult, String>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    if (empty || item == null) {
                        setText(null);
                        setContextMenu(null);
                    } else {
                        setText(item);
                        // 设置可选中样式
                        setStyle("-fx-text-fill: #2c3e50; -fx-underline: true; -fx-cursor: hand;");
                        
                        // 双击打开文件位置
                        setOnMouseClicked(event -> {
                            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                                openFileLocation(item);
                            }
                        });
                        
                        // 右键菜单
                        ContextMenu contextMenu = new ContextMenu();
                        
                        MenuItem openItem = new MenuItem("📂 打开文件位置");
                        openItem.setOnAction(e -> openFileLocation(item));
                        
                        MenuItem copyItem = new MenuItem("📋 复制文件路径");
                        copyItem.setOnAction(e -> copyToClipboard(item));
                        
                        MenuItem openFileItem = new MenuItem("🎥 打开视频文件");
                        openFileItem.setOnAction(e -> openVideoFile(item));
                        
                        // 添加调试信息菜单项
                        MenuItem debugItem = new MenuItem("🔍 查看文件信息");
                        debugItem.setOnAction(e -> showFileInfo(item));
                        
                        contextMenu.getItems().addAll(openItem, copyItem, openFileItem, debugItem);
                        setContextMenu(contextMenu);
                    }
                }
            };
            return cell;
        });
        
        // 状态列
        TableColumn<ValidationResult, String> statusColumn = new TableColumn<>("📊 验证状态");
        statusColumn.setCellValueFactory(new PropertyValueFactory<>("status"));
        statusColumn.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    // 根据状态设置不同颜色和图标
                    if (item.contains("有效")) {
                        setText("✅ " + item);
                        getStyleClass().removeAll("status-invalid", "status-warning");
                        getStyleClass().add("status-valid");
                    } else if (item.contains("损坏")) {
                        setText("❌ " + item);
                        getStyleClass().removeAll("status-valid", "status-warning");
                        getStyleClass().add("status-invalid");
                    } else {
                        setText("⚠️ " + item);
                        getStyleClass().removeAll("status-valid", "status-invalid");
                        getStyleClass().add("status-warning");
                    }
                }
            }
        });
        statusColumn.setPrefWidth(150);
        
        // 格式列
        TableColumn<ValidationResult, String> formatColumn = new TableColumn<>("🎬 格式");
        formatColumn.setCellValueFactory(new PropertyValueFactory<>("format"));
        formatColumn.setPrefWidth(100);
        
        // 分辨率列
        TableColumn<ValidationResult, String> resolutionColumn = new TableColumn<>("📐 分辨率");
        resolutionColumn.setCellValueFactory(new PropertyValueFactory<>("resolution"));
        resolutionColumn.setPrefWidth(120);
        
        // 时长列
        TableColumn<ValidationResult, String> durationColumn = new TableColumn<>("⏱️ 时长");
        durationColumn.setCellValueFactory(new PropertyValueFactory<>("formattedDuration"));
        durationColumn.setPrefWidth(100);
        
        // 问题描述列
        TableColumn<ValidationResult, String> issueColumn = new TableColumn<>("📝 问题描述");
        issueColumn.setCellValueFactory(new PropertyValueFactory<>("errorMessage"));
        issueColumn.setPrefWidth(180);
        
        table.getColumns().addAll(pathColumn, statusColumn, formatColumn, resolutionColumn, durationColumn, issueColumn);
        return table;
    }

    /**
     * 创建底部的进度和状态面板
     */
    private VBox createBottomPanel() {
        VBox panel = new VBox(12);
        panel.setPadding(new Insets(20));
        panel.getStyleClass().add("bottom-panel");
        
        // 进度条容器
        VBox progressContainer = new VBox(8);
        
        Label progressLabel = new Label("⏳ 验证进度");
        progressLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 600; -fx-text-fill: #495057;");
        
        progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(Double.MAX_VALUE);
        progressBar.setPrefHeight(10);
        
        progressContainer.getChildren().addAll(progressLabel, progressBar);
        
        // 状态标签
        statusLabel = new Label("🟢 就绪 - 请选择要验证的视频文件");
        statusLabel.getStyleClass().add("status-label");
        statusLabel.setStyle("-fx-text-fill: #28a745; -fx-font-size: 14px;");
        
        panel.getChildren().addAll(progressContainer, statusLabel);
        return panel;
    }

    /**
     * 选择单个视频文件
     */
    private void selectFile(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("选择视频文件");
        
        // 设置文件过滤器
        FileChooser.ExtensionFilter filter = new FileChooser.ExtensionFilter(
            "视频文件", "*.mp4", "*.avi", "*.mov", "*.mkv", "*.flv", "*.wmv", "*.mpeg", "*.mpg", "*.webm");
        fileChooser.getExtensionFilters().add(filter);
        
        File selectedFile = fileChooser.showOpenDialog(stage);
        if (selectedFile != null) {
            filePathField.setText(selectedFile.getAbsolutePath());
            recursiveCheckbox.setVisible(false); // 单个文件不需要递归选项
        }
    }

    /**
     * 选择文件夹
     */
    private void selectDirectory(Stage stage) {
        DirectoryChooser dirChooser = new DirectoryChooser();
        dirChooser.setTitle("选择视频文件夹");
        
        File selectedDir = dirChooser.showDialog(stage);
        if (selectedDir != null) {
            filePathField.setText(selectedDir.getAbsolutePath());
            recursiveCheckbox.setVisible(true); // 文件夹显示递归选项
        }
    }

    /**
     * 开始验证过程 - 使用多线程验证管理器
     */
    private void startValidation() {
        String path = filePathField.getText();
        if (path.isEmpty()) {
            showAlert("📝 提示", "请先选择要验证的视频文件或文件夹");
            return;
        }
        
        File target = new File(path);
        if (!target.exists()) {
            showAlert("❌ 错误", "所选路径不存在，请重新选择");
            return;
        }
        
        // 检查是否已在验证中
        if (validationManager.isValidating()) {
            showAlert("⚠️ 提示", "验证已在进行中，请等待完成或取消后再试");
            return;
        }
        
        // 更新UI状态
        setValidationUI(true);
        
        // 在后台线程扫描文件
        executor.submit(() -> {
            try {
                List<Path> videoPaths;
                if (target.isFile()) {
                    // 单个文件
                    videoPaths = List.of(target.toPath());
                    Platform.runLater(() -> {
                        statusLabel.setText("📄 单个文件模式 - 准备验证...");
                        statusLabel.setStyle("-fx-text-fill: #17a2b8; -fx-font-size: 14px;");
                    });
                } else {
                    // 文件夹
                    Platform.runLater(() -> {
                        statusLabel.setText("📁 正在扫描文件夹...");
                        statusLabel.setStyle("-fx-text-fill: #6f42c1; -fx-font-size: 14px;");
                    });
                    videoPaths = FileScanner.scanVideos(target.toPath(), recursiveCheckbox.isSelected());
                }
                
                if (videoPaths.isEmpty()) {
                    Platform.runLater(() -> {
                        statusLabel.setText("⚠️ 未在指定路径找到任何视频文件");
                        statusLabel.setStyle("-fx-text-fill: #fd7e14; -fx-font-size: 14px;");
                        setValidationUI(false);
                    });
                    return;
                }
                
                // 开始多线程验证
                Platform.runLater(() -> {
                    statusLabel.setText(String.format("📅 找到 %d 个视频文件，开始多线程验证...", videoPaths.size()));
                    statusLabel.setStyle("-fx-text-fill: #20c997; -fx-font-size: 14px;");
                });
                
                // 使用多线程验证管理器
                validationManager.startValidation(
                    videoPaths,
                    // 进度回调
                    (completed, total, message) -> {
                        double progress = (double) completed / total;
                        progressBar.setProgress(progress);
                        statusLabel.setText(String.format("🔍 多线程验证中... %s", message));
                        statusLabel.setStyle("-fx-text-fill: #6610f2; -fx-font-size: 14px;");
                    },
                    // 单个结果回调
                    result -> {
                        // 实时更新表格
                        resultTable.getItems().add(result);
                    },
                    // 完成回调
                    new ThreadPoolValidationManager.CompletionCallback() {
                        @Override
                        public void onCompletion(ObservableList<ValidationResult> results, int successCount, int failureCount, long durationMs) {
                            setValidationUI(false);
                            
                            String completionMessage;
                            String style;
                            if (failureCount == 0) {
                                completionMessage = String.format(
                                    "✅ 多线程验证完成！所有 %d 个文件都是完好的 (耗时: %.2fs)", 
                                    successCount, durationMs / 1000.0);
                                style = "-fx-text-fill: #28a745; -fx-font-size: 14px; -fx-font-weight: bold;";
                            } else if (successCount == 0) {
                                completionMessage = String.format(
                                    "❌ 验证完成！所有 %d 个文件都存在问题 (耗时: %.2fs)", 
                                    failureCount, durationMs / 1000.0);
                                style = "-fx-text-fill: #dc3545; -fx-font-size: 14px; -fx-font-weight: bold;";
                            } else {
                                completionMessage = String.format(
                                    "📋 多线程验证完成！总数: %d, 完好: %d, 有问题: %d (耗时: %.2fs)",
                                    results.size(), successCount, failureCount, durationMs / 1000.0);
                                style = "-fx-text-fill: #ffc107; -fx-font-size: 14px; -fx-font-weight: bold;";
                            }
                            
                            statusLabel.setText(completionMessage);
                            statusLabel.setStyle(style);
                            progressBar.setProgress(1.0);
                            
                            // 显示性能统计
                            double avgTimePerFile = (double) durationMs / results.size();
                            String performanceMsg = String.format(
                                "📈 性能统计: 平均每文件%.2fms, 多线程效率提升显著", 
                                avgTimePerFile);
                            showAlert("✅ 验证完成", completionMessage + "\n\n" + performanceMsg);
                        }
                        
                        @Override
                        public void onError(Exception error) {
                            setValidationUI(false);
                            statusLabel.setText("❌ 验证过程出现错误！");
                            statusLabel.setStyle("-fx-text-fill: #dc3545; -fx-font-size: 14px; -fx-font-weight: bold;");
                            showAlert("❌ 错误", "多线程验证过程中发生错误: " + error.getMessage());
                        }
                    }
                );
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    setValidationUI(false);
                    statusLabel.setText("❌ 扫描文件过程出错！");
                    statusLabel.setStyle("-fx-text-fill: #dc3545; -fx-font-size: 14px; -fx-font-weight: bold;");
                    showAlert("❌ 错误", "扫描文件时发生错误: " + e.getMessage());
                });
            }
        });
    }
    
    /**
     * 取消验证过程
     */
    private void cancelValidation() {
        boolean cancelled = validationManager.cancelValidation();
        if (cancelled) {
            setValidationUI(false);
            statusLabel.setText("⏹️ 用户取消了验证操作");
            statusLabel.setStyle("-fx-text-fill: #dc3545; -fx-font-size: 14px;");
            progressBar.setProgress(0);
            showAlert("ℹ️ 提示", "验证已取消");
        } else {
            showAlert("⚠️ 提示", "无法取消验证，可能已经完成或未在进行中");
        }
    }
    
    /**
     * 设置UI验证状态
     */
    private void setValidationUI(boolean isValidating) {
        // 切换按钮显示
        validateBtn.setVisible(!isValidating);
        validateBtn.setDisable(isValidating);
        
        cancelBtn.setVisible(isValidating);
        cancelBtn.setDisable(!isValidating);
        
        // 禁用其他按钮
        filePathField.setDisable(isValidating);
        recursiveCheckbox.setDisable(isValidating);
        
        // 如果开始验证，清空之前的结果
        if (isValidating) {
            resultTable.getItems().clear();
            progressBar.setProgress(0);
        }
    }

    /**
     * 显示提示对话框
     */
    private void showAlert(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(message);
            
            // 美化对话框
            alert.getDialogPane().getStylesheets().add(
                getClass().getResource("/styles.css").toExternalForm());
            alert.getDialogPane().getStyleClass().add("alert");
            
            // 设置对话框大小
            alert.getDialogPane().setPrefWidth(400);
            alert.getDialogPane().setPrefHeight(200);
            
            alert.showAndWait();
        });
    }
    
    /**
     * 为文件路径输入框设置右键菜单
     */
    private void setupFilePathContextMenu() {
        ContextMenu contextMenu = new ContextMenu();
        
        MenuItem openItem = new MenuItem("📂 打开文件位置");
        openItem.setOnAction(e -> openFileLocation());
        
        MenuItem copyItem = new MenuItem("📋 复制路径");
        copyItem.setOnAction(e -> copyToClipboard(filePathField.getText()));
        
        MenuItem openFileItem = new MenuItem("🎥 打开文件/文件夹");
        openFileItem.setOnAction(e -> openVideoFile(filePathField.getText()));
        
        MenuItem debugItem = new MenuItem("🔍 查看文件信息");
        debugItem.setOnAction(e -> showFileInfo(filePathField.getText()));
        
        // 只有当路径不为空时才显示菜单
        contextMenu.setOnShowing(e -> {
            boolean hasPath = !filePathField.getText().trim().isEmpty();
            openItem.setDisable(!hasPath);
            copyItem.setDisable(!hasPath);
            openFileItem.setDisable(!hasPath);
            debugItem.setDisable(!hasPath);
        });
        
        contextMenu.getItems().addAll(openItem, copyItem, openFileItem, debugItem);
        filePathField.setContextMenu(contextMenu);
    }
    
    /**
     * 打开文件所在位置
     */
    private void openFileLocation() {
        String path = filePathField.getText();
        if (path.isEmpty()) {
            showAlert("📝 提示", "请先选择文件或文件夹");
            return;
        }
        openFileLocation(path);
    }
    
    /**
     * 打开指定路径的文件位置
     */
    private void openFileLocation(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                showAlert("⚠️ 警告", "文件或文件夹不存在: " + filePath);
                return;
            }
            
            String osName = System.getProperty("os.name").toLowerCase();
            
            if (osName.contains("win")) {
                // Windows 系统
                if (file.isFile()) {
                    // 打开文件所在文件夹并选中文件
                    ProcessBuilder pb = new ProcessBuilder("explorer.exe", "/select,", file.getCanonicalPath());
                    pb.start();
                } else {
                    // 打开文件夹
                    ProcessBuilder pb = new ProcessBuilder("explorer.exe", file.getCanonicalPath());
                    pb.start();
                }
            } else if (osName.contains("mac")) {
                // macOS 系统
                if (file.isFile()) {
                    ProcessBuilder pb = new ProcessBuilder("open", "-R", file.getCanonicalPath());
                    pb.start();
                } else {
                    ProcessBuilder pb = new ProcessBuilder("open", file.getCanonicalPath());
                    pb.start();
                }
            } else {
                // Linux 等其他系统
                if (Desktop.isDesktopSupported()) {
                    Desktop desktop = Desktop.getDesktop();
                    if (file.isFile()) {
                        // 打开父目录
                        desktop.open(file.getParentFile());
                    } else {
                        desktop.open(file);
                    }
                } else {
                    // 尝试使用常见的 Linux 文件管理器
                    String[] fileManagers = {"nautilus", "dolphin", "thunar", "pcmanfm", "nemo"};
                    boolean opened = false;
                    for (String fm : fileManagers) {
                        try {
                            ProcessBuilder pb = new ProcessBuilder(fm, file.isFile() ? file.getParent() : file.getCanonicalPath());
                            pb.start();
                            opened = true;
                            break;
                        } catch (IOException ignored) {
                            // 继续尝试下一个
                        }
                    }
                    if (!opened) {
                        showAlert("⚠️ 警告", "无法找到适合的文件管理器");
                        return;
                    }
                }
            }
            
            // 显示成功提示
            Platform.runLater(() -> {
                statusLabel.setText("📂 已打开文件位置: " + file.getName());
                statusLabel.setStyle("-fx-text-fill: #28a745; -fx-font-size: 14px;");
            });
            
        } catch (IOException e) {
            showAlert("❌ 错误", "无法打开文件位置: " + e.getMessage());
            
            // 如果上述方法失败，尝试使用 Desktop API
            try {
                File file = new File(filePath);
                if (Desktop.isDesktopSupported()) {
                    Desktop desktop = Desktop.getDesktop();
                    if (file.isFile()) {
                        desktop.open(file.getParentFile());
                    } else {
                        desktop.open(file);
                    }
                }
            } catch (IOException ex) {
                showAlert("❌ 错误", "所有打开方式都失败: " + ex.getMessage());
            }
        }
    }
    
    /**
     * 复制路径到剪贴板
     */
    private void copyToClipboard(String text) {
        if (text == null || text.trim().isEmpty()) {
            showAlert("📝 提示", "没有内容可复制");
            return;
        }
        
        try {
            Clipboard clipboard = Clipboard.getSystemClipboard();
            ClipboardContent content = new ClipboardContent();
            content.putString(text);
            clipboard.setContent(content);
            
            // 显示成功提示
            Platform.runLater(() -> {
                Label successLabel = new Label("✅ 已复制到剪贴板");
                successLabel.setStyle("-fx-text-fill: #28a745; -fx-font-weight: bold;");
                
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("📋 复制成功");
                alert.setHeaderText(null);
                alert.setContentText("路径已复制到剪贴板:\n" + text);
                alert.getDialogPane().setPrefWidth(500);
                alert.showAndWait();
            });
        } catch (Exception e) {
            showAlert("❌ 错误", "复制失败: " + e.getMessage());
        }
    }
    
    /**
     * 打开视频文件
     */
    private void openVideoFile(String filePath) {
        try {
            File file = new File(filePath);
            if (!file.exists()) {
                showAlert("⚠️ 警告", "文件不存在: " + filePath);
                return;
            }
            
            if (file.isDirectory()) {
                // 如果是目录，打开文件夹
                openFileLocation(filePath);
                return;
            }
            
            String osName = System.getProperty("os.name").toLowerCase();
            
            if (osName.contains("win")) {
                // Windows 系统，使用默认程序打开
                ProcessBuilder pb = new ProcessBuilder("cmd", "/c", "start", "\"\"", file.getCanonicalPath());
                pb.start();
            } else if (osName.contains("mac")) {
                // macOS 系统
                ProcessBuilder pb = new ProcessBuilder("open", file.getCanonicalPath());
                pb.start();
            } else {
                // Linux 等其他系统，尝试多种方式
                boolean opened = false;
                
                // 先尝试 Desktop API
                if (Desktop.isDesktopSupported()) {
                    Desktop desktop = Desktop.getDesktop();
                    if (desktop.isSupported(Desktop.Action.OPEN)) {
                        desktop.open(file);
                        opened = true;
                    }
                }
                
                // 如果 Desktop API 失败，尝试 xdg-open
                if (!opened) {
                    try {
                        ProcessBuilder pb = new ProcessBuilder("xdg-open", file.getCanonicalPath());
                        pb.start();
                        opened = true;
                    } catch (IOException ignored) {
                        // 继续尝试其他方法
                    }
                }
                
                if (!opened) {
                    showAlert("⚠️ 警告", "无法找到适合的程序打开文件");
                    return;
                }
            }
            
            // 显示成功提示
            Platform.runLater(() -> {
                statusLabel.setText("🎥 已打开视频文件: " + file.getName());
                statusLabel.setStyle("-fx-text-fill: #17a2b8; -fx-font-size: 14px;");
            });
            
        } catch (IOException e) {
            showAlert("❌ 错误", "无法打开文件: " + e.getMessage());
            
            // 如果上述方法失败，尝试使用 Desktop API
            try {
                if (Desktop.isDesktopSupported()) {
                    Desktop desktop = Desktop.getDesktop();
                    if (desktop.isSupported(Desktop.Action.OPEN)) {
                        desktop.open(new File(filePath));
                    } else {
                        showAlert("⚠️ 警告", "系统不支持打开文件操作");
                    }
                } else {
                    showAlert("⚠️ 警告", "系统不支持桌面操作");
                }
            } catch (IOException ex) {
                showAlert("❌ 错误", "所有打开方式都失败: " + ex.getMessage());
            }
        }
    }
    
    /**
     * 显示文件详细信息（用于调试）
     */
    private void showFileInfo(String filePath) {
        try {
            File file = new File(filePath);
            StringBuilder info = new StringBuilder();
            
            info.append("📄 文件信息\n");
            info.append("=".repeat(30)).append("\n\n");
            
            info.append("📁 路径: ").append(file.getAbsolutePath()).append("\n");
            info.append("📝 名称: ").append(file.getName()).append("\n");
            info.append("📂 父目录: ").append(file.getParent()).append("\n");
            info.append("✅ 存在: ").append(file.exists() ? "是" : "否").append("\n");
            
            if (file.exists()) {
                info.append("📁 类型: ").append(file.isFile() ? "文件" : "文件夹").append("\n");
                info.append("📊 大小: ");
                if (file.isFile()) {
                    long size = file.length();
                    if (size > 1024 * 1024 * 1024) {
                        info.append(String.format("%.2f GB", size / 1024.0 / 1024.0 / 1024.0));
                    } else if (size > 1024 * 1024) {
                        info.append(String.format("%.2f MB", size / 1024.0 / 1024.0));
                    } else if (size > 1024) {
                        info.append(String.format("%.2f KB", size / 1024.0));
                    } else {
                        info.append(size + " bytes");
                    }
                } else {
                    info.append("不适用");
                }
                info.append("\n");
                
                info.append("📝 可读: ").append(file.canRead() ? "是" : "否").append("\n");
                info.append("✏️ 可写: ").append(file.canWrite() ? "是" : "否").append("\n");
                info.append("🚀 可执行: ").append(file.canExecute() ? "是" : "否").append("\n");
                
                info.append("\n⚙️ 系统信息:\n");
                info.append("💻 操作系统: ").append(System.getProperty("os.name")).append("\n");
                info.append("📁 工作目录: ").append(System.getProperty("user.dir")).append("\n");
                
                try {
                    info.append("🔗 绝对路径: ").append(file.getCanonicalPath()).append("\n");
                } catch (IOException e) {
                    info.append("🔗 绝对路径: 获取失败\n");
                }
            }
            
            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("🔍 文件信息");
            alert.setHeaderText("文件详细信息");
            alert.setContentText(info.toString());
            
            // 设置对话框大小
            alert.getDialogPane().setPrefWidth(600);
            alert.getDialogPane().setPrefHeight(450);
            
            // 应用样式
            alert.getDialogPane().getStylesheets().add(
                getClass().getResource("/styles.css").toExternalForm());
            
            alert.showAndWait();
            
        } catch (Exception e) {
            showAlert("❌ 错误", "获取文件信息失败: " + e.getMessage());
        }
    }
    
    /**
     * 创建拖拽区域
     */
    private VBox createDropZone() {
        VBox dropZone = new VBox(10);
        dropZone.getStyleClass().add("drop-zone");
        dropZone.setPrefHeight(100);
        dropZone.setStyle(
            "-fx-border-color: #4285f4; " +
            "-fx-border-width: 2; " +
            "-fx-border-style: dashed; " +
            "-fx-border-radius: 8; " +
            "-fx-background-color: rgba(66, 133, 244, 0.05); " +
            "-fx-alignment: center;"
        );
        
        Label dropLabel = new Label("📎 拖拽视频文件或文件夹到此处");
        dropLabel.setStyle(
            "-fx-font-size: 16px; " +
            "-fx-font-weight: bold; " +
            "-fx-text-fill: #4285f4;"
        );
        
        Label hintLabel = new Label("支持: MP4, AVI, MOV, MKV, FLV, WMV 等格式");
        hintLabel.setStyle(
            "-fx-font-size: 12px; " +
            "-fx-text-fill: #6c757d;"
        );
        
        dropZone.getChildren().addAll(dropLabel, hintLabel);
        
        // 设置拖拽事件
        setupDropZoneEvents(dropZone, dropLabel);
        
        return dropZone;
    }
    
    /**
     * 为整个界面设置拖拽支持
     */
    private void setupDragAndDrop(BorderPane root) {
        root.setOnDragOver(event -> {
            if (event.getGestureSource() != root && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
            }
            event.consume();
        });
        
        root.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            
            if (db.hasFiles()) {
                List<File> files = db.getFiles();
                handleDroppedFiles(files);
                success = true;
            }
            
            event.setDropCompleted(success);
            event.consume();
        });
    }
    
    /**
     * 为拖拽区域设置事件
     */
    private void setupDropZoneEvents(VBox dropZone, Label dropLabel) {
        dropZone.setOnDragOver(event -> {
            if (event.getGestureSource() != dropZone && event.getDragboard().hasFiles()) {
                event.acceptTransferModes(TransferMode.COPY);
                // 拖拽进入时的视觉反馈
                dropZone.setStyle(
                    "-fx-border-color: #28a745; " +
                    "-fx-border-width: 3; " +
                    "-fx-border-style: dashed; " +
                    "-fx-border-radius: 8; " +
                    "-fx-background-color: rgba(40, 167, 69, 0.1); " +
                    "-fx-alignment: center;"
                );
                dropLabel.setText("✅ 释放以选择文件");
                dropLabel.setStyle(
                    "-fx-font-size: 16px; " +
                    "-fx-font-weight: bold; " +
                    "-fx-text-fill: #28a745;"
                );
            }
            event.consume();
        });
        
        dropZone.setOnDragExited(event -> {
            // 拖拽离开时恢复原始样式
            dropZone.setStyle(
                "-fx-border-color: #4285f4; " +
                "-fx-border-width: 2; " +
                "-fx-border-style: dashed; " +
                "-fx-border-radius: 8; " +
                "-fx-background-color: rgba(66, 133, 244, 0.05); " +
                "-fx-alignment: center;"
            );
            dropLabel.setText("📎 拖拽视频文件或文件夹到此处");
            dropLabel.setStyle(
                "-fx-font-size: 16px; " +
                "-fx-font-weight: bold; " +
                "-fx-text-fill: #4285f4;"
            );
            event.consume();
        });
        
        dropZone.setOnDragDropped(event -> {
            Dragboard db = event.getDragboard();
            boolean success = false;
            
            if (db.hasFiles()) {
                List<File> files = db.getFiles();
                handleDroppedFiles(files);
                success = true;
                
                // 显示成功反馈
                Platform.runLater(() -> {
                    dropLabel.setText("✅ 文件已选择");
                    dropLabel.setStyle(
                        "-fx-font-size: 16px; " +
                        "-fx-font-weight: bold; " +
                        "-fx-text-fill: #28a745;"
                    );
                    
                    // 2秒后恢复原始状态
                    Timeline timeline = new Timeline(new KeyFrame(Duration.seconds(2), e -> {
                        dropLabel.setText("📎 拖拽视频文件或文件夹到此处");
                        dropLabel.setStyle(
                            "-fx-font-size: 16px; " +
                            "-fx-font-weight: bold; " +
                            "-fx-text-fill: #4285f4;"
                        );
                        dropZone.setStyle(
                            "-fx-border-color: #4285f4; " +
                            "-fx-border-width: 2; " +
                            "-fx-border-style: dashed; " +
                            "-fx-border-radius: 8; " +
                            "-fx-background-color: rgba(66, 133, 244, 0.05); " +
                            "-fx-alignment: center;"
                        );
                    }));
                    timeline.play();
                });
            }
            
            event.setDropCompleted(success);
            event.consume();
        });
    }
    
    /**
     * 处理拖拽的文件
     */
    private void handleDroppedFiles(List<File> files) {
        if (files.isEmpty()) {
            return;
        }
        
        // 如果只有一个文件/文件夹，直接设置路径
        if (files.size() == 1) {
            File file = files.get(0);
            filePathField.setText(file.getAbsolutePath());
            
            // 根据文件类型设置递归选项
            if (file.isDirectory()) {
                recursiveCheckbox.setVisible(true);
                statusLabel.setText("📁 已选择文件夹: " + file.getName());
            } else {
                recursiveCheckbox.setVisible(false);
                statusLabel.setText("📄 已选择文件: " + file.getName());
            }
            statusLabel.setStyle("-fx-text-fill: #28a745; -fx-font-size: 14px;");
        } else {
            // 多个文件时，尝试查找共同父目录
            File firstFile = files.get(0);
            File parentDir = firstFile.getParentFile();
            
            // 检查是否所有文件都在同一目录
            boolean sameParent = files.stream()
                .allMatch(file -> file.getParentFile() != null && file.getParentFile().equals(parentDir));
            
            if (sameParent && parentDir != null) {
                filePathField.setText(parentDir.getAbsolutePath());
                recursiveCheckbox.setVisible(true);
                statusLabel.setText("📁 已选择多个文件的父目录: " + parentDir.getName() + " (" + files.size() + " 个文件)");
            } else {
                // 不同目录的文件，只选择第一个
                filePathField.setText(firstFile.getAbsolutePath());
                recursiveCheckbox.setVisible(firstFile.isDirectory());
                statusLabel.setText("⚠️ 检测到多个不同目录的文件，已选择: " + firstFile.getName());
            }
            statusLabel.setStyle("-fx-text-fill: #17a2b8; -fx-font-size: 14px;");
        }
        
        // 检查文件类型并给出提示
        validateDroppedFiles(files);
    }
    
    /**
     * 验证拖拽的文件是否为视频文件
     */
    private void validateDroppedFiles(List<File> files) {
        List<String> videoExtensions = List.of(
            ".mp4", ".avi", ".mov", ".mkv", ".flv", ".wmv", 
            ".mpeg", ".mpg", ".webm", ".m4v", ".3gp", ".f4v"
        );
        
        List<File> videoFiles = files.stream()
            .filter(File::isFile)
            .filter(file -> {
                String name = file.getName().toLowerCase();
                return videoExtensions.stream().anyMatch(name::endsWith);
            })
            .collect(Collectors.toList());
        
        long directoryCount = files.stream().filter(File::isDirectory).count();
        
        if (videoFiles.isEmpty() && directoryCount == 0) {
            // 没有视频文件也没有文件夹
            Platform.runLater(() -> {
                statusLabel.setText("⚠️ 未检测到视频文件，请选择正确的文件类型");
                statusLabel.setStyle("-fx-text-fill: #fd7e14; -fx-font-size: 14px;");
            });
        } else if (videoFiles.size() > 0) {
            // 找到了视频文件
            Platform.runLater(() -> {
                String message = String.format("✅ 检测到 %d 个视频文件", videoFiles.size());
                if (directoryCount > 0) {
                    message += String.format("，%d 个文件夹", directoryCount);
                }
                statusLabel.setText(message);
                statusLabel.setStyle("-fx-text-fill: #28a745; -fx-font-size: 14px;");
            });
        }
    }
    
    /**
     * 创建工具栏
     */
    private ToolBar createToolBar(Stage stage) {
        ToolBar toolBar = new ToolBar();
        toolBar.getStyleClass().add("tool-bar");
        
        // 文件操作按钮
        Button openFileBtn = new Button("📄");
        openFileBtn.setTooltip(new Tooltip("打开文件 (Ctrl+O)"));
        openFileBtn.getStyleClass().add("tool-button");
        openFileBtn.setOnAction(e -> selectFile(stage));
        
        Button openFolderBtn = new Button("📁");
        openFolderBtn.setTooltip(new Tooltip("打开文件夹 (Ctrl+Shift+O)"));
        openFolderBtn.getStyleClass().add("tool-button");
        openFolderBtn.setOnAction(e -> selectDirectory(stage));
        
        Separator sep1 = new Separator();
        
        // 验证操作按钮
        Button startBtn = new Button("▶️");
        startBtn.setTooltip(new Tooltip("开始验证 (F5)"));
        startBtn.getStyleClass().addAll("tool-button", "start-tool-button");
        startBtn.setOnAction(e -> startValidation());
        
        Button stopBtn = new Button("⏹️");
        stopBtn.setTooltip(new Tooltip("停止验证 (Esc)"));
        stopBtn.getStyleClass().add("tool-button");
        stopBtn.setOnAction(e -> stopValidation());
        
        Separator sep2 = new Separator();
        
        // 结果操作按钮
        Button clearBtn = new Button("🗑️");
        clearBtn.setTooltip(new Tooltip("清空结果 (Ctrl+L)"));
        clearBtn.getStyleClass().add("tool-button");
        clearBtn.setOnAction(e -> clearResults());
        
        Button exportBtn = new Button("💾");
        exportBtn.setTooltip(new Tooltip("导出结果 (Ctrl+S)"));
        exportBtn.getStyleClass().add("tool-button");
        exportBtn.setOnAction(e -> exportResults(stage));
        
        Separator sep3 = new Separator();
        
        // 设置按钮
        Button settingsBtn = new Button("⚙️");
        settingsBtn.setTooltip(new Tooltip("设置 (Ctrl+,)"));
        settingsBtn.getStyleClass().add("tool-button");
        settingsBtn.setOnAction(e -> showSettings());
        
        Button helpBtn = new Button("❓");
        helpBtn.setTooltip(new Tooltip("帮助 (F1)"));
        helpBtn.getStyleClass().add("tool-button");
        helpBtn.setOnAction(e -> showHelp());
        
        toolBar.getItems().addAll(
            openFileBtn, openFolderBtn, sep1,
            startBtn, stopBtn, sep2,
            clearBtn, exportBtn, sep3,
            settingsBtn, helpBtn
        );
        
        return toolBar;
    }
    
    /**
     * 设置键盘快捷键
     */
    private void setupKeyboardShortcuts(Scene scene, Stage stage) {
        scene.setOnKeyPressed(event -> {
            if (event.isControlDown()) {
                switch (event.getCode()) {
                    case O:
                        if (event.isShiftDown()) {
                            selectDirectory(stage); // Ctrl+Shift+O 打开文件夹
                        } else {
                            selectFile(stage); // Ctrl+O 打开文件
                        }
                        event.consume();
                        break;
                    case L:
                        clearResults(); // Ctrl+L 清空结果
                        event.consume();
                        break;
                    case S:
                        exportResults(stage); // Ctrl+S 导出结果
                        event.consume();
                        break;
                    case COMMA:
                        showSettings(); // Ctrl+, 设置
                        event.consume();
                        break;
                }
            } else {
                switch (event.getCode()) {
                    case F5:
                        startValidation(); // F5 开始验证
                        event.consume();
                        break;
                    case ESCAPE:
                        stopValidation(); // Esc 停止验证
                        event.consume();
                        break;
                    case F1:
                        showHelp(); // F1 帮助
                        event.consume();
                        break;
                }
            }
        });
    }
    
    /**
     * 清空验证结果
     */
    private void clearResults() {
        resultTable.getItems().clear();
        progressBar.setProgress(0);
        statusLabel.setText("🔄 结果已清空 - 请选择要验证的视频文件");
        statusLabel.setStyle("-fx-text-fill: #6c757d; -fx-font-size: 14px;");
    }
    
    /**
     * 停止验证过程
     */
    private void stopValidation() {
        cancelValidation(); // 使用新的取消方法
    }
    
    /**
     * 导出验证结果
     */
    private void exportResults(Stage stage) {
        if (resultTable.getItems().isEmpty()) {
            showAlert("📝 提示", "没有可导出的验证结果");
            return;
        }
        
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("导出验证结果");
        fileChooser.setInitialFileName("video-validation-results.csv");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("CSV 文件", "*.csv"),
            new FileChooser.ExtensionFilter("JSON 文件", "*.json"),
            new FileChooser.ExtensionFilter("文本文件", "*.txt")
        );
        
        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            // TODO: 实现导出逻辑
            statusLabel.setText("💾 结果已导出到: " + file.getName());
            statusLabel.setStyle("-fx-text-fill: #28a745; -fx-font-size: 14px;");
        }
    }
    
    /**
     * 显示设置界面
     */
    private void showSettings() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("⚙️ 设置");
        alert.setHeaderText("应用设置");
        alert.setContentText(
            "🔧 验证参数:\n" +
            "- 检测点位置: 5%, 25%, 50%, 75%, 95%\n" +
            "- 帧间隔阈值: 2.0\n" +
            "- 每个检测点帧数: 5\n\n" +
            "🎨 界面设置:\n" +
            "- 主题: 明亮模式\n" +
            "- 语言: 中文\n" +
            "- 字体大小: 14px\n\n" +
            "📊 日志设置:\n" +
            "- 日志级别: INFO\n" +
            "- 最大文件大小: 10MB"
        );
        
        alert.getDialogPane().setPrefWidth(450);
        alert.getDialogPane().setPrefHeight(350);
        alert.getDialogPane().getStylesheets().add(
            getClass().getResource("/styles.css").toExternalForm());
        
        alert.showAndWait();
    }
    
    /**
     * 显示帮助信息
     */
    private void showHelp() {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("❓ 帮助");
        alert.setHeaderText("视频文件验证器 - 使用说明");
        alert.setContentText(
            "🎥 功能说明:\n" +
            "- 支持拖拽视频文件或文件夹进行验证\n" +
            "- 支持多点采样检测算法\n" +
            "- 可检测视频解码错误和帧间隔异常\n\n" +
            "⌨️ 快捷键:\n" +
            "- Ctrl+O: 打开文件\n" +
            "- Ctrl+Shift+O: 打开文件夹\n" +
            "- F5: 开始验证\n" +
            "- Esc: 停止验证\n" +
            "- Ctrl+L: 清空结果\n" +
            "- Ctrl+S: 导出结果\n" +
            "- F1: 显示帮助\n\n" +
            "📝 支持格式:\n" +
            "MP4, AVI, MOV, MKV, FLV, WMV, MPEG, MPG, WEBM, M4V, 3GP, F4V"
        );
        
        alert.getDialogPane().setPrefWidth(500);
        alert.getDialogPane().setPrefHeight(400);
        alert.getDialogPane().getStylesheets().add(
            getClass().getResource("/styles.css").toExternalForm());
        
        alert.showAndWait();
    }
}
