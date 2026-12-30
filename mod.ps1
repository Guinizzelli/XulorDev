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
./mod.ps1 new MonMod -Template project -Folder 'build/Essais été'
./mod.ps1 list
./mod.ps1 inspect Atelier
./mod.ps1 check [Nom]
./mod.ps1 preview Atelier -Clicks 1,2
./mod.ps1 disable Atelier
./mod.ps1 enable Atelier
./mod.ps1 reload Atelier
./mod.ps1 watch Atelier -Seconds 30
./mod.ps1 export Galerie -Folder examples -File build/galerie
./mod.ps1 scenario Galerie -Folder examples -File scenarios/galerie.txt
./mod.ps1 new MesAtelier -Template native
./mod.ps1 new MesRaccourcis -Template hud
Modèles disponibles : simple, project, journal, settings, native, hud.
Utiliser -Folder pour chaque commande dans un dossier de confiance.
check et preview exécutent les sources. Succès 0, échec 1.
'@
    return
}
if ($Action -notin 'list','check','doctor' -and !$Name) { throw 'Préciser le nom du mod' }
if ($Action -ne 'preview' -and $Clicks.Count) { throw 'Utiliser -Clicks avec preview' }
if ($Action -notin 'preview','export' -and $OpenShortcut) { throw 'Utiliser -OpenShortcut avec preview ou export' }
$dir = $ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Folder)
if ($Action -in 'export','scenario') {
    if (!$File) { throw 'Fichier manquant (-File)' }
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
    if ($LASTEXITCODE) { throw 'Échec de la commande de développement' }
} finally { Pop-Location }
