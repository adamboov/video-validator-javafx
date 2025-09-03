package com.example.video.validator;

import com.beust.jcommander.JCommander;
import com.beust.jcommander.Parameter;
import com.example.video.validator.config.AppConfig;
import com.example.video.validator.model.ValidationResult;
import com.example.video.validator.util.ValidationUtils;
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
                printUsage(jCommander);
                return;
            }
            
            runValidation();
        } catch (Exception e) {
            logger.error("命令行处理出错", e);
            System.err.println("错误: " + e.getMessage());
            printUsage(jCommander);
            System.exit(1);
        }
    }
    
    /**
     * 打印使用说明
     */
    private void printUsage(JCommander jCommander) {
        System.out.println("视频文件验证器 v" + AppConfig.getInstance().getAppVersion());
        System.out.println(AppConfig.getInstance().getAppDescription());
        System.out.println();
        jCommander.usage();
        System.out.println();
        System.out.println("使用示例:");
        System.out.println("  java -jar video-validator.jar -f /path/to/video.mp4");
        System.out.println("  java -jar video-validator.jar -d /path/to/videos -r");
        System.out.println("  java -jar video-validator.jar -g  # 启动图形界面");
    }
    
    private void runValidation() throws Exception {
        VideoValidator validator = new VideoValidator();
        List<Path> videoPaths = new ArrayList<>();
        
        // 收集所有需要验证的视频文件路径
        if (videoFile != null) {
            // 验证单个文件
            ValidationUtils.ValidationResult validation = ValidationUtils.validateFilePath(videoFile);
            if (!validation.isValid()) {
                logger.error("文件验证失败: {}", validation.getMessage());
                System.err.println("错误: " + validation.getMessage());
                System.exit(1);
            }
            
            Path path = Paths.get(videoFile);
            if (!AppConfig.isVideoFile(path.getFileName().toString())) {
                logger.error("不支持的文件类型: {}", videoFile);
                System.err.println("错误: 不支持的视频文件类型: " + videoFile);
                System.exit(1);
            }
            
            videoPaths.add(path);
        }
        
        if (videoDirectory != null) {
            // 验证目录
            ValidationUtils.ValidationResult validation = ValidationUtils.validateDirectoryPath(videoDirectory);
            if (!validation.isValid()) {
                logger.error("目录验证失败: {}", validation.getMessage());
                System.err.println("错误: " + validation.getMessage());
                System.exit(1);
            }
            
            Path dirPath = Paths.get(videoDirectory);
            try (Stream<Path> stream = Files.walk(dirPath, recursive ? Integer.MAX_VALUE : 1)) {
                stream.filter(Files::isRegularFile)
                      .filter(this::isVideoFile)
                      .forEach(videoPaths::add);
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
     * 检查是否为视频文件（使用配置的扩展名）
     */
    private boolean isVideoFile(Path path) {
        if (path == null || path.getFileName() == null) {
            return false;
        }
        return AppConfig.isVideoFile(path.getFileName().toString());
    }
}
