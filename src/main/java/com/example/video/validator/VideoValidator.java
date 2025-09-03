package com.example.video.validator;

import com.example.video.validator.config.AppConfig;
import com.example.video.validator.exception.VideoValidationException;
import com.example.video.validator.model.ValidationResult;
import com.example.video.validator.util.LoggingUtils;
import com.example.video.validator.util.PerformanceMonitor;
import com.example.video.validator.util.ValidationUtils;
import org.bytedeco.ffmpeg.avcodec.AVCodecContext;
import org.bytedeco.ffmpeg.avformat.AVFormatContext;
import org.bytedeco.ffmpeg.avformat.AVStream;
import org.bytedeco.ffmpeg.avutil.AVDictionary;
import org.bytedeco.ffmpeg.avutil.AVFrame;
import org.bytedeco.ffmpeg.global.avcodec;
import org.bytedeco.ffmpeg.global.avformat;
import org.bytedeco.ffmpeg.global.avutil;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.Frame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.bytedeco.ffmpeg.global.avutil.AV_LOG_ERROR;

/**
 * 视频验证器（含卡帧相关的隐性损坏检测）
 */
public class VideoValidator {
    private static final Logger logger = LoggerFactory.getLogger(VideoValidator.class);
    private final AppConfig config = AppConfig.getInstance();
    private final PerformanceMonitor performanceMonitor = PerformanceMonitor.getInstance();
    // 从配置文件获取检测参数
    private final double[] checkPoints = config.getCheckPoints();
    private final double frameIntervalThreshold = config.getFrameIntervalThreshold();
    private final int framesPerCheckpoint = config.getFramesPerCheckpoint();

    public ValidationResult validateVideo(Path videoPath) {
        try (PerformanceMonitor.OperationTimer timer = performanceMonitor.startOperation("视频验证")) {
            LoggingUtils.logValidationStart(videoPath, "视频验证");
            
            // 1. 输入验证
            ValidationUtils.ValidationResult validation = ValidationUtils.validateVideoFile(videoPath);
            if (!validation.isValid()) {
                ValidationResult result = new ValidationResult(videoPath);
                result.setValid(false);
                result.setErrorMessage(validation.getMessage());
                timer.markAsFailure();
                return result;
            }
            
            return performVideoValidation(videoPath, timer);
        }
    }
    
    private ValidationResult performVideoValidation(Path videoPath, PerformanceMonitor.OperationTimer timer) {
        ValidationResult result = new ValidationResult(videoPath);
        FFmpegFrameGrabber grabber = null;

        try {
            // 1. 初始化FFmpeg帧抓取器，开启错误日志监听（捕获解码错误）
            grabber = new FFmpegFrameGrabber(videoPath.toFile());
            // 配置FFmpeg日志级别（只捕获错误）
            avutil.av_log_set_level(AV_LOG_ERROR);
            // 打开视频文件
            grabber.start();

            // 2. 提取视频基础信息
            result.setFormat(grabber.getFormat());
            result.setDuration(grabber.getLengthInTime() / 1_000_000.0); // 转换为秒
            result.setWidth(grabber.getImageWidth());
            result.setHeight(grabber.getImageHeight());
            result.setFrameRate(grabber.getFrameRate());
            result.setAvgBitrate(grabber.getVideoBitrate());
            result.setMaxBitrate(calculateMaxBitrate(grabber)); // 计算最大码率

            // 3. 核心检测：帧级校验（判断是否有解码错误、帧间隔异常）
            boolean hasDecodeErr = false;
            boolean abnormalFrameInterval = false;
            List<Long> frameIntervals = new ArrayList<>(); // 存储帧间隔（微秒）

            for (double checkPoint : checkPoints) {
                if (result.getDuration() < 1.0) break; // 跳过极短文件

                // 定位到指定时间点（毫秒）
                long targetTime = (long) (result.getDuration() * 1000 * checkPoint);
                grabber.setTimestamp(targetTime * 1000); // FFmpeg用微秒

                // 连续抓取配置数量的帧，检测解码是否正常
                for (int i = 0; i < framesPerCheckpoint; i++) {
                    Frame frame = null;
                    long startTime = System.nanoTime();
                    try {
                        frame = grabber.grabImage(); // 抓取视频帧
                        if (frame == null) {
                            hasDecodeErr = true;
                            logger.warn("文件 {} 在 {}ms 位置抓取帧为空（可能帧丢失）",
                                    videoPath, targetTime);
                            continue;
                        }
                        // 计算帧间隔（微秒）
                        long endTime = System.nanoTime();
                        long interval = (endTime - startTime) / 1000;
                        frameIntervals.add(interval);
                    } catch (Exception e) {
                        hasDecodeErr = true;
                        logger.warn("文件 {} 解码时出错: {}", videoPath, e.getMessage());
                    } finally {
                        if (frame != null) frame.close();
                    }
                }
            }

            // 4. 分析帧间隔是否异常（与标称帧率对比）
            if (!frameIntervals.isEmpty() && result.getFrameRate() > 0) {
                double expectedInterval = 1_000_000.0 / result.getFrameRate(); // 理论帧间隔（微秒）
                for (long interval : frameIntervals) {
                    if (interval > expectedInterval * frameIntervalThreshold) {
                        abnormalFrameInterval = true;
                        break;
                    }
                }
            }

            // 5. 填充检测结果
            result.setHasDecodeErrors(hasDecodeErr);
            result.setAbnormalFrameInterval(abnormalFrameInterval);
            // 整体判断：无解码错误且无帧间隔异常 → 有效
            result.setValid(!hasDecodeErr && !abnormalFrameInterval);
            if (!result.isValid()) {
                if (hasDecodeErr) {
                    result.setErrorMessage("存在解码错误，可能导致播放卡顿或跳帧");
                } else {
                    result.setErrorMessage("帧间隔异常，播放时可能出现卡顿");
                }
            }

        } catch (Exception e) {
            // 捕获严重错误（如容器损坏、无法打开文件）
            result.setValid(false);
            timer.markAsFailure();
            
            // 更精确的错误分析
            String errorMsg = analyzeException(e, videoPath);
            result.setErrorMessage(errorMsg);
            LoggingUtils.logSafeException(logger, "验证", e, videoPath);
        } finally {
            if (grabber != null) {
                try {
                    grabber.stop();
                    grabber.release();
                } catch (Exception e) {
                    logger.error("释放FFmpeg资源失败", e);
                }
            }
        }
        
        LoggingUtils.logValidationComplete(videoPath, "视频验证", result.isValid(), 0);
        return result;
    }

    /**
     * 计算视频的最大码率（通过分析视频流的码率波动）
     */
    private double calculateMaxBitrate(FFmpegFrameGrabber grabber) {
        try (AVFormatContext formatCtx = grabber.getFormatContext()) {
            // 获取视频流索引
            int videoStreamIdx = grabber.getVideoStream();
            if (videoStreamIdx < 0) return 0;

            AVStream videoStream = formatCtx.streams(videoStreamIdx);
            // 通过码率统计信息获取最大码率
            AVDictionary metadata = videoStream.metadata();
            if (metadata != null) {
                String maxBitrateStr = avutil.av_dict_get(metadata, "max_bitrate", null, 0).value().getString();
                if (maxBitrateStr != null && !maxBitrateStr.isEmpty()) {
                    return Double.parseDouble(maxBitrateStr);
                }
            }
            // 若元数据无最大码率，返回标称视频码率的1.5倍作为参考
            return grabber.getVideoBitrate() * 1.5;
        } catch (Exception e) {
            logger.warn("计算最大码率失败，返回默认值", e);
            return grabber.getVideoBitrate() * 1.5;
        }
    }
    
    /**
     * 分析异常类型，提供更具体的错误信息
     */
    private String analyzeException(Exception e, Path videoPath) {
        String errorMsg = e.getMessage();
        String className = e.getClass().getSimpleName();
        
        // 根据异常类型提供具体的错误描述
        if (errorMsg != null) {
            if (errorMsg.contains("No such file") || errorMsg.contains("cannot find")) {
                return "文件不存在或路径无效";
            } else if (errorMsg.contains("Permission denied") || errorMsg.contains("Access is denied")) {
                return "没有访问文件的权限";
            } else if (errorMsg.contains("Invalid data") || errorMsg.contains("Invalid format")) {
                return "视频文件格式损坏或不支持";
            } else if (errorMsg.contains("Out of memory") || errorMsg.contains("Cannot allocate")) {
                return "内存不足，文件可能过大";
            } else if (errorMsg.contains("Interrupted")) {
                return "验证过程被中断";
            }
        }
        
        // 根据异常类型判断
        if (className.contains("IOException")) {
            return "文件读取错误: " + (errorMsg != null ? errorMsg : "IO异常");
        } else if (className.contains("SecurityException")) {
            return "安全权限限制";
        } else if (className.contains("IllegalArgument")) {
            return "文件参数无效";
        } else if (className.contains("OutOfMemory")) {
            return "内存不足，请尝试较小的文件";
        }
        
        // 默认错误信息
        return "文件损坏或无法解析: " + (errorMsg != null ? errorMsg : "未知错误");
    }
}
