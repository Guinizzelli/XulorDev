# XulorDev

Bibliothèque Java 21 pour composer des interfaces de mods WAKFU et les tester hors jeu. L’atelier compile les sources, simule les interactions et exporte un aperçu HTML avec son plan JSON. Le SDK fonctionne sans dépendance externe.

Projet communautaire indépendant d’Ankama. L’adaptateur Xulor expérimental cible le client 1.94.3. Ce dépôt ne contient ni client, ni ressources graphiques, ni lanceur de jeu.

## Premier essai

Installer un JDK 21 et PowerShell 7. Depuis la racine du dépôt, ces commandes créent l’aperçu dans `build/Panneaux.html` et exécutent un scénario de confirmation.

```powershell
./mod.ps1 doctor
./mod.ps1 export Panneaux -Folder examples -File build/Panneaux
./mod.ps1 scenario Panneaux -Folder examples -File scenarios/panneaux.txt
```

Le fichier `build/xulor-sdk.jar` contient l’API Java. L’aperçu simule les dimensions, les couleurs et les icônes. Les textures et le comportement de la souris en jeu restent à vérifier.

## Créer un mod

```powershell
./mod.ps1 new Compteur
./mod.ps1 preview Compteur
./mod.ps1 watch Compteur -Seconds 60
```

Remplacer le contenu de `mods/Compteur.java` par cet exemple. Chaque sauvegarde déclenche une recompilation pendant la surveillance. Le compteur utilise le contexte pour garder sa valeur entre les versions.

```java
import sdk.Mod;
import sdk.Context;
import static sdk.UI.*;
import static sdk.Windows.*;

public class Compteur implements Mod {
    private Context ctx;

    public void open(Context context) { ctx = context; }

    public Window build() {
        int n = ctx.number("score", 0);
        return panel("Compteur").width(360)
            .section("Progression", pair("Points", n))
            .actions(primary("Ajouter", () -> ctx.put("score", n + 1)).named("add"),
                     secondary("Effacer", () -> ctx.forget("score")).named("reset"))
            .build();
    }
}
```

```powershell
./mod.ps1 preview Compteur -Clicks add,add,reset
./mod.ps1 export Compteur -File build/Compteur
```

**Exécuter uniquement des sources de confiance.** L’atelier compile et exécute du Java avec les droits de l’utilisateur. Les dossiers de travail `mods/`, `data/` et `build/` sont exclus de Git.

## Exemples

| Exemple | À explorer |
| --- | --- |
| [Panneaux](examples/Panneaux.java) | Répartition de points, fermeture et confirmation |
| [Vitrine](examples/Vitrine.java) | Tableau triable, liste de sélection, notification et boîte de dialogue |
| [Raccourcis](examples/Raccourcis.java) | Barre latérale, inventaire et glisser-déposer local |
| [Galerie](examples/Galerie.java) | Navigation, formulaire, pagination et langues |
| [Journal](examples/Journal.java) | Événements et navigation |
| [Réglages](examples/Reglages.java) | Préférences et profils |

Les modèles de création sont `simple`, `project`, `native`, `hud`, `journal` et `settings`. Utiliser par exemple `./mod.ps1 new MonPanneau -Template native`.

## Mise en page

- [Windows](src/sdk/Windows.java) gère les cadres, les sections, la grille et les actions. `.maxHeight(500)` ajoute un défilement au besoin. `.height(500)` stabilise aussi la hauteur.
- [UI](src/sdk/UI.java) propose `row`, `column`, `cell` et `flex`. Le moteur répartit l’espace et empile les éléments quand ils ne tiennent plus.
- [Components](src/sdk/Components.java) fournit la recherche, les listes, les tableaux et les notifications. Conserver les objets qui ont un état dans les champs du mod.
- [Typography](src/sdk/Typography.java) mesure les textes avec une police locale de secours. `.maxLines(2)` limite le texte et `.fixedLines(2)` réserve deux lignes.

## Vérification

```powershell
./verify.ps1
```

Le script compile les exemples, vérifie les composants et la géométrie, rejoue cinq [scénarios](scenarios) et contrôle les exports. La compilation de l’[adaptateur facultatif](native/README.md) est indépendante.
