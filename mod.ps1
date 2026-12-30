[CmdletBinding()]
param(
    [Parameter(Position=0)][ValidateSet('help','new','check','preview','list','inspect','reload','enable','disable','doctor','export','scenario','watch')][string]$Action='help',
    [ValidateSet('simple','project','journal','settings','native','hud')][string]$Template='simple',
    [Parameter(Position=1)][string]$Name,
    [string[]]$Clicks = @(),
    [string]$OpenShortcut,
    [string]$File,
    [ValidateRange(1,86400)][int]$Seconds=60,
    [string]$Folder = "$PSScriptRoot/mods"
)
$ErrorActionPreference = 'Stop'
if ($Action -eq 'help') {
    Write-Output @'
./mod.ps1 doctor
./mod.ps1 new MyMod -Template project
./mod.ps1 list
./mod.ps1 inspect MyMod
./mod.ps1 check [Name]
./mod.ps1 preview MyMod -Clicks 1,2
./mod.ps1 disable MyMod
./mod.ps1 enable MyMod
./mod.ps1 reload MyMod
./mod.ps1 watch MyMod -Seconds 30
./mod.ps1 export Gallery -Folder examples -File build/gallery
./mod.ps1 scenario Gallery -Folder examples -File scenarios/gallery.txt
./mod.ps1 new MyPanel -Template native
./mod.ps1 new MyShortcuts -Template hud
Available templates include simple, project, journal, settings, native, hud.
Use -Folder to select a trusted source directory.
check and preview execute source code. Exit codes are 0 for success and 1 for failure.
'@
    return
}
if ($Action -notin 'list','check','doctor' -and !$Name) { throw 'Specify a mod name' }
if ($Action -ne 'preview' -and $Clicks.Count) { throw 'Use -Clicks with preview' }
if ($Action -notin 'preview','export' -and $OpenShortcut) { throw 'Use -OpenShortcut with preview or export' }
$dir = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Folder)
if ($Action -in 'export','scenario') {
    if (!$File) { throw 'Missing file (-File)' }
    $target=$ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($File)
}
Push-Location $PSScriptRoot
try {
    $files = (Get-ChildItem src/sdk -Filter *.java).FullName + (Get-ChildItem src -Filter *.java).FullName
    $digest = ((Get-FileHash -LiteralPath $files).Hash -join '')
    $stamp = 'build/workshop/hash.txt'
    if (!(Test-Path $stamp) -or (Get-Content $stamp -Raw).Trim() -ne $digest -or !(Test-Path build/workshop/Workshop.class) -or !(Test-Path build/xulor-sdk.jar)) {
    javac --release 21 -encoding UTF-8 -proc:none -d build/workshop $files
    if ($LASTEXITCODE) { throw 'Workshop compilation failed' }
    jar --create --date=2025-01-01T00:00:00Z --file build/xulor-sdk.jar -C build/workshop sdk
    if ($LASTEXITCODE) { throw 'SDK packaging failed' }
    Set-Content $stamp $digest
    }
    $cp = (Resolve-Path build/workshop).Path
    $params = @($dir,$Action.ToLowerInvariant())
    if ($Name) { $params += $Name }
    if ($Action -eq 'new') { $params += $Template.ToLowerInvariant() }
    if ($Action -eq 'watch') { $params += $Seconds }
    if ($Action -in 'scenario','export') { $params += $target }
    java '-Djava.awt.headless=true' "-Dxulor.openShortcut=$OpenShortcut" '-Dstdout.encoding=UTF-8' '-Dstderr.encoding=UTF-8' "-Dxulor.sdk=$cp" -cp $cp Workshop @params @Clicks
    if ($LASTEXITCODE) { throw 'Workshop command failed' }
} finally { Pop-Location }
