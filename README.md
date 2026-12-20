# XSheet Diff

Private source repository for XSheet Diff by Jiekesi. Free to use, closed source.

Compare .xls and .xlsx files in IntelliJ IDEA from Commit or Git Log with Ctrl+D.
The plugin parses workbooks locally in a separate JVM. No Excel installation is required.
It compares cell values, styles, formulas, comments and validation rules. Smart alignment
can reduce noise from contiguous row or column changes. Native previews use temporary
read-only copies. In-memory caching is disabled by default.

## Build and test

Use PowerShell 7, a JDK 21 with java, javac and jar on PATH, and IntelliJ IDEA 2024.3.5
as the compile SDK. Run the following from the repository root.

    ./package.ps1 -IdeaHome /path/to/idea

On macOS, use the Contents directory of the IDEA application bundle. The script
fetches missing worker dependencies from Maven Central, verifies their SHA-256
checksums and runs synthetic workbook tests. Packages are written to build/packages.
Install the ZIP using Settings > Plugins > Install Plugin from Disk.

The plugin ID remains local.excel.diff.viewer for upgrade compatibility. Minimum
IDE build 243. Windows and Linux worker tests passed for 1.0.3. The macOS runtime
and newer IDE interfaces still need manual testing.

## Maintenance

Keep workbooks, private integration tests, compiled binaries, verifier downloads and
local IDE settings out of Git. The dependency lock file lists third-party libraries,
which retain their respective licenses. This repository does not grant redistribution rights.
