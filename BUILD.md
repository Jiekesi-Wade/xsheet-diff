# Build XSheet Diff / 构建 XSheet Diff

[English overview](README.md) · [中文简介](README.zh-CN.md)

## Requirements / 环境

- PowerShell 7, a full JDK 21 (java, javac, jar) and the IntelliJ IDEA 2024.3.5 installation directory as the compile SDK. No internal project checkout is required.
- 使用 PowerShell 7、完整 JDK 21 和 IDEA 2024.3.5 安装目录。无需业务仓库。编译基线与目标运行版本可以不同。
- Run from the repository root. Use the actual paths on your machine. On macOS, point IdeaHome at the Contents directory. The SDK must contain lib/modules/intellij.platform.vcs.impl.jar.
- 在仓库根目录执行，示例路径请替换为实际路径。macOS 选择应用包内的 Contents 目录。将 java、javac、jar 放到 PATH 或指定 JdkBin。

## PowerShell

~~~powershell
# Windows
./package.ps1 -IdeaHome 'C:/Apps/IntelliJ IDEA 2024.3.5' -JdkBin 'C:/Java/jdk-21/bin'

# Linux
./package.ps1 -IdeaHome '/opt/idea-2024.3.5' -JdkBin '/opt/jdk-21/bin'

# macOS
./package.ps1 -IdeaHome '/Applications/IntelliJ IDEA.app/Contents' -JdkBin "$(& /usr/libexec/java_home -v 21)/bin"
~~~

## Dependencies / 依赖

The first build downloads the 12 pinned worker JARs from Maven Central. Every build checks SHA-256 against dependencies.lock. For an offline build, put the matching JARs in build/deps using their original file names. On a mismatch, inspect the file and restore a trusted copy before retrying. Do not disable verification.

首次构建从 Maven Central 获取锁定版本的 12 个依赖，每次构建均按 dependencies.lock 校验 SHA-256。离线时将同名 JAR 放入 build/deps。校验失败时先核对来源并重新获取可信文件，保留校验步骤。

## Tests and output / 测试与产物

The script compiles the plugin and worker separately and runs ParserTest, AlignmentTest and PlatformTest with synthetic data. It writes build/packages/XSheetDiff-1.0.3.zip only after the tests pass. The version comes from resources/META-INF/plugin.xml. Check the command exit status before using an existing ZIP. No IDE installation or publishing is performed.

脚本分别编译插件和解析器，使用模拟数据执行格式解析、行列匹配和跨进程测试。测试通过后生成 build/packages/XSheetDiff-1.0.3.zip。版本来自 resources/META-INF/plugin.xml。失败时旧包可能仍在，请核对命令结果。脚本不会安装或发布插件。

Install the ZIP intact. Keep the ExcelDiffViewer/lib and worker layout, LICENSE, NOTICE, THIRD_PARTY_NOTICES.md, dependencies.lock and licenses directory together. The internal directory and plugin ID retain their original names for upgrade compatibility.

安装时直接选择 ZIP。分发时保留原目录结构、依赖及许可资料。内部目录名和插件 ID 沿用旧名称，便于升级。
