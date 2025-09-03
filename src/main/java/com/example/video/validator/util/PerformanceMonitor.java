package com.example.video.validator.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 性能监控工具类
 * 用于监控验证过程的性能指标
 */
public class PerformanceMonitor {
    private static final Logger logger = LoggerFactory.getLogger(PerformanceMonitor.class);
    
    // 单例实例
    private static volatile PerformanceMonitor instance;
    
    // 性能统计数据
    private final ConcurrentHashMap<String, OperationStats> operationStats = new ConcurrentHashMap<>();
    private final AtomicLong totalOperations = new AtomicLong(0);
    private final AtomicLong totalDuration = new AtomicLong(0);
    private long startTime = System.currentTimeMillis();
    
    private PerformanceMonitor() {}
    
    public static PerformanceMonitor getInstance() {
        if (instance == null) {
            synchronized (PerformanceMonitor.class) {
                if (instance == null) {
                    instance = new PerformanceMonitor();
                }
            }
        }
        return instance;
    }
    
    /**
     * 开始监控一个操作
     */
    public OperationTimer startOperation(String operationName) {
        return new OperationTimer(operationName);
    }
    
    /**
     * 记录操作完成
     */
    public void recordOperation(String operationName, long durationMs, boolean success) {
        operationStats.computeIfAbsent(operationName, k -> new OperationStats(k))
                     .recordExecution(durationMs, success);
        
        totalOperations.incrementAndGet();
        totalDuration.addAndGet(durationMs);
        
        // 记录性能日志
        LoggingUtils.logPerformanceInfo(operationName, durationMs, getCurrentMemoryUsageMB());
    }
    
    /**
     * 获取操作统计信息
     */
    public OperationStats getOperationStats(String operationName) {
        return operationStats.get(operationName);
    }
    
    /**
     * 获取所有操作的统计信息
     */
    public String getAllStats() {
        StringBuilder sb = new StringBuilder();
        sb.append("===== 性能监控报告 =====\n");
        sb.append(String.format("运行时间: %d 秒\n", (System.currentTimeMillis() - startTime) / 1000));
        sb.append(String.format("总操作数: %d\n", totalOperations.get()));
        sb.append(String.format("总耗时: %d ms\n", totalDuration.get()));
        sb.append(String.format("平均耗时: %.2f ms\n", 
                  totalOperations.get() > 0 ? (double) totalDuration.get() / totalOperations.get() : 0));
        sb.append(String.format("当前内存使用: %d MB\n", getCurrentMemoryUsageMB()));
        sb.append("\n--- 操作详情 ---\n");
        
        operationStats.values().forEach(stats -> {
            sb.append(stats.toString()).append("\n");
        });
        
        return sb.toString();
    }
    
    /**
     * 获取当前内存使用量（MB）
     */
    public long getCurrentMemoryUsageMB() {
        Runtime runtime = Runtime.getRuntime();
        return (runtime.totalMemory() - runtime.freeMemory()) / 1024 / 1024;
    }
    
    /**
     * 获取系统负载信息
     */
    public SystemLoadInfo getSystemLoadInfo() {
        Runtime runtime = Runtime.getRuntime();
        return new SystemLoadInfo(
            runtime.availableProcessors(),
            getCurrentMemoryUsageMB(),
            runtime.maxMemory() / 1024 / 1024,
            (double) getCurrentMemoryUsageMB() / (runtime.maxMemory() / 1024 / 1024) * 100
        );
    }
    
    /**
     * 检查是否需要性能警告
     */
    public boolean shouldWarnAboutPerformance() {
        SystemLoadInfo load = getSystemLoadInfo();
        return load.memoryUsagePercent > 80 || 
               (totalOperations.get() > 0 && 
                (double) totalDuration.get() / totalOperations.get() > 10000); // 平均超过10秒
    }
    
    /**
     * 重置统计数据
     */
    public void reset() {
        operationStats.clear();
        totalOperations.set(0);
        totalDuration.set(0);
        startTime = System.currentTimeMillis();
        logger.info("性能监控统计已重置");
    }
    
    /**
     * 操作计时器类
     */
    public class OperationTimer implements AutoCloseable {
        private final String operationName;
        private final long startTime;
        private boolean success = true;
        
        public OperationTimer(String operationName) {
            this.operationName = operationName;
            this.startTime = System.currentTimeMillis();
        }
        
        public void markAsFailure() {
            this.success = false;
        }
        
        @Override
        public void close() {
            long duration = System.currentTimeMillis() - startTime;
            recordOperation(operationName, duration, success);
        }
    }
    
    /**
     * 操作统计信息类
     */
    public static class OperationStats {
        private final String operationName;
        private final AtomicLong executionCount = new AtomicLong(0);
        private final AtomicLong totalDuration = new AtomicLong(0);
        private final AtomicLong successCount = new AtomicLong(0);
        private final AtomicLong failureCount = new AtomicLong(0);
        private volatile long minDuration = Long.MAX_VALUE;
        private volatile long maxDuration = Long.MIN_VALUE;
        
        public OperationStats(String operationName) {
            this.operationName = operationName;
        }
        
        public void recordExecution(long durationMs, boolean success) {
            executionCount.incrementAndGet();
            totalDuration.addAndGet(durationMs);
            
            if (success) {
                successCount.incrementAndGet();
            } else {
                failureCount.incrementAndGet();
            }
            
            // 更新最小/最大耗时
            synchronized (this) {
                if (durationMs < minDuration) {
                    minDuration = durationMs;
                }
                if (durationMs > maxDuration) {
                    maxDuration = durationMs;
                }
            }
        }
        
        public double getAverageDuration() {
            long count = executionCount.get();
            return count > 0 ? (double) totalDuration.get() / count : 0;
        }
        
        public double getSuccessRate() {
            long total = executionCount.get();
            return total > 0 ? (double) successCount.get() / total * 100 : 0;
        }
        
        @Override
        public String toString() {
            return String.format(
                "%s: 执行次数=%d, 成功率=%.1f%%, 平均耗时=%.2fms, 最小=%dms, 最大=%dms",
                operationName, executionCount.get(), getSuccessRate(), 
                getAverageDuration(), minDuration, maxDuration
            );
        }
        
        // Getters
        public String getOperationName() { return operationName; }
        public long getExecutionCount() { return executionCount.get(); }
        public long getTotalDuration() { return totalDuration.get(); }
        public long getSuccessCount() { return successCount.get(); }
        public long getFailureCount() { return failureCount.get(); }
        public long getMinDuration() { return minDuration; }
        public long getMaxDuration() { return maxDuration; }
    }
    
    /**
     * 系统负载信息类
     */
    public static class SystemLoadInfo {
        public final int cpuCores;
        public final long memoryUsedMB;
        public final long memoryTotalMB;
        public final double memoryUsagePercent;
        
        public SystemLoadInfo(int cpuCores, long memoryUsedMB, long memoryTotalMB, double memoryUsagePercent) {
            this.cpuCores = cpuCores;
            this.memoryUsedMB = memoryUsedMB;
            this.memoryTotalMB = memoryTotalMB;
            this.memoryUsagePercent = memoryUsagePercent;
        }
        
        @Override
        public String toString() {
            return String.format(
                "CPU核心数: %d, 内存使用: %d/%d MB (%.1f%%)",
                cpuCores, memoryUsedMB, memoryTotalMB, memoryUsagePercent
            );
        }
    }
}