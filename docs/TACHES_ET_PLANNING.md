# Tâches et planning — De la terre à l'assiette

Les sprints, les tâches, leurs responsables et leurs dates. Le détail de chaque tâche (objectif, travail à faire, « fini quand »)
est dans son issue GitHub, rangée dans le milestone de son sprint.

## 1. Calendrier

| Sprint | Dates | Milestone GitHub | Objectif |
|---|---|---|---|
| Sprint 0 — Préparation | 11/11 → 17/11 | `Sprint 0` | GitHub prêt, story map, base créée, squelette du projet |
| Sprint 1 — Release 1 | 18/11 → 04/12 | `Sprint 1` | Plateau en tile mapping, pions qui avancent tour par tour, Sanglier qui se déplace, données dans la base |
| Sprint 2 — Version 1 | 07/12 → 18/12 | `Sprint 2` | Jeu complet avec le Sanglier : cartes Attaque/Défense, salle d'attente, 4 PC, classement |
| Sprint 3 — Version 2 | 18/12 → 04/01 | `Sprint 3 — Version 2` | Refonte en jeu de dés : nouveau plateau, 2 dés au choix, 7 cartes, 3 monstres, nouvelle interface |
| Finalisation | 04/01 → 11/01 | `Finalisation` | Version stable, diapos, vidéo, rapports, zip |
| Soutenance | mi-janvier 2027 | — | Sprint review de 30 min + démo |

Réunions prévues (animées par le SM) : planning Sprint 1 le 17/11, review Sprint 1 le 04/12, planning Sprint 2 le 07/12,
review Sprint 2 et planning Sprint 3 le 18/12, review et rétrospective Sprint 3 le 04/01.

## 2. Labels, milestones et commits

- **Labels** : `[PO]` `[SM]` `[SQL]` `[MOT]` `[IHM]` `[DOC]` `bug` `v2`
- **Milestones** : `Sprint 0` (17/11), `Sprint 1` (04/12), `Sprint 2` (18/12), `Sprint 3 — Version 2` (04/01), `Finalisation` (11/01)
- **Commits** : commencer par le tag du package et citer la tâche, par exemple `[MOT] V2-3 Cases spéciales` (règle du prof)

## 3. Tâches terminées avant le Sprint 0

| N° | Responsable | Tâche | Dates |
|---|---|---|---|
| FAIT-1 | Toute l'équipe | Concept et règles du jeu (thème validé) | 01/11 → 11/11 |
| FAIT-2 | Toute l'équipe | Première story map | 01/11 → 02/11 |
| FAIT-3 | Toute l'équipe | Diagrammes UML et base de données | 02/11 → 11/11 |
| FAIT-4 | Toute l'équipe | Tile mapping et ressources graphiques | 02/11 → 11/11 |

## 4. Sprints 0, 1, 2 et Finalisation

| N° | Responsable | Tâche | Début | Fin | Points | Dépend de |
|---|---|---|---|---|---|---|
| SM-1 | SM | Organiser le dépôt GitHub | 11/11 | 13/11 | 2 | — |
| PO-1 | PO | Story map et user stories | 11/11 | 14/11 | 3 | — |
| BDD-1 | DevBDD | Créer la base de données | 12/11 | 17/11 | 3 | — |
| MO-0 | DevMO | Squelette du projet NetBeans (contrat de code) | 11/11 | 14/11 | 2 | — |
| MO-1 | DevMO | Noyau du moteur (en console) | 15/11 | 24/11 | 5 | MO-0 |
| IG-1 | DevIG_MONSTER | Fenêtre de jeu et tile mapping | 12/11 | 21/11 | 5 | — |
| SM-2 | SM | Product backlog et planning du Sprint 1 | 14/11 | 17/11 | 3 | PO-1 |
| BDD-2 | DevBDD | Connexion à la base et premières classes SQL | 16/11 | 24/11 | 5 | BDD-1 |
| MO-2 | DevMO | Tour par tour, parcours complet et récolte | 25/11 | 04/12 | 8 | MO-1 |
| IG-2 | DevIG_MONSTER | Plateau dans la fenêtre et panneau du joueur | 22/11 | 04/12 | 5 | IG-1, MO-1 |
| BDD-3 | DevBDD | Synchronisation entre les postes | 25/11 | 04/12 | 5 | BDD-2 |
| IG-3 | DevIG_MONSTER | Premier monstre : le Sanglier se déplace | 28/11 | 04/12 | 3 | IG-2 |
| PO-2 | PO | Tests d'acceptation de la Release 1 | 30/11 | 04/12 | 3 | MO-2, IG-2 |
| SM-3 | SM | Suivi Scrum des deux sprints | 18/11 | 04/01 | 5 | SM-2 |
| MO-3 | DevMO | Cartes Attaque et Défense | 07/12 | 18/12 | 8 | MO-2 |
| IG-4 | DevIG_MONSTER | Tour du monstre — Version 1 (Sanglier seul) | 07/12 | 18/12 | 5 | IG-3, MO-2 |
| IG-5 | DevIG_MONSTER | Tempête et Rat (fait dans la Version 2 : V2-7) | 18/12 | 18/12 | 5 | IG-4 |
| BDD-4 | DevBDD | Salle d'attente et parties à 4 postes | 07/12 | 18/12 | 8 | BDD-3 |
| SM-4 | SM | Écrans de connexion, de recette et de classement | 07/12 | 18/12 | 3 | IG-2 |
| PO-3 | PO | Tests d'acceptation de la Release 2 | 14/12 | 04/01 | 3 | MO-3, IG-4, BDD-4 |
| MO-4 | DevMO | Intégration finale et correction des bugs | 04/01 | 08/01 | 3 | PO-3 |
| PO-4 | PO | Présentation PO, vidéo de démo et rapport | 04/01 | 11/01 | 5 | PO-3 |
| SM-5 | SM | Présentation SM, bilan et rendu du projet | 04/01 | 11/01 | 5 | SM-3 |
| DEV-1 | DevBDD + DevMO + DevIG_MONSTER | Diapos et rapports des 3 développeurs | 04/01 | 11/01 | 3 | — |

## 5. Sprint 3 — Version 2 (label `v2`)

| N° | Responsable | Tâche | Début | Fin | Résultat dans le dépôt |
|---|---|---|---|---|---|
| V2-1 | PO | Nouvelles règles : jeu de dés | 18/12 | 18/12 | `docs/CONCEPTION.md` |
| V2-2 | DevMO | Nouveau plateau en tile mapping (42 cases) | 18/12 | 18/12 | `Plateau`, `TileMap`, `resources/tilemap`, `outils/generer_plateau.py` |
| V2-3 | DevMO | Cases spéciales (polymorphisme) | 18/12 | 18/12 | `Case` et ses 11 sous-classes |
| V2-4 | DevMO | Dés animés et phases du tour | 18/12 | 18/12 | `De`, `DeJoueur`, `DeMonstre`, `FaceMonstre`, `Jeu.Phase` |
| V2-5 | DevMO | Pions animés, récolte en passant | 18/12 | 18/12 | `Pion` |
| V2-6 | DevMO | Cartes de la version 2 | 18/12 | 18/12 | `Carte` et ses sous-classes, `Pioche`, `resources/cartes/liste_cartes.txt` |
| V2-7 | DevIG_MONSTER | Trois monstres et dé des monstres | 18/12 | 18/12 | `Monstre`, `Sanglier`, `Tempete`, `Rat`, `GestionMonstres` |
| V2-8 | DevIG_MONSTER | Interface dessinée et mise à l'échelle | 18/12 | 18/12 | package `ig` |
| V2-9 | DevIG_MONSTER | Effets visuels et sons | 18/12 | 18/12 | `Effets`, `Easing`, `Horloge`, `Son`, `resources/sons` |
| V2-10 | DevBDD | Données de la base version 2 | 18/12 | 18/12 | `docs/sql/donnees_base.sql`, `TestSQL` |
| V2-11 | DevMO | Réseau : rejouer les coups des autres postes | 18/12 | 18/12 | `Jeu` (voir `CONTRAT_CODE.md`, section 8) |
| V2-12 | SM | Tests de la version 2 | 18/12 | 18/12 | `TestMoteur`, `TestSQL`, `outils/test` |
| V2-13 | SM | Documentation et diagrammes à jour | 18/12 | 18/12 | `README.md`, `docs/` |
| V2-14 | DevBDD | Installation de la base en un clic | 19/12 | 19/12 | `sql/InstallationBase.java` |
| V2-15 | DevBDD | Table `MONSTRE` remplie pendant la partie | 19/12 | 19/12 | `Jeu`, `MonstreSQL` |
| V2-16 | DevBDD | Installer la base version 2 sur nemrod | 21/12 | 04/01 | `TestSQL` : 40 réussis sur la base de l'école |
| V2-17 | PO | Test d'acceptation à 4 PC | 04/01 | 05/01 | Une partie complète à 4 postes, même classement partout |
| V2-18 | Toute l'équipe | Relecture du code de sa partie | 21/12 | 04/01 | Chaque responsable explique ses classes |
| V2-19 | SM | Review et rétrospective du Sprint 3 | 04/01 | 04/01 | Réunion d'équipe |
