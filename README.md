# 视频文件验证器 (Video Validator JavaFX)

[![Java Version](https://img.shields.io/badge/Java-17+-blue.svg)](https://www.oracle.com/java/)
[![Maven](https://img.shields.io/badge/Maven-3.6+-blue.svg)](https://maven.apache.org/)
[![License](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
[![Build Status](https://img.shields.io/badge/Build-Passing-brightgreen.svg)](#)

一个基于JavaFX的专业视频文件验证工具，能够检测视频文件的完整性、解码错误以及潜在的播放问题（如卡帧）。

## ✨ 功能特性

### 🎯 核心功能
- **视频文件完整性验证**: 检测文件是否损坏或不完整
- **解码错误检测**: 识别可能导致播放失败的解码问题
- **卡帧检测**: 检测帧间隔异常，预防播放卡顿
- **批量处理**: 支持文件夹递归扫描和批量验证
- **多格式支持**: MP4, AVI, MOV, MKV, FLV, WMV 等主流视频格式

### 🖥️ 用户界面
- **现代化GUI**: 基于JavaFX的直观用户界面
- **拖拽支持**: 支持拖拽文件和文件夹到界面
- **实时进度**: 显示验证进度和详细状态
- **结果导出**: 验证结果可查看和分析
- **多语言支持**: 中文界面和错误提示

### 🔧 技术特性
- **高性能**: 多线程处理，充分利用系统资源
- **内存优化**: 智能内存管理，支持大文件处理
- **详细日志**: 完整的操作日志和错误追踪
- **配置化**: 通过配置文件自定义检测参数
- **跨平台**: 支持 Windows, macOS, Linux

## 🚀 快速开始

### 系统要求
- **Java**: JDK 17 或更高版本
- **内存**: 建议 4GB 以上
- **存储**: 50MB 可用空间
- **操作系统**: Windows 10+, macOS 10.14+, Ubuntu 18.04+

### 安装步骤

1. **克隆项目**
   ```bash
   git clone https://github.com/your-repo/video-validator-javafx.git
   cd video-validator-javafx
   ```

2. **编译项目**
   ```bash
   mvn clean package
   ```

3. **运行应用**
   ```bash
   # GUI模式（默认）
   java -jar target/video-validator-*-jar-with-dependencies.jar
   
   # 命令行模式
   java -jar target/video-validator-*-jar-with-dependencies.jar --cli
   ```

## 📖 使用指南

### GUI模式

1. **启动应用**: 双击JAR文件或使用命令行启动
2. **选择文件**: 
   - 点击"选择文件"按钮选择单个视频文件
   - 点击"选择文件夹"按钮选择包含视频的文件夹
   - 直接拖拽文件/文件夹到界面
3. **配置选项**: 选择是否递归检查子目录
4. **开始验证**: 点击"开始验证"按钮
5. **查看结果**: 在结果表格中查看验证结果

### 命令行模式

```bash
# 验证单个文件
java -jar video-validator.jar --cli -f /path/to/video.mp4

# 验证文件夹（非递归）
java -jar video-validator.jar --cli -d /path/to/videos

# 验证文件夹（递归）
java -jar video-validator.jar --cli -d /path/to/videos -r

# 显示帮助
java -jar video-validator.jar --cli -h
```

### 配置文件

编辑 `src/main/resources/application.properties` 自定义检测参数：

```properties
# 验证配置
validation.check_points=0.05,0.25,0.5,0.75,0.95
validation.frame_interval_threshold=2.0
validation.frames_per_checkpoint=5
validation.max_file_size_mb=10240

# 性能配置
performance.thread_pool_size=4
performance.memory_threshold_mb=1024

# 支持的视频格式
supported.video.extensions=mp4,avi,mkv,mov,wmv,flv,webm,m4v,3gp,f4v
```

## 🔍 检测原理

### 视频完整性检测
- **容器解析**: 验证视频容器格式的完整性
- **流信息检查**: 检查视频流和音频流的元数据
- **索引验证**: 验证视频文件的索引信息

### 解码错误检测
- **关键帧提取**: 在视频的多个时间点提取关键帧
- **解码测试**: 尝试解码提取的帧，检测解码错误
- **错误统计**: 统计解码错误的频率和位置

### 卡帧检测
- **帧间隔分析**: 分析相邻帧之间的时间间隔
- **异常检测**: 识别异常的帧间隔变化
- **阈值判断**: 基于配置的阈值判断是否存在卡帧问题

## 📊 验证结果说明

| 状态 | 说明 |
|------|------|
| ✅ 有效 | 文件完整，无检测到问题 |
| ❌ 损坏（解码错误） | 存在解码错误，可能影响播放 |
| ⚠️ 异常（可能卡帧） | 检测到帧间隔异常 |
| ❌ 损坏 | 文件严重损坏或格式不支持 |

## 🛠️ 开发指南

### 项目结构

```
src/
├── main/
│   ├── java/com/example/video/validator/
│   │   ├── config/          # 配置管理
│   │   ├── exception/       # 异常定义
│   │   ├── gui/            # GUI组件
│   │   ├── model/          # 数据模型
│   │   ├── util/           # 工具类
│   │   ├── VideoValidator.java      # 核心验证逻辑
│   │   ├── CommandLineProcessor.java # 命令行处理
│   │   └── VideoValidatorApp.java   # 应用入口
│   └── resources/
│       ├── application.properties   # 配置文件
│       ├── logback.xml             # 日志配置
│       └── styles.css              # 界面样式
└── test/                           # 单元测试
```

### 构建和测试

```bash
# 编译
mvn compile

# 运行测试
mvn test

# 打包
mvn package

# 运行集成测试
mvn verify
```

### 代码规范

- 使用Java 17语法特性
- 遵循Google Java Style Guide
- 所有公共方法必须有JavaDoc注释
- 单元测试覆盖率不低于80%
- 使用SLF4J进行日志记录

## 🔧 故障排除

### 常见问题

**Q: 程序无法启动**
- 检查Java版本是否为17+
- 确认PATH环境变量包含Java路径
- 查看控制台错误信息

**Q: 验证速度很慢**
- 调整`performance.thread_pool_size`配置
- 检查系统内存使用情况
- 确认硬盘IO性能

**Q: 某些视频格式不支持**
- 检查`supported.video.extensions`配置
- 确认FFmpeg库是否正确加载
- 查看日志中的错误信息

**Q: 内存不足错误**
- 增加JVM堆内存: `-Xmx4g`
- 调整`validation.max_file_size_mb`限制
- 减少同时处理的文件数量

### 日志文件

- **应用日志**: `logs/application.log`
- **操作日志**: `logs/operations.log`
- **错误日志**: `logs/error.log`

## 🤝 贡献指南

我们欢迎任何形式的贡献！请阅读 [CONTRIBUTING.md](CONTRIBUTING.md) 了解详情。

### 贡献方式
1. Fork 本项目
2. 创建特性分支 (`git checkout -b feature/AmazingFeature`)
3. 提交更改 (`git commit -m 'Add some AmazingFeature'`)
4. 推送到分支 (`git push origin feature/AmazingFeature`)
5. 创建 Pull Request

### 开发环境设置
1. 安装 JDK 17+
2. 安装 Maven 3.6+
3. 安装 Git
4. 克隆项目并导入IDE

## 📄 许可证

本项目采用 MIT 许可证 - 查看 [LICENSE](LICENSE) 文件了解详情。

## 📞 支持与反馈

- **问题报告**: [GitHub Issues](https://github.com/your-repo/video-validator-javafx/issues)
- **功能请求**: [GitHub Discussions](https://github.com/your-repo/video-validator-javafx/discussions)
- **邮件联系**: your-email@example.com

## 🙏 致谢

- [JavaCV](https://github.com/bytedeco/javacv) - FFmpeg Java绑定
- [JavaFX](https://openjfx.io/) - 现代化Java GUI框架
- [SLF4J](http://www.slf4j.org/) - 简单日志门面
- [Maven](https://maven.apache.org/) - 项目管理工具

## 📈 版本历史

查看 [CHANGELOG.md](CHANGELOG.md) 了解版本更新历史。

---

**注意**: 本工具主要用于检测视频文件的技术问题，不能修复损坏的文件。对于重要的视频文件，建议定期备份。