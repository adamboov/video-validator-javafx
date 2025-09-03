package com.example.video.validator.gui;

import com.example.video.validator.config.AppConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * 视频文件扫描器，用于查找指定目录中的视频文件
 */
public class FileScanner {
    private static final Logger logger = LoggerFactory.getLogger(FileScanner.class);
    
    // 从配置获取支持的视频文件扩展名
    private static final Set<String> VIDEO_EXTENSIONS = AppConfig.getInstance().getSupportedVideoExtensions();
    
    /**
     * 扫描目录中的视频文件
     * @param directory 要扫描的目录
     * @param recursive 是否递归扫描子目录
     * @return 视频文件路径列表
     */
    public static List<Path> scanVideos(Path directory, boolean recursive) {
        List<Path> videoFiles = new ArrayList<>();
        
        if (!Files.exists(directory)) {
            logger.warn("扫描目录不存在: {}", directory);
            return videoFiles;
        }
        
        if (!Files.isDirectory(directory)) {
            logger.warn("路径不是目录: {}", directory);
            return videoFiles;
        }
        
        int maxDepth = recursive ? Integer.MAX_VALUE : 1;
        
        try (Stream<Path> stream = Files.walk(directory, maxDepth)) {
            stream.filter(Files::isRegularFile)
                  .filter(FileScanner::isVideoFile)
                  .filter(FileScanner::isAccessible)
                  .forEach(videoFiles::add);
                  
            logger.info("在目录 {} 中找到 {} 个视频文件（递归: {}）", 
                       directory, videoFiles.size(), recursive);
                       
        } catch (IOException e) {
            logger.error("扫描文件时发生错误: {}", directory, e);
            throw new RuntimeException("扫描文件时发生错误: " + e.getMessage(), e);
        }
        
        return videoFiles;
    }
    
    /**
     * 判断文件是否为视频文件（基于扩展名）
     */
    private static boolean isVideoFile(Path path) {
        if (path == null || path.getFileName() == null) {
            return false;
        }
        
        String fileName = path.getFileName().toString().toLowerCase();
        return AppConfig.isVideoFile(fileName);
    }
    
    /**
     * 检查文件是否可访问
     */
    private static boolean isAccessible(Path path) {
        try {
            return Files.isReadable(path) && Files.size(path) > 0;
        } catch (IOException e) {
            logger.debug("无法访问文件: {}", path, e);
            return false;
        }
    }
}
