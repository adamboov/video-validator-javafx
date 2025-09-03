package com.example.video.validator.gui;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * 视频文件扫描器，用于查找指定目录中的视频文件
 */
public class FileScanner {
    // 支持的视频文件扩展名
    private static final String[] VIDEO_EXTENSIONS = {
        ".mp4", ".avi", ".mov", ".mkv", ".flv", ".wmv", 
        ".mpeg", ".mpg", ".webm", ".m4v", ".rmvb", ".3gp"
    };
    
    /**
     * 扫描目录中的视频文件
     * @param directory 要扫描的目录
     * @param recursive 是否递归扫描子目录
     * @return 视频文件路径列表
     */
    public static List<Path> scanVideos(Path directory, boolean recursive) {
        List<Path> videoFiles = new ArrayList<>();
        
        try (Stream<Path> stream = Files.walk(directory, recursive ? Integer.MAX_VALUE : 1)) {
            stream.filter(Files::isRegularFile)
                  .filter(FileScanner::isVideoFile)
                  .forEach(videoFiles::add);
        } catch (IOException e) {
            throw new RuntimeException("扫描文件时发生错误", e);
        }
        
        return videoFiles;
    }
    
    /**
     * 判断文件是否为视频文件（基于扩展名）
     */
    private static boolean isVideoFile(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        for (String ext : VIDEO_EXTENSIONS) {
            if (fileName.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }
}
