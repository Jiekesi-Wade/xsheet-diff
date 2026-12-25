param([Parameter(Mandatory)][string]$IdeaHome,[string]$JdkBin='')
$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
function Invoke-Jdk($name,[string[]]$arguments){
    $exe=if($JdkBin){Join-Path $JdkBin $name}else{$name}
    & $exe @arguments
    if($LASTEXITCODE){throw "$name failed"}
}
$sep=[IO.Path]::PathSeparator
$root="build/run-$([guid]::NewGuid().ToString('N'))"
$target="$root/ExcelDiffViewer"
New-Item -ItemType Directory -Force "$target/lib","$target/worker","$root/classes","$root/worker","$root/tests",build/packages,build/deps | Out-Null
foreach($entry in Get-Content dependencies.lock){
    $path,$hash=$entry.Split(' ')
    $file='build/deps/'+[IO.Path]::GetFileName($path)
    if(!(Test-Path $file)){Invoke-WebRequest "https://repo.maven.apache.org/maven2/$path" -OutFile $file}
    if((Get-FileHash $file).Hash -ne $hash){throw "Checksum mismatch: $file"}
    Copy-Item $file "$target/worker/"
}
foreach($doc in 'LICENSE','NOTICE','THIRD_PARTY_NOTICES.md','dependencies.lock','licenses'){
    Copy-Item -LiteralPath $doc -Destination $target -Recurse
}
$api="$IdeaHome/lib/*$sep$IdeaHome/lib/modules/intellij.platform.vcs.impl.jar"
$worker="$target/worker/*"
$flags=@('-proc:none','-encoding','UTF-8','--release','21')
Invoke-Jdk javac ($flags+@('-cp',$api,'-d',"$root/classes")+(Get-ChildItem src/*.java).FullName)
Invoke-Jdk javac ($flags+@('-cp',$worker,'-d',"$root/worker")+(Get-ChildItem parser/*.java).FullName)
Invoke-Jdk jar @('cf',"$target/lib/ExcelDiffViewer.jar",'-C',"$root/classes",'.','-C','resources','.')
Invoke-Jdk jar @('cf',"$target/worker/worker.jar",'-C',"$root/worker",'.')
$cp="$target/lib/*$sep$worker$sep$api$sep$root/tests"
Invoke-Jdk javac ($flags+@('-cp',$cp,'-d',"$root/tests",'tests/AlignmentTest.java','tests/ParserTest.java','tests/PlatformTest.java','tests/MergeTest.java'))
foreach($test in 'ParserTest','local.excel.AlignmentTest','local.excel.PlatformTest','local.excel.MergeTest'){
    $params=@('-Dlog4j2.statusLoggerLevel=OFF','-cp',$cp,$test)
    if($test -eq 'local.excel.PlatformTest'){$params+="$target/worker"}
    Invoke-Jdk java $params
}
$version=([xml](Get-Content resources/META-INF/plugin.xml -Raw)).'idea-plugin'.version
[IO.Compression.ZipFile]::CreateFromDirectory((Resolve-Path $target).Path,"$PWD/$root/plugin.zip",[IO.Compression.CompressionLevel]::Fastest,$true)
Copy-Item "$root/plugin.zip" "build/packages/XSheetDiff-$version.zip" -Force
