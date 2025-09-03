# 贡献指南

感谢您对 Video Validator JavaFX 项目的关注！我们欢迎各种形式的贡献。

## 如何贡献

### 🐛 报告错误

如果您发现了错误，请：

1. 检查 [Issues](../../issues) 确保该错误尚未被报告
2. 使用错误报告模板创建新的 Issue
3. 提供尽可能详细的信息：
   - 操作系统和版本
   - Java 版本
   - 错误重现步骤
   - 预期行为和实际行为
   - 错误截图（如果适用）

### 💡 功能建议

对于新功能建议：

1. 在 Issues 中搜索确保建议尚未提出
2. 创建新的 Feature Request
3. 清楚地描述：
   - 建议的功能
   - 使用场景
   - 可能的实现方案

### 🔧 代码贡献

#### 开发环境搭建

1. **克隆仓库**
```bash
git clone <repository-url>
cd video-validator-javafx
```

2. **安装依赖**
```bash
# 确保安装了 Java 17 和 Maven
mvn clean install
```

3. **运行项目**
```bash
mvn javafx:run
```

#### 代码规范

- **Java 编码规范**：遵循 Google Java Style Guide
- **命名约定**：
  - 类名：PascalCase（如 `VideoValidator`）
  - 方法名：camelCase（如 `validateVideo`）
  - 常量：UPPER_SNAKE_CASE（如 `MAX_FILE_SIZE`）
- **注释**：所有公开方法都应该有 Javadoc 注释
- **代码格式**：使用 4 空格缩进，不使用 Tab

#### 提交代码

1. **Fork 项目**到您的 GitHub 账户
2. **创建新分支**
```bash
git checkout -b feature/your-feature-name
# 或
git checkout -b bugfix/issue-number
```

3. **编写代码**并确保：
   - 代码遵循项目规范
   - 添加必要的单元测试
   - 更新相关文档

4. **测试代码**
```bash
mvn clean test
mvn clean package
```

5. **提交变更**
```bash
git add .
git commit -m "feat: add new validation feature"
# 或
git commit -m "fix: resolve file scanning issue #123"
```

6. **推送到您的 Fork**
```bash
git push origin feature/your-feature-name
```

7. **创建 Pull Request**

#### 提交消息规范

使用 [Conventional Commits](https://www.conventionalcommits.org/) 规范：

```
<type>[optional scope]: <description>

[optional body]

[optional footer(s)]
```

**类型（type）**：
- `feat`: 新功能
- `fix`: 错误修复
- `docs`: 文档更新
- `style`: 代码格式修改
- `refactor`: 代码重构
- `test`: 测试相关
- `chore`: 构建过程或辅助工具的变动

**示例**：
```
feat(gui): add drag and drop support for video files
fix(validator): resolve memory leak in video processing
docs(readme): update installation instructions
```

### 📋 Pull Request 检查清单

提交 PR 前请确保：

- [ ] 代码遵循项目编码规范
- [ ] 添加了必要的单元测试
- [ ] 所有测试都通过
- [ ] 更新了相关文档
- [ ] 提交消息遵循规范
- [ ] PR 描述清楚地说明了变更内容

### 🔍 代码审查

我们的代码审查流程：

1. **自动检查**：CI/CD 流水线会自动运行测试
2. **人工审查**：维护者会审查代码质量和设计
3. **反馈处理**：根据审查意见修改代码
4. **合并**：审查通过后合并到主分支

### 📝 文档贡献

文档同样重要：

- 修正错别字和语法错误
- 改进现有文档的清晰度
- 添加示例和用例
- 翻译文档到其他语言

### 🎨 界面设计

如果您有界面设计经验：

- 改进用户界面设计
- 优化用户体验
- 提供设计建议和原型

### 💬 社区参与

- 回答其他用户的问题
- 参与功能讨论
- 分享使用经验
- 推广项目

## 开发技巧

### 调试技巧

1. **日志调试**：使用 SLF4J 记录调试信息
2. **IDE 调试**：在 IntelliJ IDEA 中设置断点调试
3. **性能分析**：使用 JProfiler 分析性能瓶颈

### 测试策略

1. **单元测试**：测试单个方法的功能
2. **集成测试**：测试组件间的交互
3. **界面测试**：测试 JavaFX 界面功能
4. **性能测试**：测试大文件处理性能

### 常见问题

#### 编译问题
- 确保 Java 版本是 17 或以上
- 检查 Maven 配置是否正确
- 清理并重新构建：`mvn clean compile`

#### 运行时问题
- 检查 JavaFX 模块是否正确配置
- 确保依赖库版本兼容

## 行为准则

请遵循我们的行为准则：

- 🤝 尊重所有贡献者
- 💬 使用包容性语言
- 🎯 专注于项目目标
- 📚 乐于学习和分享
- 🙏 感谢他人的贡献

## 联系方式

如有疑问，请通过以下方式联系：

- 📧 创建 GitHub Issue
- 💬 参与 Discussions
- 📞 发送邮件至项目维护者

---

再次感谢您的贡献！您的参与让这个项目变得更好。 🎉