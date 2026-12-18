# Ressources graphiques et sonores — De la terre à l'assiette (version 2)

Tout est dans **`delaterre_a_lassiette/src/resources`** et chargé avec le `ClassLoader`
(`getClass().getClassLoader().getResource("resources/…")`), comme dans l'exemple du prof :
les fichiers sont donc inclus automatiquement dans le .jar.

| Dossier | Contenu | Utilisé par |
|---|---|---|
| `tilemap/` | `tileset.png` (506 tuiles de 40 x 40), `carte_plateau.txt` (32 x 18 numéros), `parcours.txt` (42 cases + repaires des monstres) | `TileMap`, `Plateau` |
| `icones/` | 55 icônes PNG 128 px : ingrédients, plats, cases, cartes, monstres, pions (fermier, camion, chef), interface | `Images.icone(nom, taille)` |
| `polices/` | Fredoka (titres) et Nunito (texte), avec leur licence OFL | `Polices` |
| `sons/` | 12 effets WAV (dés, pas, ramasser, carte, attaque, monstre, bonus, tour, victoire, clic, raté) | `Son` |
| `cartes/` | `liste_cartes.txt` (cartes de la partie locale, même contenu que la table `CARTE`) | `Pioche` |
| `LICENCES.txt` | Origine et licence de chaque ressource | — |

## Ce qui est dessiné par le code (pas d'image)
- Les **cases** (disque, anneau de couleur, dégradé, icône) : classes `Case`.
- Les **dés** (points, faces des monstres, ombre, rotation) : classes `De`, `DeJoueur`, `DeMonstre`.
- Les **pions** (socle de la couleur du joueur + personnage de la zone) : `Pion`.
- Les **cartes** (bandeau de la famille, icône, nom, effet) : `ig.DessinCarte`.
- Les **effets** (poussière, étincelles, confettis, textes) : `Effets`.

## Refaire le décor ou les sons
```
python3 outils/generer_plateau.py delaterre_a_lassiette/src/resources/tilemap
python3 outils/generer_sons.py delaterre_a_lassiette/src/resources/sons
```
(Python 3 avec numpy, opencv-python, pillow, cairocffi.) Le script du plateau a besoin des icônes Noto Emoji
en 512 px dans `outils/art/512/` (voir `outils/LISEZMOI.md`).

## Important pour la note
Le cours demande la **technique du tile mapping** : le décor est bien dessiné par `TileMap` à partir de
`tileset.png` + `carte_plateau.txt` (tuile `n` → `getSubimage((n % 20) * 40, (n / 20) * 40, 40, 40)`).
