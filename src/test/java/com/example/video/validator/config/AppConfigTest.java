package com.example.video.validator.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import static org.assertj.core.api.Assertions.*;

import java.util.Set;

/**
 * AppConfig 单元测试
 */
@DisplayName("应用配置测试")
public class AppConfigTest {

    @Test
    @DisplayName("单例模式测试")
    public void testSingleton() {
        AppConfig instance1 = AppConfig.getInstance();
        AppConfig instance2 = AppConfig.getInstance();
        
        assertThat(instance1).isSameAs(instance2);
    }

    @Test
    @DisplayName("默认配置值测试")
    public void testDefaultValues() {
        AppConfig config = AppConfig.getInstance();
        
        // 测试基本配置
        assertThat(config.getAppName()).isNotEmpty();
        assertThat(config.getAppVersion()).isNotEmpty();
        assertThat(config.getWindowWidth()).isGreaterThan(0);
        assertThat(config.getWindowHeight()).isGreaterThan(0);
        
        // 测试验证配置
        assertThat(config.getFrameIntervalThreshold()).isGreaterThan(0);
        assertThat(config.getFramesPerCheckpoint()).isGreaterThan(0);
        assertThat(config.getMaxFileSizeMB()).isGreaterThan(0);
        
        // 测试检查点配置
        double[] checkPoints = config.getCheckPoints();
        assertThat(checkPoints).isNotEmpty();
        for (double point : checkPoints) {
            assertThat(point).isBetween(0.0, 1.0);
        }
    }

    @Test
    @DisplayName("视频文件扩展名测试")
    public void testVideoExtensions() {
        // 测试常见的视频格式
        assertThat(AppConfig.isVideoFile("test.mp4")).isTrue();
        assertThat(AppConfig.isVideoFile("test.avi")).isTrue();
        assertThat(AppConfig.isVideoFile("test.mkv")).isTrue();
        assertThat(AppConfig.isVideoFile("TEST.MP4")).isTrue(); // 大小写不敏感
        
        // 测试非视频格式
        assertThat(AppConfig.isVideoFile("test.txt")).isFalse();
        assertThat(AppConfig.isVideoFile("test.jpg")).isFalse();
        assertThat(AppConfig.isVideoFile("test")).isFalse();
        
        // 测试边界情况
        assertThat(AppConfig.isVideoFile(null)).isFalse();
        assertThat(AppConfig.isVideoFile("")).isFalse();
        assertThat(AppConfig.isVideoFile("   ")).isFalse();
    }

    @Test
    @DisplayName("配置参数解析测试")
    public void testConfigParsing() {
        AppConfig config = AppConfig.getInstance();
        
        // 测试整数参数
        int windowWidth = config.getInt("gui.window.width", 1000);
        assertThat(windowWidth).isGreaterThan(0);
        
        // 测试双精度参数
        double threshold = config.getDouble("validation.frame_interval_threshold", 2.0);
        assertThat(threshold).isGreaterThan(0);
        
        // 测试不存在的参数（使用默认值）
        int nonExistent = config.getInt("non.existent.key", 999);
        assertThat(nonExistent).isEqualTo(999);
    }

    @Test
    @DisplayName("支持的视频扩展名集合测试")
    public void testSupportedVideoExtensions() {
        Set<String> extensions = AppConfig.getInstance().getSupportedVideoExtensions();
        
        assertThat(extensions).isNotNull().isNotEmpty();
        assertThat(extensions).contains(".mp4", ".avi", ".mkv", ".mov");
        
        // 所有扩展名都应该以点开头且为小写
        for (String ext : extensions) {
            assertThat(ext).startsWith(".");
            assertThat(ext).isEqualTo(ext.toLowerCase());
        }
    }
}