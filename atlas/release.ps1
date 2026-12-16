[CmdletBinding()]
param(
    [Parameter(Mandatory)][ValidateRange(40, 2100000000)][int]$Build,
    [switch]$Publish,
    [string]$Notes
)
$ErrorActionPreference = 'Stop'
Push-Location (Split-Path -Parent $PSScriptRoot)
try {
    $repo = 'MateoDev9/mihon'
    $tag = "atlas-$Build"
    $revision = git rev-parse HEAD
    if ($LASTEXITCODE -or (git status --porcelain)) { throw 'Commit the reviewed changes before packaging Atlas.' }
    $env:ANDROID_HOME = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { "$env:LOCALAPPDATA\Android\Sdk" }
    $tools = Get-ChildItem "$env:ANDROID_HOME\build-tools" -Directory |
        Where-Object { $_.Name -match '^\d+\.\d+\.\d+$' } |
        Sort-Object { [version]$_.Name } -Descending | Select-Object -First 1
    if (!$tools) { throw 'Android build tools are missing.' }
    & .\gradlew.bat check :app:assembleDebug "-PatlasBuild=$Build" -PatlasDistribution=true --max-workers=5
    if ($LASTEXITCODE) { throw 'Atlas checks or packaging failed.' }
    $apk = 'app/build/outputs/apk/debug/app-universal-debug.apk'
    $badging = & "$($tools.FullName)\aapt.exe" dump badging $apk
    if ($LASTEXITCODE -or !($badging -match "^package: name='app\.mihon\.dev' versionCode='$Build' ") -or
        ($badging -match '^application-debuggable')) { throw 'Unexpected app identity, version or debug mode.' }
    $cert = & "$($tools.FullName)\apksigner.bat" verify --print-certs $apk
    if ($LASTEXITCODE -or !($cert -match 'SHA-256 digest: c20eef43fcfb4f3d556a47bbd383e37502e95f31925c126f4a9d2f329d517419$')) {
        throw 'Signing identity differs from the original Atlas installation.'
    }
    $folder = New-Item -Type Directory -Force "app/build/atlas/$tag"
    $asset = Join-Path $folder.FullName 'Mihon-Atlas.apk'
    Copy-Item -LiteralPath $apk -Destination $asset
    Get-FileHash $asset
    if ($Publish) {
        if (!$Notes) { throw 'Provide release notes.' }
        if ((git rev-parse HEAD) -ne $revision -or (git status --porcelain)) { throw 'Source changed during build.' }
        $remote = gh api "repos/$repo/commits/$revision" --jq .sha
        if ($LASTEXITCODE -or $remote -ne $revision) { throw 'Push the tested revision first.' }
        $runs = gh run list -R $repo --commit $revision --json status,conclusion | ConvertFrom-Json
        if ($LASTEXITCODE -or ($runs | Where-Object { $_.status -ne 'completed' -or $_.conclusion -ne 'success' })) {
            throw 'Check GitHub Actions before release.'
        }
        gh release create $tag $asset -R $repo --target $revision --title "Mihon Atlas $Build" --notes $Notes
        if ($LASTEXITCODE) { throw 'Atlas release failed.' }
    }
} finally {
    Pop-Location
}
