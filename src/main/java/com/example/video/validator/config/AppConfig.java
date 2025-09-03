package com.example.video.validator.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.*;

/**
 * 应用程序配置管理类
 * 统一管理各种配置项，避免硬编码
 */
public class AppConfig {
    private static final String CONFIG_FILE = "/application.properties";
    private static Properties properties;
    private static AppConfig instance;
    
    // 视频文件扩展名常量
    public static final Set<String> VIDEO_EXTENSIONS = Set.of(
        ".mp4", ".avi", ".mov", ".mkv", ".flv", ".wmv",
        ".mpeg", ".mpg", ".webm", ".m4v", ".rmvb", ".3gp", ".f4v"
    );
    
    // 验证配置常量
    public static final double[] DEFAULT_CHECK_POINTS = {0.05, 0.25, 0.5, 0.75, 0.95};
    public static final double DEFAULT_FRAME_INTERVAL_THRESHOLD = 2.0;
    public static final int DEFAULT_FRAMES_PER_CHECKPOINT = 5;
    
    // GUI配置常量
    public static final int DEFAULT_WINDOW_WIDTH = 1200;
    public static final int DEFAULT_WINDOW_HEIGHT = 800;
    public static final int DEFAULT_MIN_WIDTH = 1000;
    public static final int DEFAULT_MIN_HEIGHT = 700;
    
    // 性能配置常量
    public static final int DEFAULT_THREAD_POOL_SIZE = 4;
    public static final long DEFAULT_MAX_FILE_SIZE_MB = 10240; // 10GB
    
    static {
        loadProperties();
    }
    
    private AppConfig() {}
    
    public static AppConfig getInstance() {
        if (instance == null) {
            synchronized (AppConfig.class) {
                if (instance == null) {
                    instance = new AppConfig();
                }
            }
        }
        return instance;
    }
    
    private static void loadProperties() {
        properties = new Properties();
        try (InputStream stream = AppConfig.class.getResourceAsStream(CONFIG_FILE)) {
            if (stream != null) {
                properties.load(stream);
            }
        } catch (IOException e) {
            // 如果加载失败，使用默认值
            System.err.println("警告: 无法加载配置文件，将使用默认配置: " + e.getMessage());
        }
    }
    
    /**
     * 获取字符串配置项
     */
    public String getString(String key, String defaultValue) {
        return properties.getProperty(key, defaultValue);
    }
    
    /**
     * 获取整数配置项
     */
    public int getInt(String key, int defaultValue) {
        try {
            String value = properties.getProperty(key);
            return value != null ? Integer.parseInt(value.trim()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
    
    /**
     * 获取双精度浮点配置项
     */
    public double getDouble(String key, double defaultValue) {
        try {
            String value = properties.getProperty(key);
            return value != null ? Double.parseDouble(value.trim()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
    
    /**
     * 获取长整型配置项
     */
    public long getLong(String key, long defaultValue) {
        try {
            String value = properties.getProperty(key);
            return value != null ? Long.parseLong(value.trim()) : defaultValue;
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
    
    /**
     * 获取检查点配置
     */
    public double[] getCheckPoints() {
        String checkPointsStr = getString("validation.check_points", "");
        if (checkPointsStr.isEmpty()) {
            return DEFAULT_CHECK_POINTS;
        }
        
        try {
            String[] parts = checkPointsStr.split(",");
            double[] checkPoints = new double[parts.length];
            for (int i = 0; i < parts.length; i++) {
                checkPoints[i] = Double.parseDouble(parts[i].trim());
            }
            return checkPoints;
        } catch (Exception e) {
            return DEFAULT_CHECK_POINTS;
        }
    }
    
    /**
     * 获取支持的视频扩展名
     */
    public Set<String> getSupportedVideoExtensions() {
        String extensionsStr = getString("supported.video.extensions", "");
        if (extensionsStr.isEmpty()) {
            return VIDEO_EXTENSIONS;
        }
        
        try {
            Set<String> extensions = new HashSet<>();
            for (String ext : extensionsStr.split(",")) {
                String cleanExt = ext.trim().toLowerCase();
                if (!cleanExt.startsWith(".")) {
                    cleanExt = "." + cleanExt;
                }
                extensions.add(cleanExt);
            }
            return extensions.isEmpty() ? VIDEO_EXTENSIONS : extensions;
        } catch (Exception e) {
            return VIDEO_EXTENSIONS;
        }
    }
    
    /**
     * 检查文件是否为支持的视频格式
     */
    public static boolean isVideoFile(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return false;
        }
        
        String lowerFileName = fileName.toLowerCase();
        return VIDEO_EXTENSIONS.stream().anyMatch(lowerFileName::endsWith);
    }
    
    // 便捷的getter方法
    public String getAppName() {
        return getString("app.name", "Video Validator");
    }
    
    public String getAppVersion() {
        return getString("app.version", "1.0.0");
    }
    
    public String getAppDescription() {
        return getString("app.description", "视频文件验证工具");
    }
    
    public int getWindowWidth() {
        return getInt("gui.window.width", DEFAULT_WINDOW_WIDTH);
    }
    
    public int getWindowHeight() {
        return getInt("gui.window.height", DEFAULT_WINDOW_HEIGHT);
    }
    
    public int getMinWidth() {
        return getInt("gui.window.min_width", DEFAULT_MIN_WIDTH);
    }
    
    public int getMinHeight() {
        return getInt("gui.window.min_height", DEFAULT_MIN_HEIGHT);
    }
    
    public double getFrameIntervalThreshold() {
        return getDouble("validation.frame_interval_threshold", DEFAULT_FRAME_INTERVAL_THRESHOLD);
    }
    
    public int getFramesPerCheckpoint() {
        return getInt("validation.frames_per_checkpoint", DEFAULT_FRAMES_PER_CHECKPOINT);
    }
    
    public long getMaxFileSizeMB() {
        return getLong("validation.max_file_size_mb", DEFAULT_MAX_FILE_SIZE_MB);
    }
    
    public int getThreadPoolSize() {
        return getInt("performance.thread_pool_size", DEFAULT_THREAD_POOL_SIZE);
    }
}