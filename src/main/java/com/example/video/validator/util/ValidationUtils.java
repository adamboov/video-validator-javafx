package com.example.video.validator.util;

import com.example.video.validator.config.AppConfig;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 输入验证工具类
 * 统一处理各种输入验证逻辑
 */
public class ValidationUtils {
    
    /**
     * 验证文件路径是否有效
     */
    public static ValidationResult validateFilePath(String filePath) {
        if (filePath == null || filePath.trim().isEmpty()) {
            return ValidationResult.error("文件路径不能为空");
        }
        
        File file = new File(filePath.trim());
        if (!file.exists()) {
            return ValidationResult.error("文件或目录不存在: " + filePath);
        }
        
        if (!file.canRead()) {
            return ValidationResult.error("没有读取权限: " + filePath);
        }
        
        return ValidationResult.success();
    }
    
    /**
     * 验证是否为有效的视频文件
     */
    public static ValidationResult validateVideoFile(Path videoPath) {
        if (videoPath == null) {
            return ValidationResult.error("视频文件路径不能为空");
        }
        
        if (!Files.exists(videoPath)) {
            return ValidationResult.error("视频文件不存在: " + videoPath);
        }
        
        if (!Files.isRegularFile(videoPath)) {
            return ValidationResult.error("路径不是有效文件: " + videoPath);
        }
        
        if (!Files.isReadable(videoPath)) {
            return ValidationResult.error("无法读取视频文件: " + videoPath);
        }
        
        String fileName = videoPath.getFileName().toString();
        if (!AppConfig.isVideoFile(fileName)) {
            return ValidationResult.error("不支持的视频格式: " + fileName);
        }
        
        // 检查文件大小
        try {
            long fileSizeBytes = Files.size(videoPath);
            long maxSizeBytes = AppConfig.getInstance().getMaxFileSizeMB() * 1024 * 1024;
            if (fileSizeBytes > maxSizeBytes) {
                return ValidationResult.error(String.format(
                    "文件过大: %.2f GB (最大支持 %d GB)", 
                    fileSizeBytes / 1024.0 / 1024.0 / 1024.0,
                    AppConfig.getInstance().getMaxFileSizeMB() / 1024
                ));
            }
        } catch (Exception e) {
            return ValidationResult.error("无法获取文件大小: " + e.getMessage());
        }
        
        return ValidationResult.success();
    }
    
    /**
     * 验证目录路径是否有效
     */
    public static ValidationResult validateDirectoryPath(String dirPath) {
        if (dirPath == null || dirPath.trim().isEmpty()) {
            return ValidationResult.error("目录路径不能为空");
        }
        
        File dir = new File(dirPath.trim());
        if (!dir.exists()) {
            return ValidationResult.error("目录不存在: " + dirPath);
        }
        
        if (!dir.isDirectory()) {
            return ValidationResult.error("路径不是有效目录: " + dirPath);
        }
        
        if (!dir.canRead()) {
            return ValidationResult.error("没有读取目录权限: " + dirPath);
        }
        
        return ValidationResult.success();
    }
    
    /**
     * 验证线程池大小
     */
    public static ValidationResult validateThreadPoolSize(int size) {
        if (size <= 0) {
            return ValidationResult.error("线程池大小必须大于0");
        }
        
        if (size > Runtime.getRuntime().availableProcessors() * 4) {
            return ValidationResult.warning(
                "线程池大小过大，可能影响性能。建议不超过CPU核心数的4倍"
            );
        }
        
        return ValidationResult.success();
    }
    
    /**
     * 验证时间间隔
     */
    public static ValidationResult validateTimeInterval(double interval) {
        if (interval <= 0) {
            return ValidationResult.error("时间间隔必须大于0");
        }
        
        if (interval > 100) {
            return ValidationResult.warning("时间间隔过大，可能影响检测精度");
        }
        
        return ValidationResult.success();
    }
    
    /**
     * 清理文件路径（移除多余空格、统一分隔符）
     */
    public static String cleanFilePath(String path) {
        if (path == null) {
            return null;
        }
        
        return path.trim().replace('\\', '/');
    }
    
    /**
     * 检查文件名是否包含非法字符
     */
    public static boolean hasInvalidFileNameChars(String fileName) {
        if (fileName == null || fileName.trim().isEmpty()) {
            return true;
        }
        
        // Windows和Linux都不允许的字符
        String invalidChars = "<>:\"|?*";
        for (char c : invalidChars.toCharArray()) {
            if (fileName.indexOf(c) >= 0) {
                return true;
            }
        }
        
        // 检查控制字符
        for (char c : fileName.toCharArray()) {
            if (Character.isISOControl(c)) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * 验证结果类
     */
    public static class ValidationResult {
        private final boolean valid;
        private final String message;
        private final ValidationLevel level;
        
        private ValidationResult(boolean valid, String message, ValidationLevel level) {
            this.valid = valid;
            this.message = message;
            this.level = level;
        }
        
        public static ValidationResult success() {
            return new ValidationResult(true, "", ValidationLevel.SUCCESS);
        }
        
        public static ValidationResult error(String message) {
            return new ValidationResult(false, message, ValidationLevel.ERROR);
        }
        
        public static ValidationResult warning(String message) {
            return new ValidationResult(true, message, ValidationLevel.WARNING);
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public String getMessage() {
            return message;
        }
        
        public ValidationLevel getLevel() {
            return level;
        }
        
        public boolean hasMessage() {
            return message != null && !message.trim().isEmpty();
        }
    }
    
    /**
     * 验证级别
     */
    public enum ValidationLevel {
        SUCCESS, WARNING, ERROR
    }
}