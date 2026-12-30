$ErrorActionPreference='Stop'
Push-Location $PSScriptRoot
try {
    ./mod.ps1 doctor
    ./mod.ps1 check -Folder examples
    $tests=(Get-ChildItem test -Filter '*.java').FullName
    javac --release 21 -encoding UTF-8 -proc:none -cp build/workshop -d build/tests $tests
    if ($LASTEXITCODE) { throw 'Test compilation failed' }
    $cp='build/workshop'+[IO.Path]::PathSeparator+'build/tests'
    foreach ($case in 'ComponentsTest','ExtensionTest','FrameTest') {
        java '-Djava.awt.headless=true' -cp $cp $case
        if ($LASTEXITCODE) { throw "Command failed $case" }
    }
    foreach ($name in 'Gallery','Journal','Panels','Shortcuts','Showcase') {
        ./mod.ps1 scenario $name -Folder examples -File "scenarios/$($name.ToLowerInvariant()).txt"
    }
    ./mod.ps1 export Panels -Folder examples -File build/Panels
    $plan=Get-Content build/Panels.json -Raw | ConvertFrom-Json -Depth 80
    if (!$plan.layout.body -or !(Test-Path build/Panels.html)) { throw 'Incomplete export' }
    Write-Output 'PASS XulorDev'
} finally { Pop-Location }
