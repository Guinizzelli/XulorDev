# Adaptateur Xulor expérimental

Ces deux fichiers relient les modèles du SDK aux widgets du client 1.94.3. Les références aux classes du client dépendent de cette version. L’atelier portable ignore ce dossier.

Pour vérifier la compilation avec une installation locale compatible, définir `WAKFU_LIB` sur le répertoire contenant les bibliothèques Java du client. Exécuter depuis la racine du dépôt.

```powershell
./mod.ps1 doctor
$cp = 'build/workshop' + [IO.Path]::PathSeparator + (Join-Path $env:WAKFU_LIB '*')
javac --release 21 -encoding UTF-8 -proc:none -cp $cp -d build/native native/NativeDialog.java native/XulorView.java
```

L’hôte doit fournir la boucle d’interface, le cycle de vie des fenêtres et le chargement du SDK. La compilation seule ne lance aucun client. Les positions des raccourcis, le focus de recherche et les animations nécessitent un contrôle visuel dans un environnement compatible.
