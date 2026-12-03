param([switch]$CompileOnly, [switch]$Test, [switch]$Console)
$ErrorActionPreference = 'Stop'
Push-Location $PSScriptRoot
try {
    # VS Code inherits PATH when it starts. Also look for JDKs installed by IntelliJ.
    $candidates = @($env:JAVA_HOME)
    $onPath = Get-Command javac -ErrorAction SilentlyContinue
    if ($onPath) { $candidates += Split-Path (Split-Path $onPath.Source) }
    $candidates += @(Get-ChildItem "$env:USERPROFILE\.jdks" -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name | Select-Object -ExpandProperty FullName)
    $jdk = $null
    foreach ($candidate in $candidates) {
        if (!$candidate) { continue }
        $compiler = Join-Path $candidate 'bin\javac.exe'
        if (!(Test-Path $compiler)) { continue }
        $version = & $compiler -version 2>&1
        if ("$version" -match 'javac (\d+)' -and [int]$Matches[1] -ge 17) {
            $jdk = $candidate
            break
        }
    }
    if (!$jdk) { throw 'Install JDK 17 or newer and set JAVA_HOME to its folder.' }
    $sources = @(Get-ChildItem src -Filter *.java -Recurse | Select-Object -ExpandProperty FullName)
    if (!$sources) { throw 'No Java source files were found in src.' }
    if ($Test) {
        $sources += @(Get-ChildItem test -Filter *.java -Recurse | Select-Object -ExpandProperty FullName)
    }
    New-Item -ItemType Directory -Force out | Out-Null
    & "$jdk\bin\javac.exe" --release 17 -encoding UTF-8 -d out $sources
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed. See the error above.' }
    # Swing loads the storefront photographs from the classpath in both VS Code and the JAR.
    if (Test-Path 'resources') {
        Copy-Item -Path 'resources\*' -Destination out -Recurse -Force
    }
    if ($Test) {
        & "$jdk\bin\java.exe" -cp out shop.ShopChecks
        if ($LASTEXITCODE -ne 0) { throw 'The acceptance checks failed.' }
        & "$jdk\bin\java.exe" -cp out shop.NativeHomeCheck
        if ($LASTEXITCODE -ne 0) { throw 'The native storefront repaint check failed.' }
    } elseif (!$CompileOnly) {
        $mainClass = if ($Console) { 'shop.ConsoleApp' } else { 'shop.ShopApp' }
        & "$jdk\bin\java.exe" -cp out $mainClass
        if ($LASTEXITCODE -ne 0) { throw 'The application exited with an error.' }
    }
} finally {
    Pop-Location
}
