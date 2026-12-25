# XSheet Diff changelog

[README](README.md) · [简体中文](CHANGELOG.zh-CN.md)

This history includes builds made before the repository went public. Older entries use the original name, Excel Diff Viewer. A version listed here may not have a downloadable GitHub Release.

## V1.1.0 · Three-way Excel conflict preview

- Compare the left and right workbooks against a read-only base, with color-coded changes and full row details.
- Filter by worksheet or changed items and optionally align shifted cells.
- Export all three originals or confirm one whole workbook in IDEA. Cancel leaves the conflict unresolved.

## V1.0.4 · Source file navigation and Chinese plugin details

- Fixed a read access error during manual and automatic source file navigation, reported on IntelliJ IDEA 2026.1.3.
- Switched the plugin overview and release notes to Simplified Chinese.
- Added the [Apache 2.0 license](LICENSE), [third-party notices](THIRD_PARTY_NOTICES.md) and bilingual [build instructions](BUILD.md). New builds include license files in the ZIP.

## V1.0.3 · XSheet Diff and cross-platform support

- Renamed Excel Diff Viewer to XSheet Diff. Kept the plugin ID and existing settings.
- Fixed parser startup on Linux and macOS by using the platform-specific Java launcher. Updated UTF-8 handling, snapshot permissions and cleanup.
- Removed three deprecated API calls. Plugin Verifier reported compatibility with IDEA 2024.3.5. The parser passed Windows and Linux tests. macOS remains unverified.

## V1.0.2 · English plugin details

- Translated Overview and What's New into English. The comparison controls and output remain in Chinese.

## V1.0.0 · Source navigation and native preview

- Locate the working tree file in the Project tree manually or automatically when opening a diff.
- Switch between the text diff and native tables. Returning or refreshing preserves the selected worksheet and filters.
- Enable smart matching by default in Settings. Added the XD icon and Chinese plugin documentation.
- Set IDEA 2024.3 as the minimum version and removed the upper build limit.

## V0.5.1 · Independent snapshots

- Fixed a native viewer issue where both sides could show the working tree file. Each version now opens from its own read-only temporary copy.

## V0.5.0 · Smart alignment

- Detect contiguous row or column insertions and deletions. Show old and new cell addresses side by side, such as G3 → H3.
- Keep strict address comparison available for ambiguous changes.

## V0.4.0 · Preferences and stability

- Choose file types, comparison features, display defaults and limits on file size, cell count and parsing time.
- Cancel or retry parsing, copy diagnostics or open the native viewer on failure. Added optional in-memory caching, disabled by default.

## V0.3.0 · Worksheet filters and counts

- Switch worksheets, hide unchanged items and refresh the diff.
- Count additions, deletions, modifications and affected worksheets.

## V0.2.0 · Workbook analysis

- Compare cell values and types, formulas, comments, validation rules, drop-down references and defined names.
- Compare merged ranges, hidden rows and columns, sheet visibility, colors and number formats. Group adjacent ranges with identical formatting.

## V0.1.1 · File paths

- Fixed a path handling issue that could cause parsing to fail with InvalidPathException.

## V0.1.0 · First prototype

- Introduced read-only Excel comparisons in IntelliJ IDEA's Commit and Git Log views.
