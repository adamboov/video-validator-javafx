package com.example.video.validator.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.assertj.core.api.Assertions.*;

import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * ValidationResult 单元测试
 */
@DisplayName("验证结果模型测试")
public class ValidationResultTest {

    @Test
    @DisplayName("构造函数测试")
    public void testConstructors() {
        // 测试带路径的构造函数
        Path testPath = Paths.get("/test/video.mp4");
        ValidationResult result = new ValidationResult(testPath);
        
        assertThat(result.getVideoPath()).isEqualTo(testPath);
        assertThat(result.isValid()).isTrue(); // 默认为有效
        assertThat(result.getErrorMessage()).isEmpty();

        // 测试无参构造函数
        ValidationResult emptyResult = new ValidationResult();
        assertThat(emptyResult.getVideoPath()).isNull();
        assertThat(emptyResult.isValid()).isTrue();
    }

    @Test
    @DisplayName("基本属性设置和获取测试")
    public void testBasicProperties() {
        ValidationResult result = new ValidationResult();
        
        // 测试有效性设置
        result.setValid(false);
        assertThat(result.isValid()).isFalse();
        
        // 测试错误消息
        result.setErrorMessage("测试错误消息");
        assertThat(result.getErrorMessage()).isEqualTo("测试错误消息");
        
        // 测试格式
        result.setFormat("mp4");
        assertThat(result.getFormat()).isEqualTo("mp4");
        
        // 测试时长
        result.setDuration(120.5);
        assertThat(result.getDuration()).isEqualTo(120.5);
        
        // 测试分辨率
        result.setWidth(1920);
        result.setHeight(1080);
        assertThat(result.getWidth()).isEqualTo(1920);
        assertThat(result.getHeight()).isEqualTo(1080);
        assertThat(result.getResolution()).isEqualTo("1920x1080");
        
        // 测试帧率
        result.setFrameRate(30.0);
        assertThat(result.getFrameRate()).isEqualTo(30.0);
    }

    @Test
    @DisplayName("分辨率显示测试")
    public void testResolutionDisplay() {
        ValidationResult result = new ValidationResult();
        
        // 测试有效分辨率
        result.setWidth(1920);
        result.setHeight(1080);
        assertThat(result.getResolution()).isEqualTo("1920x1080");
        
        // 测试无效分辨率
        result.setWidth(0);
        result.setHeight(0);
        assertThat(result.getResolution()).isEmpty();
        
        result.setWidth(-1);
        result.setHeight(1080);
        assertThat(result.getResolution()).isEmpty();
    }

    @Test
    @DisplayName("卡帧检测属性测试")
    public void testFrameDetectionProperties() {
        ValidationResult result = new ValidationResult();
        
        // 测试解码错误标志
        result.setHasDecodeErrors(true);
        assertThat(result.isHasDecodeErrors()).isTrue();
        
        // 测试帧间隔异常标志
        result.setAbnormalFrameInterval(true);
        assertThat(result.isAbnormalFrameInterval()).isTrue();
        
        // 测试码率设置
        result.setAvgBitrate(5000000); // 5 Mbps
        result.setMaxBitrate(8000000); // 8 Mbps
        assertThat(result.getAvgBitrate()).isEqualTo(5000000);
        assertThat(result.getMaxBitrate()).isEqualTo(8000000);
    }

    @Test
    @DisplayName("状态显示测试")
    public void testStatusDisplay() {
        ValidationResult result = new ValidationResult();
        
        // 测试有效状态
        result.setValid(true);
        assertThat(result.getStatus()).isEqualTo("有效");
        
        // 测试解码错误状态
        result.setValid(false);
        result.setHasDecodeErrors(true);
        assertThat(result.getStatus()).isEqualTo("损坏（解码错误）");
        
        // 测试帧间隔异常状态
        result.setValid(false);
        result.setHasDecodeErrors(false);
        result.setAbnormalFrameInterval(true);
        assertThat(result.getStatus()).isEqualTo("异常（可能卡帧）");
        
        // 测试一般损坏状态
        result.setValid(false);
        result.setHasDecodeErrors(false);
        result.setAbnormalFrameInterval(false);
        assertThat(result.getStatus()).isEqualTo("损坏");
    }

    @Test
    @DisplayName("路径字符串显示测试")
    public void testVideoPathString() {
        // 测试有路径的情况
        Path testPath = Paths.get("/test/video.mp4");
        ValidationResult result = new ValidationResult(testPath);
        assertThat(result.getVideoPathString()).isEqualTo(testPath.toString());
        
        // 测试无路径的情况
        ValidationResult emptyResult = new ValidationResult();
        assertThat(emptyResult.getVideoPathString()).isEmpty();
    }

    @Test
    @DisplayName("toString方法测试")
    public void testToString() {
        Path testPath = Paths.get("/test/video.mp4");
        ValidationResult result = new ValidationResult(testPath);
        
        result.setValid(true);
        result.setFormat("mp4");
        result.setWidth(1920);
        result.setHeight(1080);
        result.setDuration(120.0);
        result.setFrameRate(30.0);
        result.setAvgBitrate(5000000);
        result.setMaxBitrate(8000000);
        
        String output = result.toString();
        
        // 验证输出包含关键信息
        assertThat(output).contains("video.mp4");
        assertThat(output).contains("有效");
        assertThat(output).contains("mp4");
        assertThat(output).contains("1920x1080");
        assertThat(output).contains("120.00秒");
        assertThat(output).contains("30.00 fps");
        
        // 测试带错误的情况
        result.setValid(false);
        result.setErrorMessage("测试错误");
        result.setHasDecodeErrors(true);
        
        String errorOutput = result.toString();
        assertThat(errorOutput).contains("损坏");
        assertThat(errorOutput).contains("测试错误");
        assertThat(errorOutput).contains("存在解码错误");
    }
}