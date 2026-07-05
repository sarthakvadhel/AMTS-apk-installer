param(
    [Parameter(Mandatory=$true)]
    [string]$ExtractedXapkFolder
)

$ErrorActionPreference = "Stop"

$ProjectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$Target = Join-Path $ProjectRoot "app\src\main\assets\splits"

New-Item -ItemType Directory -Force -Path $Target | Out-Null
Get-ChildItem $Target -Filter "*.apk" | Remove-Item -Force

Get-ChildItem $ExtractedXapkFolder -Filter "*.apk" | ForEach-Object {
    Copy-Item $_.FullName -Destination $Target
}

Write-Host "Copied APK splits into $Target"
Get-ChildItem $Target -Filter "*.apk" | Format-Table Name, Length
