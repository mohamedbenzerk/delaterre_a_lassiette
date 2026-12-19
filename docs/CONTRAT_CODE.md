# Contrat de code — De la terre à l'assiette (version 2 : jeu de dés)

Ce fichier dit **ce que fait chaque classe**, **les signatures publiques** à respecter et **comment les postes se parlent** en réseau.
Version 2 du 18/12/2026 : refonte du jeu (2 dés, nouveau plateau, nouvelles cartes, 3 monstres, nouvelle interface), faite avec l'accord de toute l'équipe.

**Règle d'or : on ne change pas une signature de ce fichier seul.** On en parle d'abord à l'équipe, puis on met ce fichier à jour dans le même commit.

---

## 1. Le projet

- Projet NetBeans : `delaterre_a_lassiette` (Java with Ant), dépôt GitHub `mohamedbenzerk/delaterre_a_lassiette`.
- Classe principale : `ig.FenetreDeJeu`. Option de lancement : `--local 2|3|4` pour aller directement à une partie locale.
- Java **17**, fichiers en UTF-8.

```
delaterre_a_lassiette/
├── lib/                      pilote JDBC (mariadb-java-client-2.7.6.jar)
├── bd.properties             identifiants de la base (JAMAIS sur GitHub)
├── bd.properties.exemple     modèle sans mot de passe
└── src/
    ├── moteur/               règles, plateau, dés, cartes, monstres, animations
    ├── ig/                   fenêtre et écrans (tout est dessiné par le jeu)
    ├── sql/                  accès à la base (JDBC)
    └── resources/            tilemap, icônes, polices, sons, liste des cartes
outils/                       scripts qui fabriquent le décor et les sons + outils de test
```

## 2. Règles communes

1. **Pas de SQL en dehors du package `sql`.** Pas de `JFrame` / `JPanel` en dehors du package `ig`. Le moteur dessine avec `Graphics2D` (comme dans le cours).
2. Tout est dessiné dans un **repère logique de 1280 x 720** ; `FenetreDeJeu` agrandit ou réduit l'image selon l'écran.
3. Les ressources sont lues depuis `src/resources` avec le `ClassLoader` (`Images.charger`, `Images.icone`, `Polices`, `Son`).
4. Noms en français, `camelCase`, classes en `MajusculeAuDebut`, constantes en `MAJUSCULES`. JavaDoc sur chaque classe et chaque méthode publique.
5. Les erreurs SQL sont attrapées **dans** `sql` (message en console) : le jeu ne plante pas.
6. Tests console : `moteur.TestMoteur` (sans base, 76 tests) et `sql.TestSQL` (avec la base, 40 tests).
7. Git : `pull` → travail → `commit` avec tag (`[MOT]`, `[IHM]`, `[SQL]`, `[DOC]`) et numéro d'issue (`#12`) → `pull` → `push`. Jamais de `bd.properties` sur GitHub.

## 3. Qui suit quoi (version 2)

La refonte a été codée par DevMO (intégrateur). Chaque rôle reste responsable de sa partie : il la relit, la présente et la corrige.

| Package | Classes | Responsable |
|---|---|---|
| moteur | `Jeu`, `Plateau`, `Pion`, `Pioche`, `Horloge`, `Easing`, `Effets`, `Images`, `Polices`, `Son`, `TestMoteur` | DevMO |
| moteur | `Case` + `CaseSimple`, `CaseDepart`, `CaseIngredient`, `CasePioche`, `CaseGrange`, `CaseArrivee`, `CaseEvenement` (`CaseBouchon`, `CaseRaccourci`, `CaseStation`, `CaseBoue`) | DevMO |
| moteur | `Carte` + `CarteAttaque` (`CarteSecheresse`, `CartePanne`, `CarteVol`, `CarteAppat`), `CarteDefense` (`CarteBouclier`, `CarteEpouvantail`), `CarteTurbo` | DevMO |
| moteur | `De`, `DeJoueur`, `DeMonstre`, `FaceMonstre` | DevMO |
| moteur | `TileMap`, `Monstre`, `Sanglier`, `Tempete`, `Rat`, `GestionMonstres` | DevIG_MONSTER |
| ig | `FenetreDeJeu`, `Ecran`, `Composant`, `Bouton`, `ChampTexte`, `Theme`, `DessinCarte`, `EcranJeu`, `EcranAccueil`, `EcranRegles`, `EcranConnexion`, `EcranSalleAttente`, `EcranChoixRecette`, `EcranClassement` | DevIG_MONSTER |
| sql | `ConnexionBD`, `OutilsSQL`, `JoueurSQL`, `PartieSQL`, `PionSQL`, `CarteSQL`, `RecetteSQL`, `MonstreSQL`, `ActionSQL`, `LigneAction`, `TestSQL`, `InstallationBase` | DevBDD |
| docs/sql | `creation_base.sql` (inchangé), `donnees_base.sql` (nouvelles cartes) | DevBDD |

## 4. Règles du jeu (résumé)

Détail dans `docs/CONCEPTION.md`.

- Parcours unique de 42 cases : **Ferme** (17 cases, dont la Grange) → **Route** (13) → **Cuisine** (12, la dernière est l'**Assiette**).
- À son tour, le joueur peut jouer **1 carte**, puis il lance **2 dés** et **choisit** celui qui le fait avancer. Un double donne une carte.
- Les ingrédients de sa recette sont **ramassés en passant** sur leur case.
- Cases spéciales (effet seulement si on s'y arrête, sans enchaînement) : Pioche (+1 carte), Raccourci (+3), Station (rejoue), Bouchon (passe son prochain tour), Boue (−2).
- Main de 3 cartes au plus, 2 au départ. Cartes : Sécheresse (−3), Panne (passe un tour), Vol (prend une carte), Appât (attire le monstre de sa zone), Bouclier (arrête la prochaine attaque), Épouvantail (monstres ignorés 2 tours), Turbo (+2 au dé).
- Après chaque tour complet : **dé des monstres** (faces : calme, calme, Sanglier, Tempête, Rat, cible). Le monstre attaque le plus avancé de sa zone (Sanglier −2, Tempête −3, Rat −2). La face « cible » envoie le monstre de la zone du premier de la course.
- Le premier à l'Assiette gagne (100 points). Les autres sont classés selon leur avance (70, 40, 10).

## 5. Signatures — package `moteur`

```java
public interface Dessinable { void rendu(Graphics2D contexte); }
public interface Animable   { void miseAJour(); boolean estEnMouvement(); }

public enum Zone { FERME, ROUTE, CUISINE;  String getNom(); String getIconePion(); Color getCouleurCase(); }
public enum TypeIngredient { LEGUME, CEREALE, VIANDE }
public enum FaceMonstre { CALME, SANGLIER, TEMPETE, RAT, CIBLE;  static FaceMonstre deValeur(int); String getIcone(); String getAnnonce(); }

public class Ingredient {
    public Ingredient(int id, String nom, TypeIngredient type)
    int getId(); String getNom(); TypeIngredient getType(); String getCode(); String getNomIcone()
    static String versCode(String nom)          // "Bœuf" -> "BOEUF" (sans accent ni espace)
}
public class Recette {
    public Recette(int id, String nom, List<Ingredient> ingredients)
    int getId(); String getNom(); String getNomIcone(); List<Ingredient> getIngredients(); Ingredient trouver(Ingredient)
}

// --- Plateau et cases
public final class Plateau implements Dessinable {          // 1280 x 720
    public Plateau()                                         // lit tilemap/carte_plateau.txt, tileset.png, parcours.txt
    int nbCases(); int nbCases(Zone); int getIndexArrivee(); Case getCase(int indexGlobal); Case getCase(Zone, int)
    int indexGlobal(Zone zone, int index); List<Case> getCases(); Case caseSous(double x, double y)
    Ingredient getIngredient(String code); Collection<Ingredient> getIngredients(); Point getReposMonstre(String type)
    BufferedImage getImage(); TileMap getTileMap(); void dessinerChemin(Graphics2D, int depuis, int jusqua, Color)
}
public abstract class Case implements Dessinable {
    Zone getZone(); int getIndex(); int getIndexGlobal(); int getX(); int getY(); int getRayon()
    abstract String getNomIcone(); abstract String getEtiquette(); abstract String getDescription()
    Color getCouleur(); Color getCouleurAnneau()
    void traverser(Pion pion, Jeu jeu)    // à chaque case passée en avançant (ingrédients, arrivée)
    void appliquer(Pion pion, Jeu jeu)    // case où le pion s'arrête après le dé
}
// CaseSimple, CaseDepart, CaseIngredient, CasePioche, CaseGrange, CaseArrivee,
// CaseEvenement (abstraite, fabrique creer(type, …)) -> CaseBouchon, CaseRaccourci, CaseStation, CaseBoue

// --- Pion
public class Pion implements Dessinable, Animable {
    public Pion(int id, String pseudo, String couleur, int ordre)   // couleur : "BLEU", "ROUGE", "VERT", "JAUNE"
    int getId(); String getPseudo(); String getCouleur(); Color getCouleurAffichage(); int getOrdre()
    Zone getZone(); int getIndexCase(); void setPosition(Zone, int); void setPlateau(Plateau)
    int getPosition(); void placer(int indexGlobal); Case getCase(); int progression(); boolean estFini()
    Recette getRecette(); void setRecette(Recette); List<Ingredient> getInventaire(); void ajouterIngredient(Ingredient)
    boolean aBesoinDe(Ingredient); boolean aTousLesIngredients(); List<Carte> getMain()
    // colonnes de la table PION : getToursBloques/setToursBloques, isProtegeCarte/setProtegeCarte,
    // getToursEpouvantail/setToursEpouvantail, isCibleAppat/setCibleAppat, isPret/setPret, getRang/setRang, getScore/setScore
    void copierEtat(Pion source)                              // état relu dans la base (sauf la position)
    void sauter(int indexGlobal, boolean recul, Runnable aLArrivee); void attendre(long ms); void executer(Runnable)
    void encaisserCoup(); void setActif(boolean); void setDecalage(double dx, double dy, double echelle)
    double getXAffiche(); double getYAffiche()
}

// --- Cartes (une par tour, avant les dés)
public abstract class Carte {
    static Carte creer(int id, String nom, String famille, int valeur)   // d'après le nom, sans accents
    int getId(); String getNom(); int getValeur(); abstract String getFamille()  // "ATTAQUE", "DEFENSE", "MOUVEMENT"
    abstract String getNomFamille(); abstract Color getCouleur(); abstract String getNomIcone(); abstract String getDescription()
    abstract boolean necessiteCible(); abstract void appliquer(Pion joueur, Pion cible, Jeu jeu)
}
// CarteAttaque (méthode patron : le Bouclier de la cible est vérifié une fois, puis effet(...))
//   -> CarteSecheresse, CartePanne, CarteVol, CarteAppat
// CarteDefense -> CarteBouclier, CarteEpouvantail ;  CarteTurbo (famille MOUVEMENT)
public class Pioche {
    public Pioche(List<Carte> catalogue); public Pioche(List<Carte> catalogue, Random hasard)
    static Pioche creerPiocheLocale(Random hasard); int taille(); Carte tirer(); Carte creerCarte(int id)
}

// --- Dés
public abstract class De implements Animable, Dessinable {
    void lancer(int valeurFinale, double x0, double y0, double x1, double y1, double taille)
    void glisserVers(double x, double y, double taille); void poser(int valeur, double x, double y, double taille)
    int getValeur(); boolean contient(double x, double y); void setSurvole/setChoisi/setGrise/setVisible(boolean)
    protected abstract void dessinerFace(Graphics2D g, int face, double cote)
}
// DeJoueur (points, bord de la couleur du joueur), DeMonstre (icônes des faces, getFace())

// --- Monstres
public abstract class Monstre implements Dessinable, Animable {
    Zone getZone(); abstract String getType(); abstract String getNom(); abstract String getIcone()
    abstract int getRecul(); abstract String getVerbe(); void attaquer(double x, double y, Runnable aLImpact)
}
// Sanglier (Ferme, -2), Tempete (Route, -3), Rat (Cuisine, -2)
public class GestionMonstres implements Dessinable, Animable {
    public GestionMonstres(Plateau); List<Monstre> getMonstres(); Monstre getMonstre(Zone); Monstre getMonstre(String type)
    Pion choisirCible(FaceMonstre face, List<Pion> pions); Pion cibleAppat(List<Pion> pions); static boolean attaquable(Pion)
}

// --- Partie
public final class Jeu {
    enum Phase { ATTENTE, LANCER, CHOIX, DEPLACEMENT, MONSTRES, FIN }
    public Jeu(int nbJoueurs)                      // partie locale (2 à 4 joueurs sur un PC)
    public Jeu(int nbJoueurs, Random hasard)       // partie locale pour les tests
    public Jeu(int idPartie, int idPionLocal)      // partie en réseau (tout est lu dans la base)
    void miseAJour(); void rendu(Graphics2D); void renduDes(Graphics2D)
    // actions du joueur (refusées si ce n'est pas le moment)
    boolean jouerCarte(Carte carte, Pion cible); boolean lancerDes(); boolean choisirDe(int index)
    void setDeSurvole(int index); int deSous(double x, double y); int arriveeAvecDe(int index)
    // état pour l'interface
    List<Pion> getPions(); Pion getPionLocal(); Pion getPionCourant(); Plateau getPlateau(); Phase getPhase()
    int getNumTour(); int getIdPartie(); boolean estEnReseau(); List<String> getJournal(); List<Annonce> getAnnonces()
    Banniere getBanniere(); CarteEnJeu getCarteEnJeu(); int getBonusDe(); DeJoueur[] getDes(); boolean carteDejaJouee()
    List<Pion> getClassement(); List<Pion> getCiblesPossibles(); boolean estHote(); boolean animationEnCours()
    boolean estMonTour(); boolean estEnChoix(); boolean estTermine()
    // effets appelés par les cases et les cartes
    void ramasser(Pion, Ingredient, Case); void donnerCarte(Pion, String raison); void avancerBonus(Pion, int, String)
    void reculerPion(Pion, int, String); void bloquer(Pion, int, String); void rejouer(Pion, String)
    void volerCarte(Pion joueur, Pion cible); void ajouterBonusDe(int); void arriver(Pion); void annoncer(String texte, String icone)
    static double[] positionDeDansPlateau(int index); static final int[] PLATEAU_DES; static final int TAILLE_MAIN = 3
}

// --- Outils
public final class Horloge { static long maintenant(); static void modeTest(boolean); static void avancer(long); static double avancement(long debut, long duree) }
public final class Easing  { sortieQuad, sortieCubique, sortieRetour, sortieRebond, entreeSortieSinus, lerp }
public class Effets implements Animable, Dessinable { poussiere, etincelles, confettis, icone, texte, secouer, getSecousseX/Y }
public final class Images  { static BufferedImage charger(String chemin); static BufferedImage icone(String nom, int taille); static void dessinerIcone(...) }
public final class Polices { static Font titre(float); static Font texte(float); static Font gras(float) }
public final class Son     { enum Effet {...}; static void jouer(Effet); static boolean estMuet(); static void setMuet(boolean) }
public final class TileMap implements Dessinable { public TileMap(String carte, String tileset); int getLargeur(); int getHauteur() }  // tuiles de 40 px
```

## 6. Signatures — package `ig`

```java
public final class FenetreDeJeu extends JFrame implements ActionListener {   // Timer de 40 ms
    void afficher(Ecran); void retourAccueil(); void allerConnexion(); void allerSalle(); void allerChoixRecette()
    void ouvrirRegles(); void fermerRegles(); void demarrerPartie(int idPartie, int idPionLocal)
    void demarrerPartieLocale(int nbJoueurs); void afficherClassement(); void quitter(); void afficherErreur(String)
    get/set IdJoueur, Pseudo, IdPartie, IdPion ; Jeu getJeu(); Ecran getEcran()
}
public abstract class Ecran {      // un écran : miseAJour(), rendu(g), souris, clavier, composants
    void entrer(); void sortir(); void miseAJour(); protected abstract void dessiner(Graphics2D)
    void afficherMessage(String, Color); protected void clicAilleurs(double x, double y, boolean droit); protected void toucheEnfoncee(int code)
}
public abstract class Composant { … }  // Bouton (relief, survol, clic), ChampTexte (saisie au clavier)
// Écrans : EcranAccueil, EcranRegles, EcranConnexion, EcranSalleAttente, EcranChoixRecette, EcranJeu, EcranClassement
// Theme (couleurs, polices, panneaux, textes avec contour), DessinCarte (face et dos des cartes)
```

Touches dans la partie : **Espace** lance les dés, **1** / **2** (ou ← / →) choisit un dé, **Échap** annule une cible ou ouvre « Quitter ? ».

## 7. Package `sql` (inchangé sauf les données)

Les signatures du package `sql` ne changent pas (voir les classes). Changements de la version 2 :
- `donnees_base.sql` : 7 sortes de cartes, **24 cartes** (ids 1 à 7 dans l'ordre de `liste_cartes.txt`).
- `TestSQL` : vérifie 24 cartes au lieu de 36.
- Nouveaux types de lignes dans `ACTION` (colonne `type`, VARCHAR(20)) : voir section 8.
- `InstallationBase` (programme seul, `main`) : exécute `creation_base.sql` puis `donnees_base.sql` avec la connexion
  de `bd.properties`, après avoir demandé de taper `OUI` (toutes les tables sont effacées puis recréées).
- Table `MONSTRE` : à chaque attaque, l'hôte appelle `MonstreSQL.sauvegarder(idPartie, type, zone, indexCase)`
  avec la case de la cible (dernière attaque de chaque monstre).

## 8. Réseau : qui écrit quoi dans la base

Chaque poste relit la base toutes les 0,5 s (`ActionSQL.lireDepuis`, `PionSQL.listerPions`, `PartieSQL`).
`id_pion_auteur` = **le poste qui a écrit la ligne** : il ne la rejoue pas en la relisant.

| Type d'action | Écrite par | Texte | Les autres postes… |
|---|---|---|---|
| `DES` | joueur actif, dès le lancer | `"a;b"` (les 2 dés) | font rouler les mêmes dés |
| `CHOIX` | joueur actif | `"0"` ou `"1"` | allument le dé choisi |
| `CARTE` | joueur actif | phrase du journal (`id_carte`, `id_pion_cible` remplis) | montrent la carte qui vole vers la cible |
| `INFO`, `RECOLTE`, `PASSE`, `FIN` | joueur actif ou hôte | phrase du journal | ajoutent au journal (bulle pour `INFO` et `PASSE`) |
| `DE_MONSTRE` | hôte | `"1"` à `"6"` | font rouler le dé des monstres |
| `ATTAQUE_SANGLIER`, `ATTAQUE_TEMPETE`, `ATTAQUE_RAT` | hôte | phrase (`id_pion_cible` = cible) | font courir le monstre vers la cible |

- Le poste qui joue calcule tout, anime, puis **à la fin du coup** écrit les pions modifiés (`PION`, `INVENTAIRE`, `MAIN`), les actions et `PARTIE.ordre_courant` (0 = tour des monstres) ou `etat = 'TERMINEE'`.
- Les autres postes rejouent les actions **dans l'ordre**, puis recopient l'état des pions quand plus rien ne bouge (les pions sautent jusqu'à leur nouvelle case).
- Le tour des monstres est calculé par l'**hôte** (ordre 1), puis écrit comme un coup normal ; l'hôte met aussi à jour
  la ligne du monstre dans `MONSTRE` (case de la cible).

## 9. Fichiers de ressources

| Fichier | Format |
|---|---|
| `tilemap/carte_plateau.txt` | 18 lignes de 32 numéros de tuiles (tuiles de 40 px de `tileset.png`) |
| `tilemap/parcours.txt` | `zone;index;x;y;type;parametre` (x, y = centre de la case) puis `MONSTRE;type;zone;x;y` |
| `cartes/liste_cartes.txt` | `nom;famille;valeur;nb_exemplaires;effet` (même contenu que la table `CARTE`) |
| `icones/*.png` | icônes Noto Emoji (licence dans `LICENCES.txt`) |
| `polices/*.ttf`, `sons/*.wav` | polices OFL, sons fabriqués pour le projet |

Le décor (`tileset.png`, `carte_plateau.txt`, `parcours.txt`) est fabriqué par `outils/generer_plateau.py`, les sons par `outils/generer_sons.py`.
