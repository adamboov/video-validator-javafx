package com.example.video.validator.model;

import java.nio.file.Path;

/**
 * 视频验证结果模型（包含卡帧相关检测项）
 */
public class ValidationResult {
    private final Path videoPath;       // 视频路径
    private boolean isValid;            // 整体是否有效
    private String errorMessage;        // 错误信息
    // 视频基础信息
    private String format;              // 容器格式（如mp4、mkv）
    private double duration;            // 时长（秒）
    private int width;                  // 宽度
    private int height;                 // 高度
    private double frameRate;           // 标称帧率
    // 卡帧相关检测项（文件隐性损坏）
    private boolean hasDecodeErrors;    // 是否有解码错误（可能导致卡帧）
    private boolean abnormalFrameInterval; // 是否有帧间隔异常（如帧率跳变）
    private double avgBitrate;          // 平均码率
    private double maxBitrate;          // 最大码率（用于评估硬件需求）

    public ValidationResult(Path videoPath) {
        this.videoPath = videoPath;
        this.isValid = true;
        this.errorMessage = "";
    }

    public ValidationResult() {
        this(null);
    }

    // Getters and Setters
    public Path getVideoPath() {
        return videoPath;
    }
    
    // 用于表格显示的路径字符串
    public String getVideoPathString() {
        return videoPath != null ? videoPath.toString() : "";
    }

    public boolean isValid() {
        return isValid;
    }

    public void setValid(boolean valid) {
        isValid = valid;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getFormat() {
        return format;
    }

    public void setFormat(String format) {
        this.format = format;
    }

    public double getDuration() {
        return duration;
    }

    public void setDuration(double duration) {
        this.duration = duration;
    }

    public int getWidth() {
        return width;
    }

    public void setWidth(int width) {
        this.width = width;
    }

    public int getHeight() {
        return height;
    }

    public void setHeight(int height) {
        this.height = height;
    }

    // 用于表格显示的分辨率
    public String getResolution() {
        return width > 0 && height > 0 ? width + "x" + height : "";
    }
    
    // 用于表格显示的格式化时长
    public String getFormattedDuration() {
        if (duration <= 0) {
            return "";
        }
        
        int totalSeconds = (int) duration;
        int hours = totalSeconds / 3600;
        int minutes = (totalSeconds % 3600) / 60;
        int seconds = totalSeconds % 60;
        
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%d:%02d", minutes, seconds);
        }
    }

    public double getFrameRate() {
        return frameRate;
    }

    public void setFrameRate(double frameRate) {
        this.frameRate = frameRate;
    }

    public boolean isHasDecodeErrors() {
        return hasDecodeErrors;
    }

    public void setHasDecodeErrors(boolean hasDecodeErrors) {
        this.hasDecodeErrors = hasDecodeErrors;
    }

    public boolean isAbnormalFrameInterval() {
        return abnormalFrameInterval;
    }

    public void setAbnormalFrameInterval(boolean abnormalFrameInterval) {
        this.abnormalFrameInterval = abnormalFrameInterval;
    }

    public double getAvgBitrate() {
        return avgBitrate;
    }

    public void setAvgBitrate(double avgBitrate) {
        this.avgBitrate = avgBitrate;
    }

    public double getMaxBitrate() {
        return maxBitrate;
    }

    public void setMaxBitrate(double maxBitrate) {
        this.maxBitrate = maxBitrate;
    }
    
    // 用于表格显示的状态文本
    public String getStatus() {
        if (isValid) {
            return "有效";
        } else if (hasDecodeErrors) {
            return "损坏（解码错误）";
        } else if (abnormalFrameInterval) {
            return "异常（可能卡帧）";
        } else {
            return "损坏";
        }
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("视频文件: ").append(videoPath).append("\n");
        sb.append("整体状态: ").append(isValid ? "有效" : "损坏").append("\n");
        if (!isValid) sb.append("错误信息: ").append(errorMessage).append("\n");
        sb.append("容器格式: ").append(format).append("\n");
        sb.append("分辨率: ").append(width).append("x").append(height).append("\n");
        sb.append("时长: ").append(String.format("%.2f秒", duration)).append("\n");
        sb.append("标称帧率: ").append(String.format("%.2f fps", frameRate)).append("\n");
        sb.append("平均码率: ").append(String.format("%.2f Mbps", avgBitrate / 1_000_000)).append("\n");
        sb.append("最大码率: ").append(String.format("%.2f Mbps", maxBitrate / 1_000_000)).append("\n");
        // 卡帧相关提示
        if (hasDecodeErrors) {
            sb.append("⚠️  警告: 存在解码错误，播放时可能卡顿或跳帧\n");
        }
        if (abnormalFrameInterval) {
            sb.append("⚠️  警告: 帧间隔异常，可能存在帧丢失，播放时可能卡顿\n");
        }
        return sb.toString();
    }
}
