package com.example.video.validator;

import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;
import com.example.video.validator.model.ValidationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * 命令行处理器，处理命令行参数并执行验证
 */
public class CommandLineProcessor {
    private static final Logger logger = LoggerFactory.getLogger(CommandLineProcessor.class);
    
    @Parameter(names = {"-f", "--file"}, description = "单个视频文件路径")
    private String videoFile;
    
    @Parameter(names = {"-d", "--directory"}, description = "包含视频文件的目录")
    private String videoDirectory;
    
    @Parameter(names = {"-r", "--recursive"}, description = "递归检查目录中的所有视频文件")
    private boolean recursive = false;
    
    @Parameter(names = {"-h", "--help"}, help = true, description = "显示帮助信息")
    private boolean help = false;
    
    @Parameter(names = {"-g", "--gui"}, description = "启动图形界面模式")
    private boolean guiMode = false;

    /**
     * 处理命令行参数并执行相应操作
     */
    public void process(String[] args) {
        JCommander jCommander = JCommander.newBuilder()
                .addObject(this)
                .build();
        jCommander.setProgramName("video-validator");
        
        try {
            jCommander.parse(args);
            
            if (help || (videoFile == null && videoDirectory == null)) {
                jCommander.usage();
                return;
            }
            
            runValidation();
        } catch (Exception e) {
            logger.error("命令行处理出错", e);
            jCommander.usage();
            System.exit(1);
        }
    }
    
    private void runValidation() throws Exception {
        VideoValidator validator = new VideoValidator();
        List<Path> videoPaths = new ArrayList<>();
        
        // 收集所有需要验证的视频文件路径
        if (videoFile != null) {
            Path path = Paths.get(videoFile);
            if (Files.isRegularFile(path)) {
                videoPaths.add(path);
            } else {
                logger.error("指定的文件不存在或不是常规文件: {}", videoFile);
                System.exit(1);
            }
        }
        
        if (videoDirectory != null) {
            Path dirPath = Paths.get(videoDirectory);
            if (Files.isDirectory(dirPath)) {
                try (Stream<Path> stream = Files.walk(dirPath, recursive ? Integer.MAX_VALUE : 1)) {
                    stream.filter(Files::isRegularFile)
                          .filter(this::isVideoFile)
                          .forEach(videoPaths::add);
                }
            } else {
                logger.error("指定的目录不存在或不是目录: {}", videoDirectory);
                System.exit(1);
            }
        }
        
        if (videoPaths.isEmpty()) {
            logger.info("没有找到需要验证的视频文件");
            return;
        }
        
        logger.info("找到 {} 个视频文件，开始验证...", videoPaths.size());
        
        // 验证每个视频文件并输出结果
        int validCount = 0;
        int invalidCount = 0;
        
        for (Path path : videoPaths) {
            System.out.println("\n=====================================");
            ValidationResult result = validator.validateVideo(path);
            System.out.println(result.toString());
            
            if (result.isValid()) {
                validCount++;
            } else {
                invalidCount++;
            }
        }
        
        // 输出汇总信息
        System.out.println("\n=====================================");
        System.out.println("验证完成:");
        System.out.println("总文件数: " + videoPaths.size());
        System.out.println("有效文件: " + validCount);
        System.out.println("损坏文件: " + invalidCount);
    }
    
    /**
     * 检查是否为视频文件（基于扩展名）
     */
    private boolean isVideoFile(Path path) {
        String fileName = path.getFileName().toString().toLowerCase();
        String[] videoExtensions = {".mp4", ".avi", ".mov", ".mkv", ".flv", ".wmv", ".mpeg", ".mpg", ".webm"};
        
        for (String ext : videoExtensions) {
            if (fileName.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }
}
