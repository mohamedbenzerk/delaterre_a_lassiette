# Package `sql` — explications pour le rapport (DevBDD)

## Installation sur un PC
1. Copier `bd.properties.exemple` en `bd.properties` (même dossier, à côté de `build.xml`) et remplir l'URL de la base, l'utilisateur et le mot de passe. Ce fichier n'est jamais envoyé sur GitHub.
2. Le pilote JDBC est déjà dans `lib/` (`mariadb-java-client-2.7.6.jar`) et déjà déclaré dans NetBeans (Libraries). Il accepte les adresses `jdbc:mysql://` et fonctionne avec un serveur MySQL ou MariaDB.
3. Sur nemrod (réseau de l'école) : clic droit sur `sql/InstallationBase.java` → Run File, puis taper `OUI`.
   Le programme exécute `docs/sql/creation_base.sql` puis `docs/sql/donnees_base.sql` et affiche les nombres
   attendus (9 ingrédients, 4 recettes, 16 compositions, 24 cartes). On peut aussi lancer les deux scripts à la main.
4. Clic droit sur `sql/TestSQL.java` → Run File : le bilan doit afficher « 40 réussis, 0 ratés ».

## Test entre deux PC (BDD-3)
- PC 1 : lancer `TestSQL` avec l'argument `ecrire` (Projet → Properties → Run → Arguments). Il affiche le numéro de la partie créée.
- PC 2 : lancer `TestSQL` avec les arguments `ecouter N` (N = ce numéro). Les messages écrits par le PC 1 s'affichent dans la demi-seconde.

## Les fichiers, en quelques phrases

**creation_base.sql** — Le script supprime d'abord les anciennes tables, dans l'ordre des clés étrangères, puis crée les 11 tables en utf8mb4 (accents). Les tables de référence (recettes, ingrédients, cartes) ont des numéros fixes, les mêmes que dans le moteur. Les tables du jeu (joueurs, parties, pions, actions) ont des numéros automatiques (`AUTO_INCREMENT`). Des contraintes `UNIQUE` empêchent deux pions d'avoir le même ordre dans une partie, et `ON DELETE CASCADE` efface tout ce qui appartient à une partie quand on la supprime.

**donnees_base.sql** — Il remplit les 9 ingrédients, les 4 recettes, leurs 16 compositions et les 7 sortes de cartes de la version 2 (24 cartes en tout). Les noms sont exactement ceux attendus par le moteur, qui reconnaît une carte ou un ingrédient d'après son nom. Le script se termine par des `SELECT` de vérification (9, 4, 16, 24).

**ConnexionBD** — Une seule connexion est ouverte pour tout le jeu, au premier appel de `get()`. Les identifiants sont lus dans `bd.properties`. Si la connexion a été fermée, elle est rouverte. Si le serveur ne répond pas après 5 secondes, `get()` renvoie `null` et affiche un message, sans faire planter le jeu.

**OutilsSQL** (classe interne au package, pas publique) — Elle regroupe le code répété partout : exécuter une requête avec des `?`, lire un nombre ou un texte, récupérer la clé créée par un `INSERT`, afficher une erreur. Toutes les requêtes passent par des `PreparedStatement`, fermés automatiquement par try-with-resources. Une valeur `null` devient `NULL` dans la base avec `setNull(..., Types.INTEGER)`.

**JoueurSQL** — `connecter` cherche le pseudo et crée le joueur s'il n'existe pas. Si deux PC créent le même pseudo au même moment, la base refuse le doublon, et la méthode relit le joueur créé par l'autre PC. `enregistrerResultat` ajoute une partie au joueur, et une victoire s'il est premier.

**PartieSQL** — `creer` ajoute la partie et le pion de l'hôte dans une transaction : soit les deux sont enregistrés, soit aucun (pas de partie sans hôte). `rejoindre` donne au nouveau joueur l'ordre suivant et sa couleur, et refuse une partie pleine ou déjà lancée. `getOrdreCourant` renvoie 0 pendant le tour du monstre et -1 en cas d'erreur, jamais 0.

**PionSQL** — `listerPions` reconstruit les pions complets (position, états, recette, inventaire, main) en seulement 3 requêtes, quel que soit le nombre de joueurs, car elle est appelée toutes les 0,5 s. Les recettes sont chargées une seule fois et gardées en mémoire. Les ingrédients de l'inventaire sont les objets de la recette du pion : c'est ce qui permet au moteur de savoir si le plat est complet. En cas d'erreur, la liste est vide, jamais un pion à moitié chargé.

**CarteSQL** — `catalogue` crée autant d'objets `Carte` que d'exemplaires, soit 24 cartes. `poserDansMain` et `retirerDeMain` écrivent la main ligne par ligne (emplacements 1 à 3). La clé (pion, emplacement) permet d'avoir deux fois la même carte.

**RecetteSQL** — Les 4 recettes et leurs ingrédients sont lus en une seule requête avec deux jointures (RECETTE, COMPOSITION, INGREDIENT), puis regroupés par recette en Java.

**MonstreSQL** — Le moteur enregistre le monstre sous le nom de sa zone : Sanglier (Ferme), Tempête (Route) ou Rat (Cuisine). `initialiser` crée donc les 3 monstres de la partie, une seule fois même si on l'appelle deux fois. `sauvegarder` met à jour la position (ou crée le monstre s'il manquait) ; dans la version 2, l'hôte l'appelle à chaque attaque avec la case de la cible.

**InstallationBase** — Petit programme qui installe ou remet à zéro la base : il lit les deux scripts du dossier `docs/sql`, les découpe en instructions (une instruction finit par `;` en fin de ligne, ce qui suit `--` est un commentaire) et les exécute avec la connexion de `ConnexionBD`. Il demande de taper `OUI` avant de commencer, car `creation_base.sql` efface toutes les tables.

**ActionSQL** — C'est la synchronisation entre les PC : un PC écrit une action, les autres lisent toutes les 0,5 s les actions dont le numéro est plus grand que la dernière déjà lue. Les colonnes vides sont relues comme `null` (et pas 0) grâce à `wasNull()`. Un texte de plus de 255 caractères est coupé avant d'être enregistré.

**TestSQL** — 40 vérifications automatiques pour BDD-1 à BDD-4 (joueur, partie, case d'un pion relue, tour du monstre, actions, main, recette, inventaire, monstres, fin de partie). Toutes les données de test sont effacées à la fin. Les modes `ecrire` et `ecouter` servent au test entre deux PC.

## Version 2 (jeu de dés, 18/12/2026)
- Les tables et les classes du package `sql` ne changent pas.
- `donnees_base.sql` contient les nouvelles cartes : Sécheresse, Panne, Vol, Appât, Bouclier, Épouvantail, Turbo (ids 1 à 7).
  **Il faut réinstaller la base sur nemrod** avec `InstallationBase` (voir « Installation sur un PC »).
- La table `ACTION` reçoit de nouveaux types : `DES` (les 2 dés, texte `"a;b"`), `CHOIX`, `DE_MONSTRE` (face 1 à 6),
  `ATTAQUE_SANGLIER`, `ATTAQUE_TEMPETE`, `ATTAQUE_RAT`, `RECOLTE` (voir `docs/CONTRAT_CODE.md`, section 8).
  `id_pion_auteur` contient le pion du poste qui a écrit la ligne.
- La table `MONSTRE` est mise à jour par l'hôte à chaque attaque (zone et case de la cible).

## Messages de commit
- `[SQL] BDD-1 : scripts de création et de données de la base (docs/sql)`
- `[SQL] BDD-2 : ConnexionBD, JoueurSQL, PartieSQL, PionSQL + pilote JDBC dans lib/`
- `[SQL] BDD-3 : ActionSQL, CarteSQL, tour du monstre (ordre_courant 0)`
- `[SQL] BDD-4 : RecetteSQL, MonstreSQL, PionSQL complet, TestSQL (40 tests)`
- `[SQL] V2-14, V2-15 : InstallationBase (base en un clic) et table MONSTRE remplie pendant la partie`
