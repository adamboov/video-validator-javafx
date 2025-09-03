package com.example.video.validator;

import com.example.video.validator.gui.ValidatorGUI;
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
        logger.info("视频文件验证器启动");

        Application.launch(ValidatorGUI.class, args);

//        // 判断是否需要启动GUI模式
//        if (args.length > 0 && Arrays.asList(args).contains("--gui")) {
//            logger.info("启动JavaFX图形界面模式");
//            Application.launch(ValidatorGUI.class, args);
//        } else {
//            logger.info("启动命令行模式");
//            // 保留原有的命令行处理逻辑
//            new CommandLineProcessor().process(args);
//        }
    }
}
