# XSheet Diff

[English](README.md) · 简体中文 · [构建指南](BUILD.md) · [迭代日志](CHANGELOG.zh-CN.md) · [Apache 2.0](LICENSE)

在 IntelliJ IDEA 中检查提交前的 Excel 改动、追溯 Git 历史，或对照基准版本查看冲突双方的变化。XSheet Diff 在本机解析 .xls 和 .xlsx 文件。

**下载 V1.1.0**  [GitHub](https://github.com/Jiekesi-Wade/xsheet-diff/releases/download/v1.1.0/XSheetDiff-1.1.0.zip) · [Gitee](https://gitee.com/jiekesi123/xsheet-diff/releases/download/v1.1.0/XSheetDiff-1.1.0.zip)

**回退至 V1.0.4**  [GitHub](https://github.com/Jiekesi-Wade/xsheet-diff/releases/download/v1.0.4/XSheetDiff-1.0.4.zip) · [Gitee](https://gitee.com/jiekesi123/xsheet-diff/releases/download/v1.0.4/XSheetDiff-1.0.4.zip)

## 环境要求

- **IDE 与 Java**　需要 IntelliJ IDEA 2024.3（构建号 243）或更高版本。插件使用 IDEA 自带的 Java 运行环境（Java 21 或更高版本），无需另装 JDK，项目仍可使用 Java 8。
- **操作系统**　解析器适配 Windows、Linux 和 macOS，已在 Windows 和 Linux 上测试。Linux 下的完整 IDE 操作流程和 macOS 上的运行情况尚未验证。
- **Git 与文件**　在 Commit 或 Git Log 中查看差异时，请先在 IDEA 中配置 Git 并打开 Git 仓库。支持未加密的 `.xls` 和 `.xlsx` 文件。无需安装 Excel 或 WPS，也无需配置 Git textconv 或修改 `.gitattributes`。原生表格预览需要 IDEA 提供相应的查看器。
- **本地权限**　IDEA 需要能够启动 Java 子进程并读写临时文件。所需版本都在本地时，可离线对比。

## 快速上手

1. 下载上方安装包或按[构建指南](BUILD.md)生成 ZIP。在 Settings → Plugins 的齿轮菜单中选择 Install Plugin from Disk，选中 ZIP，按提示重启。
2. 在 Commit 或 Git Log 中选中工作簿，打开 Show Diff。Windows 默认快捷键为 Ctrl+D。必要时在查看器菜单中选择 XSheet Diff。
3. 选择工作表，勾选**仅看变化**隐藏相同项。当前操作控件和对比结果使用中文。

例如，在 D 列前插入一列后，后续单元格会整体右移。勾选**智能行列匹配**后，可以看到 G3 → H3 这样的地址映射。如果内容也有修改，左右两边仍会显示各自的值。遇到排序、重复表头或多处插入时，建议切回默认的严格坐标模式复核。

## 可以检查哪些变化

- 值与类型、公式、批注、数据验证、合并区域、名称定义、隐藏行列、工作表可见性、颜色和数字格式。
- 新增、删除和修改的项目数。连续格式区域可能合并为一项，因此统计数可能与 IDEA 的文本差异块数不同。
- **定位源文件**会在 Project 项目树选中对应的工作区文件。平台支持时，可通过**原生查看器**并排查看两个版本。返回或刷新后保留筛选条件，工作表仍存在时保留选中状态。

## 查看 Excel 合并冲突

1. 在 Git 冲突列表中选中工作簿，点击 **Merge**。对于支持的二进制合并请求，XSheet Diff 会并排展示左侧版本、只读基准和右侧版本。选择前请核对左右标题，尤其是在 rebase 时。
2. 选择工作表，勾选**仅看变化**。每行标明仅左侧修改、仅右侧修改、双方改动相同或双方改动不同。选中一行可查看完整内容。智能匹配会推断行列移位，并保留实际坐标。
3. **导出三个版本**会在新目录中保存 Left、Base 和 Right 三份文件。取消可保留冲突。确认接受一侧后，IDEA 将使用该侧的**整份工作簿**。筛选只影响预览，不会自动合并单元格。

V1.1.0 已通过 IDEA 2024.3.5 的 Plugin Verifier 检查，并在 Windows 上用实际 cherry-pick 冲突验证了三方预览与筛选。整份接受操作在隔离环境中验证。

## 兼容性与限制

V1.0.4 已通过 IDEA 2024.3.5 的 Plugin Verifier 检查。源文件定位修复已使用 IDEA 2026.1.3 的核心和项目模型 API 编译验证，尚未在该版本的实际界面中验收。V1.0.3 另通过了 2026.2 API 编译检查。

在 Settings → Tools → XSheet Diff 可调整对比选项及限制。每侧默认文件上限 16 MiB，最多扫描 15 万格，解析子进程超时 30 秒。插件不重新计算公式，不覆盖所有视觉细节，不支持加密文件。未发现差异不代表文件逐字节相同。

## 隐私

解析器通过本地 Java 子进程读取工作簿。插件不上传工作簿，不发送使用统计。可选内存缓存默认关闭。原生预览会生成只读临时副本，返回或关闭时尝试清理。程序异常退出或文件被占用时可能残留。反馈问题时请使用模拟数据，隐去真实路径和敏感内容。

## 许可

可按 [Apache License 2.0](LICENSE) 免费使用。随包组件的归属与许可见 [NOTICE](NOTICE) 和[第三方声明](THIRD_PARTY_NOTICES.md)。
