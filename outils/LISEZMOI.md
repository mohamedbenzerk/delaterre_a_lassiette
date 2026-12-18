# Outils (hors du jeu)

Ces fichiers ne sont pas dans le .jar : ils servent à fabriquer les ressources et à tester.

| Fichier | Rôle |
|---|---|
| `generer_plateau.py` | Dessine le décor du plateau (chemin, champs, rivière, pont, grange, cuisine) et le découpe en tuiles de 40 px : `tileset.png`, `carte_plateau.txt`, `parcours.txt`. |
| `generer_sons.py` | Fabrique les 12 effets sonores (synthèse, aucun son extérieur). |
| `icones_decor/` | Icônes Noto Emoji posées sur le décor (arbres, animaux, objets de cuisine). |
| `apercu/` | `fond_plateau.png` (décor seul, pour les diapos) et `apercu.png` (cases numérotées). |
| `test/BotPoste.java` | Robot qui joue une partie en réseau à la place d'un joueur. |

## Refaire le plateau ou les sons

Python 3 avec `numpy`, `opencv-python`, `pillow` et `cairocffi` :

```
pip install numpy opencv-python pillow cairocffi
python3 outils/generer_plateau.py delaterre_a_lassiette/src/resources/tilemap
python3 outils/generer_sons.py delaterre_a_lassiette/src/resources/sons
```

Pour déplacer des cases : modifier les points `FERME_PTS`, `ROUTE_PTS`, `CUISINE_PTS` (courbe du chemin)
et les listes `FERME`, `ROUTE`, `CUISINE` (sorte de chaque case), puis relancer. Penser à relancer `TestMoteur`.

## Tester une partie réseau avec des robots

1. Créer la base de test (scripts `docs/sql/creation_base.sql` puis `donnees_base.sql`) et remplir `bd.properties`.
2. Compiler le projet (NetBeans : *Clean and Build*), puis compiler le robot :
   `javac -cp build/classes;lib/mariadb-java-client-2.7.6.jar -d build/classes ../outils/test/BotPoste.java`
   (sous Linux ou macOS, remplacer `;` par `:`).
3. Dans 4 terminaux (dans le dossier `delaterre_a_lassiette`) :
   ```
   java -cp build/classes;lib/mariadb-java-client-2.7.6.jar BotPoste hote  Alice echange 1 4
   java -cp build/classes;lib/mariadb-java-client-2.7.6.jar BotPoste invite Bob   echange 2
   java -cp build/classes;lib/mariadb-java-client-2.7.6.jar BotPoste invite Chloe echange 3
   java -cp build/classes;lib/mariadb-java-client-2.7.6.jar BotPoste invite David echange 4
   ```
   (créer d'abord le dossier `echange`). On peut remplacer un robot par le vrai jeu : lancer `FenetreDeJeu`,
   se connecter et rejoindre la partie créée par le robot hôte.
4. Chaque robot affiche `FIN` avec le classement : il doit être identique sur les 4 postes.
