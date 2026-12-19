# De la terre à l'assiette

Jeu de plateau et de dés, multijoueur (2 à 4 joueurs, tour par tour), en Java — projet INFO2, SUPMICROTECH-ENSMM.
Récolte les ingrédients de ta recette à la Ferme, livre-les par la Route, cuisine… et sois le premier à servir ton plat !

**Version 2 (18/12/2026)** : 2 dés animés au choix, un seul chemin de 42 cases, cartes attaque/défense/bonus,
3 monstres (Sanglier, Tempête, Rat) et leur dé, interface entièrement redessinée, sons et animations.

## Lancer le jeu

1. NetBeans : *File → Open Project* → `delaterre_a_lassiette`, puis *Run Project* (classe `ig.FenetreDeJeu`).
2. **Partie locale** (2 à 4 joueurs sur un seul PC) : rien à configurer.
3. **Partie en réseau** : copier `bd.properties.exemple` en `bd.properties` et le remplir avec les identifiants
   donnés par l'encadrant. Pour créer ou remettre à zéro la base : clic droit sur `sql/InstallationBase.java`
   → *Run File*, puis taper `OUI` (il exécute `docs/sql/creation_base.sql` puis `docs/sql/donnees_base.sql`).

Commandes dans la partie : clic sur le plateau des dés ou **Espace** pour lancer, survol d'un dé pour voir où il mène,
clic ou **1** / **2** pour le choisir, clic sur une carte pour la jouer (puis sur un adversaire si c'est une attaque).

## Contenu du dépôt

| Dossier / fichier | Contenu |
|---|---|
| `delaterre_a_lassiette/src/moteur` | Règles, plateau (tile mapping), pions, dés, cartes, monstres, animations |
| `delaterre_a_lassiette/src/ig` | Fenêtre et écrans (tout est dessiné par le jeu, mis à l'échelle de l'écran) |
| `delaterre_a_lassiette/src/sql` | Accès à la base de données (JDBC) |
| `delaterre_a_lassiette/src/resources` | Tilemap, icônes, polices, sons, liste des cartes (licences dans `LICENCES.txt`) |
| `delaterre_a_lassiette/bd.properties.exemple` | Modèle des identifiants de la base (copier en `bd.properties`, jamais sur GitHub) |
| `docs/` | Contrat de code, conception, tâches et planning, diagrammes UML, scripts SQL |
| `outils/` | Scripts qui fabriquent le décor et les sons, robot de test réseau |
| `AIDE_DU_PROF/` | Aide fournie par l'encadrant |

## À lire avant de coder

1. `docs/CONCEPTION.md` — les règles de la version 2 et l'architecture
2. `docs/CONTRAT_CODE.md` — les classes, les signatures et les échanges réseau
3. `docs/TACHES_ET_PLANNING.md` — les tâches (issues GitHub) et les sprints

## Tests

- `moteur.TestMoteur` (clic droit → *Run File*) : 76 tests, dont 300 parties jouées automatiquement.
- `sql.TestSQL` : 40 tests sur la base (avec `bd.properties` rempli).
- `outils/test/BotPoste.java` : robots qui jouent une partie à 4 postes (voir `outils/LISEZMOI.md`).

## Règles Git

- `pull` avant de commencer et avant chaque `push`.
- Message de commit avec un tag (`[MOT]`, `[IHM]`, `[SQL]`, `[DOC]`) et le numéro de l'issue (`#12`).
- Avant chaque push : supprimer les fichiers de test, garder des noms de fichiers clairs.
- Java 17 (compatible avec les PC de l'école).
