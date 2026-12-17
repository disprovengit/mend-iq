param([Parameter(Mandatory=$true)][ValidateSet('26.1','26.2','26.3')][string]$Version)
$ErrorActionPreference='Stop'
$project=Split-Path $PSScriptRoot -Parent
$cache=Join-Path $env:USERPROFILE '.gradle/caches'
$mcRoot=Join-Path $env:APPDATA '.minecraft'
$runtimeVersion=if($Version -eq '26.1'){'26.1.2'}else{$Version}
$game=Join-Path $mcRoot "versions/$runtimeVersion/$runtimeVersion.jar"
$metadata=Get-Content (Join-Path $mcRoot "versions/$runtimeVersion/$runtimeVersion.json") -Raw | ConvertFrom-Json
$cp=[Collections.Generic.List[string]]::new()
$cp.Add($game)
foreach($library in $metadata.libraries) {
    if($library.rules -and -not ($library.rules | Where-Object {
        $_.action -eq 'allow' -and ($null -eq $_.os -or ($_.os.name -eq 'windows' -and !$_.os.arch))
    })) { continue }
    $path=Join-Path "$mcRoot/libraries" $library.downloads.artifact.path
    if(Test-Path -LiteralPath $path) { $cp.Add($path); continue }
    $group,$artifact,$release=$library.name.Split(':')
    $match=Get-ChildItem "$cache/modules-2/files-2.1/$group/$artifact/$release" -Recurse -Filter (Split-Path $path -Leaf) -ErrorAction SilentlyContinue | Select-Object -First 1
    if($match) { $cp.Add($match.FullName) }
}
foreach($coordinate in @(
    'net.fabricmc/fabric-loader/0.19.3',
    'net.fabricmc/sponge-mixin/0.17.4+mixin.0.8.7',
    'maven.modrinth/modmenu/20.0.3',
    'org.lwjgl/lwjgl-glfw/3.4.1'
)) {
    $match=Get-ChildItem "$cache/modules-2/files-2.1/$coordinate" -Recurse -Filter '*.jar' | Where-Object Name -NotMatch 'natives' | Select-Object -First 1
    if(!$match){throw "Missing $coordinate in Gradle cache"}
    $cp.Add($match.FullName)
}
$build=(New-Item -ItemType Directory -Force "$project/build/ports/$Version").FullName
$apiVersion=@{'26.1'='0.155.5+26.1.2';'26.2'='0.158.0+26.2';'26.3'='0.163.0+26.3'}[$Version]
$apiName="fabric-api-$apiVersion.jar"
$api="$project/build/ports/$apiName"
if(!(Test-Path -LiteralPath $api)) {
    $cached=Get-ChildItem -Path "$cache/modules-2/files-2.1/net.fabricmc.fabric-api/fabric-api/$apiVersion" -Filter $apiName -Recurse -ErrorAction SilentlyContinue | Select-Object -First 1
    if(!$cached){throw "Place $apiName from Fabric Maven in build/ports/"}
    $api=$cached.FullName
}
Add-Type -AssemblyName System.IO.Compression.FileSystem
$zip=[IO.Compression.ZipFile]::OpenRead($api)
try {
    foreach($entry in $zip.Entries) {
        if($entry.Name -match '^fabric-(api-base|lifecycle-events-v1|rendering-v1)-.*\.jar$'){
            $target=Join-Path $build $entry.Name
            [IO.Compression.ZipFileExtensions]::ExtractToFile($entry,$target,$true)
            $cp.Add($target)
        }
    }
} finally { $zip.Dispose() }
$classes=(New-Item -ItemType Directory -Force "$build/classes-$([guid]::NewGuid())").FullName
$bridge=if($Version -eq '26.1'){'26.1'}else{'26.2+'}
$arguments=@('--release','25','-proc:none','-encoding','UTF-8','-cp',($cp -join ';'),'-d',$classes,"$project/ports/$bridge/ScreenBridge.java")
$arguments+=(Get-ChildItem "$project/ports/shared/src/main/java" -Recurse -Filter '*.java').FullName
$argumentFile=Join-Path $build 'javac.args'
[IO.File]::WriteAllLines($argumentFile,($arguments | ForEach-Object {'"'+$_.Replace('\','/')+'"'}))
& javac "@$argumentFile"
if($LASTEXITCODE) { throw "Compilation failed for $Version" }
(New-Item -ItemType Directory -Force "$project/build/libs") | Out-Null
$out="$project/build/libs/mend-iq-1.5.3+$Version.jar"
$resources="$project/src/main/resources"
Copy-Item "$resources/assets" $classes -Recurse
Copy-Item "$project/LICENSE" "$classes/LICENSE_mending_info"
$meta=Get-Content "$resources/fabric.mod.json" -Raw | ConvertFrom-Json
$meta.version="1.5.3+$Version"
$meta.depends.minecraft="~$Version"
$meta.depends.java='>=25'
$meta.depends.fabricloader='>=0.19.3'
[IO.File]::WriteAllText("$classes/fabric.mod.json",($meta|ConvertTo-Json -Depth 8))
[IO.File]::WriteAllText("$classes/mending_info.mixins.json",(Get-Content "$resources/mending_info.mixins.json" -Raw).Replace('JAVA_21','JAVA_25'))
& jar --create --file $out -C $classes .
if($LASTEXITCODE) {throw "Packaging failed for $Version"}
[IO.File]::WriteAllText("$build/classpath.txt",(($cp | Where-Object {$_ -notlike "$build/*"}) -join ';'))
[IO.File]::WriteAllText("$build/api.txt",$api)
Write-Output $out
