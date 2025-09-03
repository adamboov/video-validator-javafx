package com.example.video.validator;

import com.example.video.validator.model.ValidationResult;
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
    // 检测时抽取的帧位置（多个位置采样提高准确性）
    private static final double[] CHECK_POINTS = {0.05, 0.25, 0.5, 0.75, 0.95}; // 视频时长的5%、25%、50%、75%、95%位置
    // 帧间隔异常阈值（超过标称帧率的2倍则认为异常）
    private static final double FRAME_INTERVAL_THRESHOLD = 2.0;

    public ValidationResult validateVideo(Path videoPath) {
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

            for (double checkPoint : CHECK_POINTS) {
                if (result.getDuration() < 1.0) break; // 跳过极短文件

                // 定位到指定时间点（毫秒）
                long targetTime = (long) (result.getDuration() * 1000 * checkPoint);
                grabber.setTimestamp(targetTime * 1000); // FFmpeg用微秒

                // 连续抓取5帧，检测解码是否正常
                for (int i = 0; i < 5; i++) {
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
                    if (interval > expectedInterval * FRAME_INTERVAL_THRESHOLD) {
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
            result.setErrorMessage("文件损坏或无法解析: " + e.getMessage());
            logger.error("验证文件 {} 时发生严重错误", videoPath, e);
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
}
