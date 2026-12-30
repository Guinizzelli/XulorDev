$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    ./mod.ps1 doctor
    ./mod.ps1 check -Folder examples
    $tests=(Get-ChildItem test -Filter '*.java').FullName
    javac --release 21 -encoding UTF-8 -proc:none -cp build/workshop -d build/tests $tests
    if ($LASTEXITCODE) { throw 'Échec de compilation des tests' }
    $cp='build/workshop'+[IO.Path]::PathSeparator+'build/tests'
    foreach ($case in 'ComponentsTest','ExtensionTest','FrameTest') {
        java '-Djava.awt.headless=true' -cp $cp $case
        if ($LASTEXITCODE) { throw "Échec de $case" }
    }
    foreach ($name in 'Galerie','Journal','Panneaux','Raccourcis','Vitrine') {
        ./mod.ps1 scenario $name -Folder examples -File "scenarios/$($name.ToLowerInvariant()).txt"
    }
    ./mod.ps1 export Panneaux -Folder examples -File build/Panneaux
    $plan=Get-Content build/Panneaux.json -Raw | ConvertFrom-Json -Depth 80
    if (!$plan.layout.body -or !(Test-Path build/Panneaux.html)) { throw 'Export incomplet' }
    Write-Output 'PASS XulorDev'
} finally { Pop-Location }
