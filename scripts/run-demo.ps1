param([Parameter(ValueFromRemainingArguments=$true)][string[]]$DemoArgs)
$ErrorActionPreference = 'Stop'
$oldJava = $env:JAVA_HOME
$oldOptions = $env:JAVA_OPTS
try {
    $runtimeHome = $env:UJR_RUNTIME_JAVA_HOME
    if (-not $runtimeHome) {
        $javaCommand = Get-Command java -ErrorAction Stop
        $runtimeHome = Split-Path (Split-Path $javaCommand.Source -Parent) -Parent
    }
    $javaExe = Join-Path $runtimeHome 'bin/java.exe'
    if (-not (Test-Path $javaExe)) { throw 'Set UJR_RUNTIME_JAVA_HOME to a current x64 JDK (tested: JDK 25).' }
    $env:JAVA_HOME = $runtimeHome
    $versionText = (& $javaExe --version | Out-String)
    $env:JAVA_OPTS = "$oldOptions -Dfile.encoding=UTF-8"
    if ($versionText -match '^(?:openjdk|java)\s+(\d+)') {
        if ([int]$Matches[1] -ge 24) {
            $env:JAVA_OPTS += ' --enable-native-access=ALL-UNNAMED --sun-misc-unsafe-memory-access=allow'
        }
    }
    $launcher = Join-Path $PSScriptRoot 'bin/ultralight-java-example-glfw.bat'
    if (-not (Test-Path $launcher)) {
        $projectRoot = Split-Path $PSScriptRoot -Parent
        $launcher = Join-Path $projectRoot 'examples/glfw/build/install/ultralight-java-example-glfw/bin/ultralight-java-example-glfw.bat'
    }
    if (-not (Test-Path $launcher)) { throw 'Build the demo first with scripts/build.ps1.' }
    $distributionRoot = Split-Path (Split-Path $launcher -Parent) -Parent
    $env:JAVA_OPTS += ' "-Dujr.ultralightDir=' + (Join-Path $distributionRoot 'ultralight') + '"'
    & $launcher @DemoArgs
    if ($LASTEXITCODE -ne 0) { throw "Demo failed with exit code $LASTEXITCODE" }
} finally {
    $env:JAVA_HOME = $oldJava
    $env:JAVA_OPTS = $oldOptions
}
