package com.example.video.validator;

import com.example.video.validator.config.AppConfig;
import com.example.video.validator.gui.ValidatorGUI;
import com.example.video.validator.util.LoggingUtils;
import javafx.application.Application;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

/**
 * 视频验证器应用程序入口
 */
public class VideoValidatorApp {
    private static final Logger logger = LoggerFactory.getLogger(VideoValidatorApp.class);

    public static void main(String[] args) {
        AppConfig config = AppConfig.getInstance();
        LoggingUtils.logApplicationStart(config.getAppName(), config.getAppVersion());
        
        try {
            logger.info("视频文件验证器启动，参数: {}", Arrays.toString(args));
            
            // 判断是否需要启动GUI模式（默认启动GUI）
            if (args.length > 0 && Arrays.asList(args).contains("--cli")) {
                logger.info("启动命令行模式");
                // 启动命令行模式
                new CommandLineProcessor().process(args);
            } else {
                logger.info("启动JavaFX图形界面模式");
                Application.launch(ValidatorGUI.class, args);
            }
        } catch (Exception e) {
            logger.error("应用程序启动失败", e);
            System.err.println("启动失败: " + e.getMessage());
            System.exit(1);
        } finally {
            LoggingUtils.logApplicationShutdown(config.getAppName());
        }
        
}

}