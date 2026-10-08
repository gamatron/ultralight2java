# Build locally without changing user-wide Java, Gradle or Git configuration.
param([Parameter(ValueFromRemainingArguments=$true)][string[]]$GradleArgs)
$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path $PSScriptRoot -Parent
$oldJava = $env:JAVA_HOME
$oldGradle = $env:GRADLE_USER_HOME
$oldCmake = $env:CMAKE
$oldPath = $env:PATH
$buildOnWindows = $env:OS -eq 'Windows_NT'
# Windows environment variable names are case-insensitive, but some launchers can
# expose both PATH and Path. MSBuild rejects that duplicate environment.
Remove-Item Env:Path -ErrorAction SilentlyContinue
$env:Path = $oldPath
try {
    $buildHome = $env:UJR_BUILD_JAVA_HOME
    if (-not $buildHome) {
        $jdk = $null
        if ($buildOnWindows) {
            foreach ($pattern in @('jdk-21*', 'jdk-17*', 'jdk-25*')) {
                $jdk = Get-ChildItem 'C:/Program Files/Eclipse Adoptium' -Directory -Filter $pattern -ErrorAction SilentlyContinue |
                    Sort-Object Name -Descending |
                    Select-Object -First 1
                if ($jdk) { break }
            }
        } else {
            $javaCommand = Get-Command java -ErrorAction SilentlyContinue
            if ($javaCommand) {
                $javaFile = Get-Item -LiteralPath $javaCommand.Source
                $javaPath = if ($javaFile.LinkTarget) { $javaFile.ResolveLinkTarget($true).FullName } else { $javaFile.FullName }
                $buildHome = Split-Path (Split-Path $javaPath -Parent) -Parent
            }
        }
        if ($jdk) { $buildHome = $jdk.FullName }
    }
    $javacRelativePath = if ($buildOnWindows) { 'bin/javac.exe' } else { 'bin/javac' }
    if (-not $buildHome -or -not (Test-Path (Join-Path $buildHome $javacRelativePath))) { throw 'Set UJR_BUILD_JAVA_HOME to a JDK 17 or newer installation.' }
    $env:JAVA_HOME = $buildHome
    $env:GRADLE_USER_HOME = Join-Path $projectRoot '.gradle-user-home'
    $cmakeCandidates = @(
        $env:CMAKE,
        (Join-Path $projectRoot '.tools/python/cmake/data/bin/cmake.exe'),
        'C:/Program Files/CMake/bin/cmake.exe'
    )
    $cmakeCommand = Get-Command cmake -ErrorAction SilentlyContinue
    if ($cmakeCommand) { $cmakeCandidates += $cmakeCommand.Source }
    $env:CMAKE = $cmakeCandidates | Where-Object { $_ -and (Test-Path -LiteralPath $_ -ErrorAction SilentlyContinue) } | Select-Object -First 1
    if (-not $env:CMAKE) { throw 'CMake >= 3.25 is required. Set CMAKE or install into .tools/python using pip.' }
    if ($buildOnWindows) {
        $vswhere = 'C:/Program Files (x86)/Microsoft Visual Studio/Installer/vswhere.exe'
        if (-not (Test-Path $vswhere)) { throw 'Visual Studio C++ Build Tools are required.' }
        $visualStudio = & $vswhere -latest -products '*' -requires Microsoft.VisualStudio.Component.VC.Tools.x86.x64 -property installationPath
        if (-not $visualStudio) { throw 'Install the Visual Studio x64 C++ toolchain and Windows SDK.' }
    }
    $runtimeHome = $env:UJR_RUNTIME_JAVA_HOME
    if (-not $runtimeHome) {
        if ($buildOnWindows) {
            $runtimeJdk = Get-ChildItem 'C:/Program Files/Eclipse Adoptium' -Directory -Filter 'jdk-25*' -ErrorAction SilentlyContinue |
                Sort-Object Name -Descending | Select-Object -First 1
            if ($runtimeJdk) { $runtimeHome = $runtimeJdk.FullName }
        }
    }
    $runtimeArgs = @()
    if ($runtimeHome) { $runtimeArgs = @("-Pujr.runtimeJavaHome=$runtimeHome") }
    if (-not $GradleArgs) { $GradleArgs = @('build', ':examples:ultralight-java-example-glfw:installDist') }
    Push-Location $projectRoot
    try {
        $gradle = if ($buildOnWindows) { './gradlew.bat' } else { './gradlew' }
        & $gradle --no-daemon '-Pujr.nativeReleaseBuild=true' '-Pujr.version=0.1.0-ultralight2.0.0-beta.2' @runtimeArgs @GradleArgs
        if ($LASTEXITCODE -ne 0) { throw "Gradle failed with exit code $LASTEXITCODE" }
    } finally { Pop-Location }
} finally {
    $env:JAVA_HOME = $oldJava
    $env:GRADLE_USER_HOME = $oldGradle
    $env:CMAKE = $oldCmake
    Remove-Item Env:Path -ErrorAction SilentlyContinue
    $env:Path = $oldPath
}
