package com.example.video.validator.util;

import com.example.video.validator.VideoValidator;
import com.example.video.validator.config.AppConfig;
import com.example.video.validator.model.ValidationResult;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * 多线程视频验证管理器
 * 使用线程池并行处理多个视频文件，大幅提升验证效率
 */
public class ThreadPoolValidationManager {
    private static final Logger logger = LoggerFactory.getLogger(ThreadPoolValidationManager.class);
    
    private final ExecutorService executorService;
    private final VideoValidator validator;
    private final PerformanceMonitor performanceMonitor;
    private final int threadPoolSize;
    
    // 验证状态跟踪
    private volatile boolean isValidating = false;
    private Future<?> currentValidationTask;
    
    public ThreadPoolValidationManager() {
        AppConfig config = AppConfig.getInstance();
        this.threadPoolSize = config.getThreadPoolSize();
        this.validator = new VideoValidator();
        this.performanceMonitor = PerformanceMonitor.getInstance();
        
        // 创建固定大小的线程池
        this.executorService = Executors.newFixedThreadPool(threadPoolSize, 
            new ThreadFactory() {
                private final AtomicInteger threadNumber = new AtomicInteger(1);
                @Override
                public Thread newThread(Runnable r) {
                    Thread t = new Thread(r, "VideoValidator-" + threadNumber.getAndIncrement());
                    t.setDaemon(true); // 设置为守护线程
                    return t;
                }
            });
        
        logger.info("🚀 多线程验证管理器初始化完成，线程池大小: {}", threadPoolSize);
    }
    
    /**
     * 开始多线程验证
     * @param videoPaths 要验证的视频文件路径列表
     * @param progressCallback 进度回调函数
     * @param resultCallback 单个结果回调函数
     * @param completionCallback 完成回调函数
     */
    public void startValidation(List<Path> videoPaths, 
                               ProgressCallback progressCallback,
                               Consumer<ValidationResult> resultCallback,
                               CompletionCallback completionCallback) {
        
        if (isValidating) {
            logger.warn("验证已在进行中，忽略新的验证请求");
            return;
        }
        
        isValidating = true;
        LoggingUtils.logUserAction("开始多线程验证", String.format("文件数量: %d, 线程池大小: %d", videoPaths.size(), threadPoolSize));
        
        currentValidationTask = CompletableFuture.runAsync(() -> {
            try (PerformanceMonitor.OperationTimer overallTimer = performanceMonitor.startOperation("批量验证")) {
                executeParallelValidation(videoPaths, progressCallback, resultCallback, completionCallback);
            } catch (Exception e) {
                LoggingUtils.logSafeException(logger, "批量验证", e, null);
                Platform.runLater(() -> completionCallback.onError(e));
            } finally {
                isValidating = false;
            }
        });
    }
    
    /**
     * 执行并行验证
     */
    private void executeParallelValidation(List<Path> videoPaths,
                                         ProgressCallback progressCallback,
                                         Consumer<ValidationResult> resultCallback,
                                         CompletionCallback completionCallback) {
        
        long startTime = System.currentTimeMillis();
        ObservableList<ValidationResult> results = FXCollections.synchronizedObservableList(
            FXCollections.observableArrayList());
        
        // 原子计数器用于跟踪进度
        AtomicInteger completedCount = new AtomicInteger(0);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        
        int totalCount = videoPaths.size();
        
        // 初始化进度
        Platform.runLater(() -> progressCallback.onProgress(0, totalCount, "准备开始并行验证..."));
        
        // 创建所有验证任务
        List<CompletableFuture<ValidationResult>> validationFutures = videoPaths.stream()
            .map(videoPath -> CompletableFuture
                .supplyAsync(() -> validateSingleVideo(videoPath), executorService)
                .whenComplete((result, throwable) -> {
                    int completed = completedCount.incrementAndGet();
                    double progress = (double) completed / totalCount;
                    
                    if (throwable != null) {
                        // 处理异常情况
                        failureCount.incrementAndGet();
                        ValidationResult errorResult = new ValidationResult(videoPath);
                        errorResult.setValid(false);
                        errorResult.setErrorMessage("验证过程异常: " + throwable.getMessage());
                        result = errorResult;
                        LoggingUtils.logSafeException(logger, "单文件验证", 
                            throwable instanceof Exception ? (Exception) throwable : new RuntimeException(throwable), 
                            videoPath);
                    } else if (result.isValid()) {
                        successCount.incrementAndGet();
                    } else {
                        failureCount.incrementAndGet();
                    }
                    
                    // 添加到结果列表
                    results.add(result);
                    
                    // 回调单个结果
                    ValidationResult finalResult = result;
                    Platform.runLater(() -> {
                        resultCallback.accept(finalResult);
                        progressCallback.onProgress(completed, totalCount, 
                            String.format("已完成 %d/%d (成功: %d, 失败: %d) - %s", 
                                completed, totalCount, successCount.get(), failureCount.get(),
                                videoPath.getFileName()));
                    });
                })
            ).toList();
        
        // 等待所有任务完成
        CompletableFuture<Void> allTasks = CompletableFuture.allOf(
            validationFutures.toArray(new CompletableFuture[0]));
        
        try {
            // 等待所有验证完成
            allTasks.get();
            
            long endTime = System.currentTimeMillis();
            long totalDuration = endTime - startTime;
            
            // 记录统计信息
            LoggingUtils.logBatchValidationStats(totalCount, successCount.get(), failureCount.get(), totalDuration);
            
            // 性能统计
            double avgTimePerFile = (double) totalDuration / totalCount;
            logger.info("📊 多线程验证完成统计: 总耗时={}ms, 平均每文件={}ms, 线程效率提升约{}倍", 
                       totalDuration, String.format("%.2f", avgTimePerFile), 
                       Math.min(threadPoolSize, totalCount)); // 理论最大提升倍数
            
            // 完成回调
            Platform.runLater(() -> completionCallback.onCompletion(results, successCount.get(), failureCount.get(), totalDuration));
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            Platform.runLater(() -> completionCallback.onError(new RuntimeException("验证被中断", e)));
        } catch (ExecutionException e) {
            Platform.runLater(() -> completionCallback.onError(new RuntimeException("验证执行失败", e.getCause())));
        }
    }
    
    /**
     * 验证单个视频文件
     */
    private ValidationResult validateSingleVideo(Path videoPath) {
        try (PerformanceMonitor.OperationTimer timer = performanceMonitor.startOperation("单文件验证")) {
            return validator.validateVideo(videoPath);
        } catch (Exception e) {
            ValidationResult errorResult = new ValidationResult(videoPath);
            errorResult.setValid(false);
            errorResult.setErrorMessage("验证异常: " + e.getMessage());
            LoggingUtils.logSafeException(logger, "单文件验证", e, videoPath);
            return errorResult;
        }
    }
    
    /**
     * 取消当前验证
     */
    public boolean cancelValidation() {
        if (currentValidationTask != null && !currentValidationTask.isDone()) {
            boolean cancelled = currentValidationTask.cancel(true);
            if (cancelled) {
                isValidating = false;
                logger.info("🛑 用户取消了验证任务");
                LoggingUtils.logUserAction("取消验证", "用户主动取消");
            }
            return cancelled;
        }
        return false;
    }
    
    /**
     * 检查是否正在验证
     */
    public boolean isValidating() {
        return isValidating;
    }
    
    /**
     * 获取线程池状态信息
     */
    public String getThreadPoolStatus() {
        if (executorService instanceof ThreadPoolExecutor) {
            ThreadPoolExecutor tpe = (ThreadPoolExecutor) executorService;
            return String.format(
                "线程池状态: 核心线程=%d, 最大线程=%d, 活跃线程=%d, 已完成任务=%d, 队列大小=%d",
                tpe.getCorePoolSize(), tpe.getMaximumPoolSize(), tpe.getActiveCount(),
                tpe.getCompletedTaskCount(), tpe.getQueue().size()
            );
        }
        return "线程池状态信息不可用";
    }
    
    /**
     * 关闭线程池
     */
    public void shutdown() {
        if (executorService != null && !executorService.isShutdown()) {
            logger.info("🛑 关闭多线程验证管理器...");
            
            // 先尝试优雅关闭
            executorService.shutdown();
            try {
                // 等待30秒
                if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                    logger.warn("线程池未能在30秒内关闭，强制关闭");
                    executorService.shutdownNow();
                    // 再等待10秒
                    if (!executorService.awaitTermination(10, TimeUnit.SECONDS)) {
                        logger.error("线程池强制关闭失败");
                    }
                }
            } catch (InterruptedException e) {
                logger.warn("等待线程池关闭时被中断");
                executorService.shutdownNow();
                Thread.currentThread().interrupt();
            }
            
            isValidating = false;
            logger.info("✅ 多线程验证管理器已关闭");
        }
    }
    
    /**
     * 进度回调接口
     */
    @FunctionalInterface
    public interface ProgressCallback {
        void onProgress(int completed, int total, String message);
    }
    
    /**
     * 完成回调接口
     */
    public interface CompletionCallback {
        void onCompletion(ObservableList<ValidationResult> results, int successCount, int failureCount, long durationMs);
        void onError(Exception error);
    }
}