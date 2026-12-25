# XSheet Diff

English · [简体中文](README.zh-CN.md) · [Build guide / 构建指南](BUILD.md) · [Changelog](CHANGELOG.md) · [Apache 2.0](LICENSE)

Review Excel changes in IntelliJ IDEA before committing, browse Git history, or compare both sides of a conflict against their common base. XSheet Diff parses .xls and .xlsx files locally.

**Download V1.1.0**  [GitHub](https://github.com/Jiekesi-Wade/xsheet-diff/releases/download/v1.1.0/XSheetDiff-1.1.0.zip) · [Gitee](https://gitee.com/jiekesi123/xsheet-diff/releases/download/v1.1.0/XSheetDiff-1.1.0.zip)

**Roll back to V1.0.4**  [GitHub](https://github.com/Jiekesi-Wade/xsheet-diff/releases/download/v1.0.4/XSheetDiff-1.0.4.zip) · [Gitee](https://gitee.com/jiekesi123/xsheet-diff/releases/download/v1.0.4/XSheetDiff-1.0.4.zip)

## Runtime requirements

- **IDE and Java** — IntelliJ IDEA 2024.3 (build 243) or later. The plugin uses the bundled IDE runtime (Java 21 or later). No separate JDK is required. Projects can still use Java 8.
- **Operating system** — The parser targets Windows, Linux and macOS. It has been tested on Windows and Linux. The full Linux IDE workflow and operation on macOS remain unverified.
- **Git and files** — To use Commit or Git Log, configure Git in IDEA and open a Git repository. The plugin compares unencrypted `.xls` and `.xlsx` files without Excel, WPS Office, Git textconv or changes to `.gitattributes`. Native table preview requires a compatible viewer in IDEA.
- **Local access** — IDEA must be able to start a Java subprocess and read and write temporary files. Comparison works offline when all versions are available locally.

## Try it

1. Download the plugin ZIP above or [build it](BUILD.md). In Settings → Plugins, open the gear menu, choose Install Plugin from Disk and select the ZIP. Restart if prompted.
2. Select a workbook in Commit or Git Log and open Show Diff (Ctrl+D on the default Windows keymap). Choose XSheet Diff in the viewer menu if needed.
3. Select a worksheet. Enable **仅看变化** (changes only) to hide unchanged entries. The current controls and comparison output are in Chinese.

If a column was inserted before D, many unchanged cells may appear different. Enable **智能行列匹配** (smart alignment) to see mappings such as G3 → H3. If the value changed as well, the diff still shows both values. Use the default address-based comparison to double-check sorting, repeated labels or several insertions.

## What you can review

- Values and types, formulas, comments, validation rules, merged ranges, defined names, hidden rows and columns, sheet visibility, colors and number formats.
- Counts of added, removed and modified items. A formatted range may count as one item. These counts can differ from the number of text diff blocks.
- **定位源文件** selects the corresponding working tree file in Project. **原生查看器** opens both versions in the native viewer when available. Returning or refreshing preserves your filters and worksheet selection when possible.

## Review an Excel conflict

1. In the Git conflicts dialog, select the workbook and click **Merge**. For supported binary merge requests, XSheet Diff shows the left version, the read-only base and the right version. Check the side titles before choosing a version, especially during a rebase.
2. Select a sheet and enable **仅看变化** (changes only). Each row shows whether just one side changed, both made the same change, or both made different changes. Select a row for full details. Smart matching infers shifts and keeps the original addresses visible.
3. **导出三个版本** saves Left, Base and Right in a new folder. Cancel to leave the conflict unresolved, or confirm a side to let IDEA use that **entire workbook**. Filters affect the preview only. There is no automatic cell-level merge.

V1.1.0 passed Plugin Verifier on IDEA 2024.3.5. The three-way preview and filters were tested with a cherry-pick conflict on Windows. Whole-file acceptance was tested in isolation.

## Compatibility and limits

V1.0.4 passed Plugin Verifier on IDEA 2024.3.5. The source file navigation fix compiled against the core and project model APIs from IDEA 2026.1.3. UI testing on that version is still pending. V1.0.3 passed a separate compilation check against the 2026.2 APIs.

Settings → Tools → XSheet Diff controls comparison options and limits. Defaults per side are 16 MiB, 150,000 scanned cells and a 30-second worker timeout. The viewer does not recalculate formulas or compare every visual detail. Encrypted files are unsupported. A clean diff does not prove byte-for-byte equality.

## Privacy

The parser reads workbook bytes through a local Java subprocess. The plugin does not upload workbooks or send analytics. Optional in-memory caching is off by default. Native previews write read-only temporary copies and attempt to delete them on return or disposal. A crash or file lock can leave copies behind. Avoid sharing real workbooks, paths or sensitive data in issue reports.

## License

Free to use under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) and [third-party notices](THIRD_PARTY_NOTICES.md) for bundled software.
