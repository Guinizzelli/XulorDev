# Experimental Xulor adapter

These two Java files connect SDK models to native widgets in WAKFU client 1.94.3. The client class names are version-specific. The offline workshop skips this directory.

## Check compilation

Set `WAKFU_LIB` to the directory containing the Java libraries of a compatible local client. Run these commands from the repository root in PowerShell 7.

```powershell
./mod.ps1 doctor
$cp = 'build/workshop' + [IO.Path]::PathSeparator + (Join-Path $env:WAKFU_LIB '*')
javac --release 21 -encoding UTF-8 -proc:none -cp $cp -d build/native native/NativeDialog.java native/XulorView.java
```

The host application must load the SDK, provide the UI event loop, and manage the window lifecycle. Compilation leaves the game closed. Shortcut placement, search focus, and animations still require visual testing in a compatible environment.
