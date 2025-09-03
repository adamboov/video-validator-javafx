package com.example.video.validator.gui;

import com.example.video.validator.VideoValidator;
import com.example.video.validator.model.ValidationResult;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.stage.DirectoryChooser;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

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
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private TextField filePathField;
    private TableView<ValidationResult> resultTable;
    private ProgressBar progressBar;
    private Label statusLabel;
    private CheckBox recursiveCheckbox;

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
        
        // 顶部：文件选择区域
        VBox topPanel = createTopPanel(primaryStage);
        root.setTop(topPanel);
        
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
        
        primaryStage.setScene(scene);
        primaryStage.centerOnScreen();
        primaryStage.show();
        
        // 关闭时清理资源
        primaryStage.setOnCloseRequest(e -> {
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

        // 文件路径显示
        filePathField = new TextField();
        filePathField.setPromptText("📁 请选择视频文件或文件夹...");
        filePathField.setEditable(false);
        filePathField.setPrefWidth(Double.MAX_VALUE);
        filePathField.setStyle("-fx-font-size: 13px;");
        
        // 为文件路径字段添加右键菜单
        setupFilePathContextMenu();
        
        // 添加双击打开功能
        filePathField.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                openFileLocation();
            }
        });

        // 按钮区域
        HBox buttonBox = new HBox(15);
        buttonBox.getStyleClass().add("button-box");
        
        Button selectFileBtn = new Button("📄 选择文件");
        selectFileBtn.setOnAction(e -> selectFile(stage));
        selectFileBtn.getStyleClass().add("action-button");
        
        Button selectDirBtn = new Button("📁 选择文件夹");
        selectDirBtn.setOnAction(e -> selectDirectory(stage));
        selectDirBtn.getStyleClass().add("action-button");
        
        recursiveCheckbox = new CheckBox("🔄 递归检查子目录");
        recursiveCheckbox.setSelected(false);
        recursiveCheckbox.setStyle("-fx-font-size: 13px;");
        
        Button validateBtn = new Button("🚀 开始验证");
        validateBtn.setOnAction(e -> startValidation());
        validateBtn.getStyleClass().add("start-button");

        buttonBox.getChildren().addAll(selectFileBtn, selectDirBtn, recursiveCheckbox, validateBtn);
        
        VBox mainVBox = new VBox(10);
        mainVBox.getStyleClass().add("main-vbox");
        mainVBox.getChildren().addAll(titleLabel, filePathField, buttonBox);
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
        
        // 问题描述列
        TableColumn<ValidationResult, String> issueColumn = new TableColumn<>("📝 问题描述");
        issueColumn.setCellValueFactory(new PropertyValueFactory<>("errorMessage"));
        issueColumn.setPrefWidth(200);
        
        table.getColumns().addAll(pathColumn, statusColumn, formatColumn, resolutionColumn, issueColumn);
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
     * 开始验证过程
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
        
        // 清空之前的结果
        resultTable.getItems().clear();
        progressBar.setProgress(0);
        statusLabel.setText("🚀 准备开始验证...");
        statusLabel.setStyle("-fx-text-fill: #007bff; -fx-font-size: 14px;");
        
        // 在后台线程执行验证，避免UI卡顿
        executor.submit(() -> {
            try {
                List<Path> videoPaths;
                if (target.isFile()) {
                    // 单个文件
                    videoPaths = List.of(target.toPath());
                    Platform.runLater(() -> {
                        statusLabel.setText("📄 单个文件模式 - 开始验证...");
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
                    });
                    return;
                }
                
                Platform.runLater(() -> {
                    statusLabel.setText(String.format("📅 找到 %d 个视频文件，开始验证...", videoPaths.size()));
                    statusLabel.setStyle("-fx-text-fill: #20c997; -fx-font-size: 14px;");
                });
                
                ObservableList<ValidationResult> results = FXCollections.observableArrayList();
                
                // 逐个验证视频文件
                for (int i = 0; i < videoPaths.size(); i++) {
                    Path videoPath = videoPaths.get(i);
                    int currentIndex = i + 1;
                    double progress = (double) currentIndex / videoPaths.size();
                    
                    // 更新进度
                    Platform.runLater(() -> {
                        statusLabel.setText(String.format("🔍 正在验证 (%d/%d): %s", 
                            currentIndex, videoPaths.size(), videoPath.getFileName()));
                        statusLabel.setStyle("-fx-text-fill: #6610f2; -fx-font-size: 14px;");
                        progressBar.setProgress(progress);
                    });
                    
                    // 执行验证
                    ValidationResult result = validator.validateVideo(videoPath);
                    results.add(result);
                    
                    // 更新表格
                    Platform.runLater(() -> resultTable.setItems(results));
                }
                
                // 完成后更新状态
                Platform.runLater(() -> {
                    long validCount = results.stream().filter(ValidationResult::isValid).count();
                    long invalidCount = results.size() - validCount;
                    
                    String completionMessage;
                    String style;
                    if (invalidCount == 0) {
                        completionMessage = String.format(
                            "✅ 验证完成！所有 %d 个文件都是完好的", validCount);
                        style = "-fx-text-fill: #28a745; -fx-font-size: 14px; -fx-font-weight: bold;";
                    } else if (validCount == 0) {
                        completionMessage = String.format(
                            "❌ 验证完成！所有 %d 个文件都存在问题", invalidCount);
                        style = "-fx-text-fill: #dc3545; -fx-font-size: 14px; -fx-font-weight: bold;";
                    } else {
                        completionMessage = String.format(
                            "📋 验证完成！总数: %d, 完好: %d, 有问题: %d",
                            results.size(), validCount, invalidCount);
                        style = "-fx-text-fill: #ffc107; -fx-font-size: 14px; -fx-font-weight: bold;";
                    }
                    
                    statusLabel.setText(completionMessage);
                    statusLabel.setStyle(style);
                    progressBar.setProgress(1.0);
                });
                
            } catch (Exception e) {
                Platform.runLater(() -> {
                    statusLabel.setText("❌ 验证过程出现错误！");
                    statusLabel.setStyle("-fx-text-fill: #dc3545; -fx-font-size: 14px; -fx-font-weight: bold;");
                    showAlert("❌ 错误", "验证过程中发生错误: " + e.getMessage());
                });
            }
        });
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
}
