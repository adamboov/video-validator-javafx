package com.example.video.validator.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.io.TempDir;
import static org.assertj.core.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * ValidationUtils 单元测试
 */
@DisplayName("验证工具测试")
public class ValidationUtilsTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("文件路径验证测试")
    public void testValidateFilePath() {
        // 测试空路径
        var result = ValidationUtils.validateFilePath(null);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("不能为空");

        result = ValidationUtils.validateFilePath("");
        assertThat(result.isValid()).isFalse();

        result = ValidationUtils.validateFilePath("   ");
        assertThat(result.isValid()).isFalse();

        // 测试不存在的路径
        result = ValidationUtils.validateFilePath("/non/existent/path");
        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("不存在");
    }

    @Test
    @DisplayName("视频文件验证测试")
    public void testValidateVideoFile() throws IOException {
        // 测试null路径
        var result = ValidationUtils.validateVideoFile(null);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("不能为空");

        // 创建临时视频文件
        Path videoFile = tempDir.resolve("test.mp4");
        Files.createFile(videoFile);
        Files.write(videoFile, "dummy video content".getBytes());

        result = ValidationUtils.validateVideoFile(videoFile);
        assertThat(result.isValid()).isTrue();

        // 测试非视频文件
        Path textFile = tempDir.resolve("test.txt");
        Files.createFile(textFile);
        Files.write(textFile, "text content".getBytes());

        result = ValidationUtils.validateVideoFile(textFile);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("不支持的视频格式");
    }

    @Test
    @DisplayName("目录路径验证测试")
    public void testValidateDirectoryPath() throws IOException {
        // 测试空路径
        var result = ValidationUtils.validateDirectoryPath(null);
        assertThat(result.isValid()).isFalse();

        // 测试有效目录
        result = ValidationUtils.validateDirectoryPath(tempDir.toString());
        assertThat(result.isValid()).isTrue();

        // 创建文件，然后测试将文件路径作为目录
        Path file = tempDir.resolve("notdir.txt");
        Files.createFile(file);

        result = ValidationUtils.validateDirectoryPath(file.toString());
        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("不是有效目录");
    }

    @Test
    @DisplayName("线程池大小验证测试")
    public void testValidateThreadPoolSize() {
        // 测试无效大小
        var result = ValidationUtils.validateThreadPoolSize(0);
        assertThat(result.isValid()).isFalse();
        assertThat(result.getMessage()).contains("必须大于0");

        result = ValidationUtils.validateThreadPoolSize(-1);
        assertThat(result.isValid()).isFalse();

        // 测试有效大小
        result = ValidationUtils.validateThreadPoolSize(4);
        assertThat(result.isValid()).isTrue();

        // 测试过大的线程池
        int tooLarge = Runtime.getRuntime().availableProcessors() * 8;
        result = ValidationUtils.validateThreadPoolSize(tooLarge);
        assertThat(result.getLevel()).isEqualTo(ValidationUtils.ValidationLevel.WARNING);
    }

    @Test
    @DisplayName("时间间隔验证测试")
    public void testValidateTimeInterval() {
        // 测试无效间隔
        var result = ValidationUtils.validateTimeInterval(0);
        assertThat(result.isValid()).isFalse();

        result = ValidationUtils.validateTimeInterval(-1);
        assertThat(result.isValid()).isFalse();

        // 测试有效间隔
        result = ValidationUtils.validateTimeInterval(2.5);
        assertThat(result.isValid()).isTrue();

        // 测试过大的间隔
        result = ValidationUtils.validateTimeInterval(200);
        assertThat(result.getLevel()).isEqualTo(ValidationUtils.ValidationLevel.WARNING);
    }

    @Test
    @DisplayName("文件路径清理测试")
    public void testCleanFilePath() {
        assertThat(ValidationUtils.cleanFilePath(null)).isNull();
        assertThat(ValidationUtils.cleanFilePath("  /path/to/file  ")).isEqualTo("/path/to/file");
        assertThat(ValidationUtils.cleanFilePath("C:\\Windows\\file.txt")).isEqualTo("C:/Windows/file.txt");
        assertThat(ValidationUtils.cleanFilePath("")).isEmpty();
    }

    @Test
    @DisplayName("非法文件名字符检查测试")
    public void testHasInvalidFileNameChars() {
        // 测试合法文件名
        assertThat(ValidationUtils.hasInvalidFileNameChars("normal_file.mp4")).isFalse();
        assertThat(ValidationUtils.hasInvalidFileNameChars("file-with-dashes.avi")).isFalse();

        // 测试非法文件名
        assertThat(ValidationUtils.hasInvalidFileNameChars("file<with>brackets.mp4")).isTrue();
        assertThat(ValidationUtils.hasInvalidFileNameChars("file:with:colons.avi")).isTrue();
        assertThat(ValidationUtils.hasInvalidFileNameChars("file|with|pipes.mkv")).isTrue();

        // 测试边界情况
        assertThat(ValidationUtils.hasInvalidFileNameChars(null)).isTrue();
        assertThat(ValidationUtils.hasInvalidFileNameChars("")).isTrue();
        assertThat(ValidationUtils.hasInvalidFileNameChars("   ")).isTrue();
    }

    @Test
    @DisplayName("验证结果类测试")
    public void testValidationResult() {
        // 测试成功结果
        var success = ValidationUtils.ValidationResult.success();
        assertThat(success.isValid()).isTrue();
        assertThat(success.getLevel()).isEqualTo(ValidationUtils.ValidationLevel.SUCCESS);

        // 测试错误结果
        var error = ValidationUtils.ValidationResult.error("Test error");
        assertThat(error.isValid()).isFalse();
        assertThat(error.getMessage()).isEqualTo("Test error");
        assertThat(error.getLevel()).isEqualTo(ValidationUtils.ValidationLevel.ERROR);

        // 测试警告结果
        var warning = ValidationUtils.ValidationResult.warning("Test warning");
        assertThat(warning.isValid()).isTrue();
        assertThat(warning.getMessage()).isEqualTo("Test warning");
        assertThat(warning.getLevel()).isEqualTo(ValidationUtils.ValidationLevel.WARNING);
        assertThat(warning.hasMessage()).isTrue();
    }
}