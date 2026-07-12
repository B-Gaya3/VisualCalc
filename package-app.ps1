# Builds a standalone VisualCalc desktop app (offline, double-click to run).
# Requires: JDK 21 full install (includes jpackage), Maven.
#
# Usage:
#   .\package-app.ps1              portable app folder
#   .\package-app.ps1 -Installer   Windows installer + shortcuts
#   .\package-app.ps1 -DesktopShortcut   also pin to desktop with logo

param(
    [switch]$Installer,
    [switch]$DesktopShortcut
)

$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$appName = "VisualCalc"
$appVersion = "1.0.0"
$mainJar = "$appName-$appVersion.jar"
$inputDir = Join-Path "target" "jpackage-input"
$distDir = Join-Path "target" "dist"
$javafxVersion = "21.0.2"
$logoPng = Join-Path "src\main\resources\images" "logo.png"
$iconPath = Join-Path "src\main\resources\images" "logo.ico"

function Ensure-LogoIco {
    if (Test-Path $iconPath) { return }
    if (-not (Test-Path $logoPng)) {
        Write-Host "Tip: add $logoPng for a custom icon."
        return
    }
    Write-Host "==> Creating logo.ico from logo.png..."
    Add-Type -AssemblyName System.Drawing
    $pngPath = (Resolve-Path $logoPng).Path
    $bmp = New-Object System.Drawing.Bitmap($pngPath)
    $sized = New-Object System.Drawing.Bitmap($bmp, 256, 256)
    $icon = [System.Drawing.Icon]::FromHandle($sized.GetHicon())
    $stream = [System.IO.File]::OpenWrite((Join-Path (Split-Path $pngPath -Parent) "logo.ico"))
    $icon.Save($stream)
    $stream.Close()
    $bmp.Dispose()
    $sized.Dispose()
}

function Stop-VisualCalc {
    Get-Process -Name $appName -ErrorAction SilentlyContinue | Stop-Process -Force
}

Write-Host "==> Compiling $appName..."
Stop-VisualCalc
if (Test-Path $distDir) { Remove-Item $distDir -Recurse -Force }
mvn -q package
if ($LASTEXITCODE -ne 0) { throw "Maven build failed." }

Write-Host "==> Preparing jpackage input folder..."
if (Test-Path $inputDir) { Remove-Item $inputDir -Recurse -Force }
New-Item -ItemType Directory -Path $inputDir | Out-Null

Copy-Item (Join-Path "target" $mainJar) (Join-Path $inputDir $mainJar)

# Use Windows native JavaFX jars only (the small non-win jars are empty stubs).
$m2 = Join-Path $env:USERPROFILE ".m2\repository\org\openjfx"
foreach ($module in @("javafx-base", "javafx-graphics", "javafx-controls")) {
    $winJar = Join-Path $m2 "$module\$javafxVersion\$module-$javafxVersion-win.jar"
    if (-not (Test-Path $winJar)) {
        throw "Missing $winJar. Run 'mvn javafx:run' once to download JavaFX."
    }
    Copy-Item $winJar $inputDir
}

Ensure-LogoIco

$jpackage = Join-Path (Split-Path (Get-Command java).Source) "jpackage.exe"
$jdkHome = Split-Path (Split-Path $jpackage)
if (-not (Test-Path $jpackage)) {
    throw "jpackage.exe not found. Install JDK 21 (full JDK, not JRE only)."
}

Write-Host "Note: If packaging fails, Windows Defender may block jpackage."
Write-Host "      Add an exclusion for this project folder or allow jpackage in Defender."

$jpackageArgs = @(
    "--input", $inputDir,
    "--name", $appName,
    "--main-jar", $mainJar,
    "--main-class", "com.visualcalc.Main",
    "--app-version", $appVersion,
    "--description", "Scientific Calculator and Graph Visualizer",
    "--vendor", "VisualCalc",
    "--dest", $distDir,
    "--runtime-image", $jdkHome,
    "--java-options", "--module-path=`$APPDIR",
    "--java-options", "--add-modules=javafx.controls,javafx.graphics"
)

if (Test-Path $iconPath) {
    $jpackageArgs += @("--icon", (Resolve-Path $iconPath).Path)
}

if ($Installer) {
    Write-Host "==> Creating Windows installer (.exe)..."
    $jpackageArgs += @("--type", "exe", "--win-menu", "--win-shortcut", "--win-dir-chooser")
} else {
    Write-Host "==> Creating portable app folder..."
    $jpackageArgs += @("--type", "app-image")
}

Write-Host "==> Running jpackage (may take 1-2 minutes)..."
& $jpackage @jpackageArgs
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

$exePath = Join-Path $distDir "$appName\$appName.exe"
$runtimeJava = Join-Path $distDir "$appName\runtime\bin\java.exe"
if (-not (Test-Path $exePath)) { throw "Expected app not found: $exePath" }
if (-not (Test-Path $runtimeJava)) { throw "Broken package: missing runtime\bin\java.exe. Rebuild failed." }

Write-Host ""
Write-Host "Done! App: $exePath"

if ($DesktopShortcut -or $Installer) {
    $desktop = [Environment]::GetFolderPath("Desktop")
    $shortcutPath = Join-Path $desktop "$appName.lnk"
    $WshShell = New-Object -ComObject WScript.Shell
    $shortcut = $WshShell.CreateShortcut($shortcutPath)
    $shortcut.TargetPath = (Resolve-Path $exePath).Path
    $shortcut.WorkingDirectory = Split-Path (Resolve-Path $exePath).Path -Parent
    $shortcut.Description = "VisualCalc"
    if (Test-Path $iconPath) {
        $shortcut.IconLocation = "$((Resolve-Path $iconPath).Path),0"
    }
    $shortcut.Save()
    Write-Host "Desktop shortcut: $shortcutPath"
}

if ($Installer) {
    Write-Host "Installer: $distDir\$appName-$appVersion.exe"
} else {
    Write-Host "Double-click VisualCalc.exe or run: .\package-app.ps1 -DesktopShortcut"
}
