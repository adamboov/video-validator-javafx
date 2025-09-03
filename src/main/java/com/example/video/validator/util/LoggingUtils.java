package com.example.video.validator.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 日志工具类
 * 提供统一的日志记录功能和日志管理
 */
public class LoggingUtils {
    private static final Logger logger = LoggerFactory.getLogger(LoggingUtils.class);
    private static final DateTimeFormatter LOG_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");
    
    /**
     * 记录验证开始
     */
    public static void logValidationStart(Path videoPath, String operation) {
        logger.info("🚀 开始{}: {}", operation, videoPath);
    }
    
    /**
     * 记录验证完成
     */
    public static void logValidationComplete(Path videoPath, String operation, boolean success, long durationMs) {
        if (success) {
            logger.info("✅ {}完成: {} (耗时: {}ms)", operation, videoPath, durationMs);
        } else {
            logger.warn("❌ {}失败: {} (耗时: {}ms)", operation, videoPath, durationMs);
        }
    }
    
    /**
     * 记录批量验证统计
     */
    public static void logBatchValidationStats(int totalFiles, int validFiles, int invalidFiles, long totalDurationMs) {
        logger.info("📊 批量验证统计: 总文件数={}, 有效={}, 无效={}, 总耗时={}ms", 
                   totalFiles, validFiles, invalidFiles, totalDurationMs);
    }
    
    /**
     * 记录系统信息
     */
    public static void logSystemInfo() {
        Runtime runtime = Runtime.getRuntime();
        long maxMemory = runtime.maxMemory();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        
        logger.info("💻 系统信息: OS={}, Java版本={}, 最大内存={}MB, 已用内存={}MB", 
                   System.getProperty("os.name"),
                   System.getProperty("java.version"),
                   maxMemory / 1024 / 1024,
                   usedMemory / 1024 / 1024);
    }
    
    /**
     * 记录性能监控信息
     */
    public static void logPerformanceInfo(String operation, long durationMs, long memoryUsedMB) {
        if (durationMs > 5000) { // 超过5秒记录警告
            logger.warn("⚠️ 性能警告: {} 耗时较长 {}ms, 内存使用 {}MB", operation, durationMs, memoryUsedMB);
        } else {
            logger.debug("📈 性能信息: {} 耗时 {}ms, 内存使用 {}MB", operation, durationMs, memoryUsedMB);
        }
    }
    
    /**
     * 记录文件操作
     */
    public static void logFileOperation(String operation, Path filePath, boolean success, String details) {
        if (success) {
            logger.debug("📁 文件操作成功: {} - {}, 详情: {}", operation, filePath, details);
        } else {
            logger.error("📁 文件操作失败: {} - {}, 详情: {}", operation, filePath, details);
        }
    }
    
    /**
     * 记录用户操作
     */
    public static void logUserAction(String action, String details) {
        logger.info("👤 用户操作: {} - {}", action, details);
    }
    
    /**
     * 安全记录异常（避免敏感信息泄露）
     */
    public static void logSafeException(Logger targetLogger, String operation, Exception e, Path filePath) {
        String safeMessage = sanitizeErrorMessage(e.getMessage());
        String fileName = filePath != null ? filePath.getFileName().toString() : "未知文件";
        
        targetLogger.error("❌ {}操作异常: 文件={}, 错误类型={}, 消息={}", 
                          operation, fileName, e.getClass().getSimpleName(), safeMessage);
        
        // 详细堆栈信息只在DEBUG级别记录
        targetLogger.debug("详细异常信息:", e);
    }
    
    /**
     * 清理错误消息，移除可能的敏感信息
     */
    private static String sanitizeErrorMessage(String message) {
        if (message == null) {
            return "无错误消息";
        }
        
        // 移除可能包含敏感路径信息的部分
        String sanitized = message.replaceAll("C:\\\\[^\\s]+", "[用户路径]")
                                 .replaceAll("/home/[^/\\s]+", "[用户路径]")
                                 .replaceAll("/Users/[^/\\s]+", "[用户路径]");
        
        // 限制消息长度
        if (sanitized.length() > 200) {
            sanitized = sanitized.substring(0, 200) + "...";
        }
        
        return sanitized;
    }
    
    /**
     * 创建操作日志文件（用于重要操作记录）
     */
    public static void createOperationLog(String operation, String details) {
        try {
            Path logDir = Paths.get("logs");
            if (!Files.exists(logDir)) {
                Files.createDirectories(logDir);
            }
            
            Path logFile = logDir.resolve("operations.log");
            String logEntry = String.format("[%s] %s: %s%n", 
                                           LocalDateTime.now().format(LOG_TIME_FORMAT),
                                           operation, 
                                           details);
            
            Files.write(logFile, logEntry.getBytes(), 
                       java.nio.file.StandardOpenOption.CREATE,
                       java.nio.file.StandardOpenOption.APPEND);
                       
        } catch (IOException e) {
            logger.warn("无法写入操作日志文件", e);
        }
    }
    
    /**
     * 记录启动信息
     */
    public static void logApplicationStart(String appName, String version) {
        logger.info("🎬 {} v{} 启动", appName, version);
        logSystemInfo();
        createOperationLog("应用启动", String.format("%s v%s", appName, version));
    }
    
    /**
     * 记录关闭信息
     */
    public static void logApplicationShutdown(String appName) {
        logger.info("🛑 {} 关闭", appName);
        createOperationLog("应用关闭", appName);
    }
}