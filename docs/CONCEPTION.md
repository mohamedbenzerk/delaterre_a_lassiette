# De la terre à l'assiette — Conception du jeu (version 2 : jeu de dés)

Ce document fixe les règles utilisées par le code, les diagrammes et le plateau.
Si l'équipe change une règle, il faut mettre à jour les diagrammes concernés et `CONTRAT_CODE.md`.

## 0. Pourquoi une version 2 (refonte du 18/12/2026)

La version 1 (cartes « Avance » seulement) était jugée peu jouable : aucune vraie décision, des parties trop longues
et un plateau difficile à lire (trois morceaux séparés). La version 2 garde le thème, les 3 zones, les recettes,
les monstres et la base de données, et change le cœur du jeu :

| Version 1 | Version 2 |
|---|---|
| On avance avec des cartes « Avance 1 à 4 » | On lance **2 dés** et on **choisit** lequel utiliser |
| Plateau en 3 morceaux, boucle de la Ferme | **Un seul chemin** continu Ferme → Route → Cuisine |
| La partie finit quand 3 joueurs sont arrivés (souvent plus de 40 tours) | Le **premier** à l'Assiette gagne (environ 9 tours) |
| Un seul monstre utilisé (Sanglier, 1 chance sur 2) | **Dé des monstres** : Sanglier, Tempête et Rat |
| Interface en Swing classique | Interface entièrement dessinée : animations, sons, effets |

Sources consultées pour la conception (vérifiées) : le cours du prof (*Comment réaliser un jeu vidéo 2D avec Java et Swing*),
*Game Programming Patterns* (R. Nystrom : boucle de jeu, machine à états), easings.net (formules d'animation de R. Penner),
la conférence *Juice it or lose it* (M. Jonasson et P. Purho, retours visuels et sonores), et des articles de conception
de jeux de plateau sur le « lancer et avancer » (donner un choix au joueur : choisir entre deux dés).

## 1. Règles

### Déroulement général
1. **Partie locale** : 2 à 4 joueurs sur le même PC (recettes données automatiquement).
2. **Partie en réseau** : connexion avec un pseudo → salle d'attente (créer ou rejoindre une partie, « Je suis prêt ») →
   l'hôte lance → chacun choisit sa recette → la partie commence.
3. **Fin** : dès qu'un joueur atteint l'Assiette, il gagne. Les autres sont classés selon leur avance.

### Les recettes (4 plats, même difficulté)
| Plat | Ingrédients |
|---|---|
| Tajine | Agneau, Carotte, Pomme de terre, Oignon |
| Couscous | Poulet, Blé, Courgette, Carotte |
| Burger | Bœuf, Blé, Tomate, Oignon |
| Poulet aux légumes | Poulet, Pomme de terre, Courgette, Tomate |

### Le plateau : un chemin de 42 cases
- **Ferme** (17 cases) : Départ, les 9 ingrédients, 2 Pioches, 1 Boue, 1 Raccourci, 2 cases simples et la **Grange** (dernière case).
  Le joueur **ramasse les ingrédients de sa recette en passant dessus** (pas besoin de s'arrêter). Son pion est un fermier.
- **Route** (13 cases) : le pion devient un **camion**. 2 Bouchons, 1 Pioche, 1 Station, 1 Raccourci, 1 Flaque (Boue).
- **Cuisine** (12 cases) : le pion devient un **chef**. Étapes Laver, Couper, Cuire, Dresser (décor), 1 Pioche,
  1 Sol mouillé (Boue), 1 Coup de feu (Station), puis l'**Assiette** (arrivée). Pas besoin de tomber pile dessus.

### Les cases spéciales (effet seulement si on s'arrête dessus, et les effets ne s'enchaînent pas)
| Case | Effet |
|---|---|
| Pioche | +1 carte (si la main n'est pas pleine) |
| Raccourci | avance encore de 3 cases |
| Station / Coup de feu | le joueur rejoue tout de suite |
| Bouchon | le joueur passe son prochain tour |
| Boue / Flaque / Sol mouillé | le joueur recule de 2 cases |

### Un tour de joueur
1. Le joueur peut **jouer 1 carte** (et choisir une cible si c'est une attaque).
2. Il **lance les 2 dés** (bouton ou touche Espace).
3. Il **choisit un dé** : en survolant un dé, le chemin et la case d'arrivée s'allument. Un **double** donne 1 carte.
4. Le pion avance case par case (ingrédients ramassés au passage), puis l'effet de la case d'arrivée s'applique.
5. Joueur suivant (un joueur bloqué passe son tour). Après le dernier joueur : **tour des monstres**.

### Les cartes (2 au départ, 3 au plus en main, 24 dans la pioche)
| Famille | Carte | Nb | Effet |
|---|---|---|---|
| Attaque (rouge) | Sécheresse | 4 | La cible recule de 3 cases |
| Attaque | Panne | 3 | La cible passe son prochain tour |
| Attaque | Vol | 3 | Prends une carte au hasard à la cible |
| Attaque | Appât | 2 | Au prochain tour des monstres, le monstre de sa zone l'attaque (sans dé) |
| Défense (bleu) | Bouclier | 4 | Arrête la prochaine attaque (carte ou monstre) |
| Défense | Épouvantail | 3 | Les monstres ignorent le joueur pendant 2 tours |
| Bonus (jaune) | Turbo | 5 | +2 cases au dé choisi ce tour-ci |

### Les monstres
- Un monstre par zone : **Sanglier** (Ferme, −2 cases), **Tempête** (Route, −3), **Rat** (Cuisine, −2).
- Après chaque tour complet, l'**hôte** lance le **dé des monstres** : 1-2 calme, 3 Sanglier, 4 Tempête, 5 Rat, 6 cible.
- Le monstre désigné attaque le **joueur le plus avancé de sa zone** (s'il y en a un). La face « cible » envoie le monstre
  de la zone du **premier de la course** (cela aide les joueurs en retard).
- Un joueur arrivé ou protégé par un Épouvantail est ignoré. Le Bouclier arrête l'attaque.
- Le monstre court jusqu'à la cible (collision), frappe (secousse de l'écran), puis rentre à son repaire.

### Les points
1er 100 points, 2e 70, 3e 40, 4e 10. En réseau, la table `JOUEUR` compte les parties jouées et les victoires.

## 2. Architecture

- **moteur** : les règles et l'affichage du plateau (modèle du cours : `miseAJour()` puis `rendu()` toutes les 40 ms).
  - Machine à états du tour dans `Jeu` : `ATTENTE → LANCER → CHOIX → DEPLACEMENT → (joueur suivant | MONSTRES) → FIN`.
  - Héritage et polymorphisme : `Case` (11 sortes), `Carte` (7 sortes, méthode patron dans `CarteAttaque`),
    `De` (`DeJoueur`, `DeMonstre`), `Monstre` (`Sanglier`, `Tempete`, `Rat`). Interfaces `Dessinable` et `Animable`.
  - Animations calculées avec le temps réel (`Horloge`) et des fonctions d'interpolation (`Easing`) ;
    effets visuels dans `Effets` (poussière, étincelles, confettis, textes qui montent, secousse).
  - Le pion avance avec une file d'étapes (sauts) : ce qui se passe dans le jeu (ingrédient ramassé…) arrive
    au moment où on le voit à l'écran.
- **ig** : une seule fenêtre (`FenetreDeJeu`, Timer de 40 ms) qui affiche des écrans (`Ecran`) dessinés dans un repère
  1280 x 720 puis mis à l'échelle de l'écran. Boutons et champs de texte dessinés par le jeu (`Bouton`, `ChampTexte`).
- **sql** : inchangé (JDBC, `bd.properties`). Voir `CONTRAT_CODE.md` section 8 pour les échanges entre postes.

## 3. Le plateau (tile mapping)

| Fichier | Contenu |
|---|---|
| `tilemap/tileset.png` | Tuiles de 40 x 40 px, sans doublon (506 tuiles, 20 par ligne) |
| `tilemap/carte_plateau.txt` | 18 lignes x 32 numéros de tuiles = décor de 1280 x 720 px |
| `tilemap/parcours.txt` | Les 42 cases (zone, index, x, y, type, paramètre) + repaires des 3 monstres |

- Le décor est dessiné une seule fois au chargement avec la technique du cours :
  tuile `n` = `tileset.getSubimage((n % 20) * 40, (n / 20) * 40, 40, 40)`.
- L'herbe utilise 4 tuiles qui se raccordent : elles sont réutilisées partout où il n'y a que de l'herbe.
- Les cases sont dessinées par le jeu (classe `Case`, polymorphisme), puis gardées dans la même image.
- Ordre de dessin : décor → cases → chemin prévu → monstres → pions → effets → interface → dés.
- Le décor est fabriqué par le script `outils/generer_plateau.py` (Python : chemin en courbe, champs, rivière, pont, grange, cuisine).

## 4. Diagrammes

| N° | Fichier | Ce qu'il montre | Responsable |
|---|---|---|---|
| 01 | `01_cas_utilisation` | Ce que chaque acteur peut faire | PO |
| 02 | `02_classes_vue_ensemble` | Les 3 packages et leurs liens | SM |
| 03 | `03_classes_moteur` | Les classes du moteur (héritage Case / Carte / De / Monstre) | DevMO |
| 04 | `04_classes_ig_sql` | Les écrans (ig) et l'accès à la base (sql) | DevIG_MONSTER, DevBDD |
| 05 | `05_sequence_salle_attente` | Connexion, partie, lancement | DevBDD |
| 06 | `06_sequence_tour_joueur` | Un tour de joueur (carte, dés, choix, déplacement) et les autres postes | DevMO |
| 07 | `07_sequence_tour_monstre` | Le tour des monstres (dé des monstres, attaque) | DevIG_MONSTER |
| 08 | `08_activite_partie` | Le déroulement complet d'une partie | PO |
| 09 | `09_activite_tour` | Le détail d'un tour de joueur | DevMO |
| 10 | `10_etats_partie` | Les états de la partie et les phases du tour | SM |
| 11 | `11_etats_pion` | Les états d'un pion | DevMO |
| 12 | `12_deploiement` | Les PC clients et le serveur MySQL | SM |
| 13 | `13_MCD` | Modèle conceptuel de la base | DevBDD |
| 14 | `14_MLD` | Modèle logique (tables) | DevBDD |

Les sources (PlantUML et Graphviz) sont dans `diagrammes/sources`.

### MLD (inchangé ; clé primaire en gras, # = clé étrangère)
- JOUEUR (**id_joueur**, pseudo, nb_parties, nb_victoires)
- PARTIE (**id_partie**, nom, etat, ordre_courant, num_tour, date_creation)
- PION (**id_pion**, couleur, ordre, pret, zone, index_case, tours_bloques, protege_carte, tours_epouvantail, cible_appat, rang, score, #id_joueur, #id_partie, #id_recette)
- RECETTE (**id_recette**, nom, image)
- INGREDIENT (**id_ingredient**, nom, type, image)
- COMPOSITION (**#id_recette, #id_ingredient**)
- INVENTAIRE (**#id_pion, #id_ingredient**)
- CARTE (**id_carte**, nom, famille, valeur, description, nb_exemplaires, image)
- MAIN (**#id_pion, emplacement**, #id_carte)
- MONSTRE (**id_monstre**, type, zone, index_case, #id_partie)
- ACTION (**id_action**, num_tour, type, texte, date_action, #id_partie, #id_pion_auteur, #id_monstre, #id_carte, #id_pion_cible)

## 5. Ressources

Voir `RESSOURCES_GRAPHIQUES.md` et `src/resources/LICENCES.txt` (icônes Noto Emoji, polices Fredoka et Nunito, sons fabriqués pour le projet).
