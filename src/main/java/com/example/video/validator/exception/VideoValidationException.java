package com.example.video.validator.exception;

/**
 * 视频验证相关的自定义异常类
 */
public class VideoValidationException extends Exception {
    private final ErrorCode errorCode;
    private final String filePath;
    
    public VideoValidationException(String message) {
        super(message);
        this.errorCode = ErrorCode.UNKNOWN;
        this.filePath = null;
    }
    
    public VideoValidationException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = ErrorCode.UNKNOWN;
        this.filePath = null;
    }
    
    public VideoValidationException(ErrorCode errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
        this.filePath = null;
    }
    
    public VideoValidationException(ErrorCode errorCode, String message, String filePath) {
        super(message);
        this.errorCode = errorCode;
        this.filePath = filePath;
    }
    
    public VideoValidationException(ErrorCode errorCode, String message, String filePath, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.filePath = filePath;
    }
    
    public ErrorCode getErrorCode() {
        return errorCode;
    }
    
    public String getFilePath() {
        return filePath;
    }
    
    /**
     * 获取用户友好的错误消息
     */
    public String getUserFriendlyMessage() {
        StringBuilder sb = new StringBuilder();
        
        if (filePath != null) {
            sb.append("文件: ").append(filePath).append(" - ");
        }
        
        switch (errorCode) {
            case FILE_NOT_FOUND:
                sb.append("文件不存在或无法访问");
                break;
            case UNSUPPORTED_FORMAT:
                sb.append("不支持的视频格式");
                break;
            case DECODE_ERROR:
                sb.append("视频解码失败，文件可能损坏");
                break;
            case PERMISSION_DENIED:
                sb.append("没有读取文件的权限");
                break;
            case FILE_TOO_LARGE:
                sb.append("文件过大，超出处理限制");
                break;
            case FRAME_ANALYSIS_FAILED:
                sb.append("帧分析失败，无法检测卡帧问题");
                break;
            case INVALID_PARAMETERS:
                sb.append("验证参数无效");
                break;
            case RESOURCE_EXHAUSTED:
                sb.append("系统资源不足，请稍后重试");
                break;
            case INTERRUPTED:
                sb.append("验证过程被中断");
                break;
            default:
                sb.append("发生未知错误");
                break;
        }
        
        if (getMessage() != null && !getMessage().trim().isEmpty()) {
            sb.append(": ").append(getMessage());
        }
        
        return sb.toString();
    }
    
    /**
     * 错误代码枚举
     */
    public enum ErrorCode {
        FILE_NOT_FOUND("文件未找到"),
        UNSUPPORTED_FORMAT("不支持的格式"),
        DECODE_ERROR("解码错误"),
        PERMISSION_DENIED("权限被拒绝"),
        FILE_TOO_LARGE("文件过大"),
        FRAME_ANALYSIS_FAILED("帧分析失败"),
        INVALID_PARAMETERS("参数无效"),
        RESOURCE_EXHAUSTED("资源耗尽"),
        INTERRUPTED("操作中断"),
        UNKNOWN("未知错误");
        
        private final String description;
        
        ErrorCode(String description) {
            this.description = description;
        }
        
        public String getDescription() {
            return description;
        }
    }
}