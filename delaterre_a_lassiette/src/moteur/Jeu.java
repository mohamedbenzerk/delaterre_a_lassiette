/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import sql.ActionSQL;
import sql.CarteSQL;
import sql.LigneAction;
import sql.MonstreSQL;
import sql.PartieSQL;
import sql.PionSQL;

/**
 * Une partie : plateau, pions, dés, monstres, cartes et déroulement des tours.
 * <p>
 * FenetreDeJeu appelle miseAJour() puis rendu() toutes les 40 ms (modèle du cours).
 * <p>
 * Un tour de joueur (machine à états, voir Phase) : ATTENTE (il peut jouer une carte)
 * → LANCER (les 2 dés roulent) → CHOIX (il choisit un dé) → DEPLACEMENT (le pion saute de
 * case en case, ramasse ses ingrédients, puis l'effet de la case d'arrivée s'applique)
 * → joueur suivant. Après le dernier joueur : MONSTRES (dé des monstres puis attaque).
 * Le premier arrivé à l'Assiette gagne : FIN.
 * <p>
 * En réseau, le poste qui agit calcule le résultat et l'écrit dans la base ; les autres postes
 * relisent la base toutes les 0,5 s, rejouent les animations (dés, cartes, monstres) dans
 * l'ordre, puis recopient l'état des pions. Le tour des monstres est calculé par l'hôte (ordre 1).
 */
public final class Jeu {

    /** Étapes d'un tour. */
    public enum Phase {
        /** Le joueur courant peut jouer une carte ou lancer les dés. */
        ATTENTE,
        /** Les dés roulent. */
        LANCER,
        /** Le joueur choisit un des deux dés. */
        CHOIX,
        /** Le pion avance et l'effet de la case s'applique. */
        DEPLACEMENT,
        /** Tour des monstres. */
        MONSTRES,
        /** Partie terminée. */
        FIN
    }

    /** Nombre maximum de cartes en main. */
    public static final int TAILLE_MAIN = 3;
    /** Cartes reçues au début de la partie. */
    public static final int CARTES_DEPART = 2;
    /** Zone des dés en bas à droite (x, y, largeur, hauteur), dessinée par l'interface. */
    public static final int[] PLATEAU_DES = {1040, 600, 230, 112};
    /** Taille des dés posés dans leur plateau. */
    public static final int TAILLE_DE = 58;

    private static final int[] POINTS_PAR_RANG = {100, 70, 40, 10};
    private static final String[] COULEURS = {"BLEU", "ROUGE", "VERT", "JAUNE"};
    private static final long PERIODE_LECTURE_MS = 500;
    private static final int JOURNAL_MAX = 60;
    private static final int TEXTE_MAX = 250;
    private static final long PAUSE_APRES_DES = 420;
    private static final long PAUSE_MONSTRE = 1100;
    private static final double[][] DECALAGES = {
        {0, 0}, {-11, 0, 11, 0}, {-12, -6, 12, -6, 0, 8}, {-11, -7, 11, -7, -11, 8, 11, 8}
    };

    private final int idPartie;
    private final boolean enReseau;
    private final Random hasard;
    private final Plateau plateau;
    private final List<Pion> pions;
    private Pion pionLocal;
    private final GestionMonstres monstres;
    private final Pioche pioche;
    private final Effets effets = new Effets();
    private final List<String> journal = new ArrayList<>();
    private final List<Annonce> annonces = new ArrayList<>();
    private Banniere banniere;
    private CarteEnJeu carteEnJeu;

    private Phase phase = Phase.ATTENTE;
    private int ordreCourant;
    private int numTour = 1;

    // ---- tour d'un joueur
    private final DeJoueur[] des = new DeJoueur[2];
    private int deSurvole = -1;
    private int bonusDe;
    private boolean carteJoueeCeTour;
    private boolean rejouer;
    private long finRoulement = -1;
    private long masquerDesA = -1;
    private boolean carteEnResolution;

    // ---- tour des monstres
    private enum EtapeMonstre { DE, ANNONCE, ATTAQUE }

    private final DeMonstre deMonstre;
    private EtapeMonstre etapeMonstre;
    private long debutEtapeMonstre;
    private Monstre monstreActif;
    private Pion cibleMonstre;

    // ---- réseau (null en partie locale)
    private final PartieSQL partieSQL;
    private final PionSQL pionSQL;
    private final CarteSQL carteSQL;
    private final ActionSQL actionSQL;
    private final MonstreSQL monstreSQL;
    private final List<ActionAEnvoyer> actionsAEnvoyer = new ArrayList<>();
    private final Deque<LigneAction> aRejouer = new ArrayDeque<>();
    private Map<Integer, EtatPion> photoAvant;
    private int idDerniereAction;
    private long derniereLecture;
    private int versionEcriture;
    private EtatLu etatLu;
    private int ordreApplique = -1;
    private int tourApplique = -1;
    private FaceMonstre faceAAnnoncer;
    private long masquerDeMonstreA = -1;

    /**
     * Partie LOCALE : tous les joueurs sur le même PC, sans base de données.
     *
     * @param nbJoueurs 2 à 4
     */
    public Jeu(int nbJoueurs) {
        this(nbJoueurs, new Random());
    }

    /**
     * Partie locale avec un hasard choisi (tests : toujours la même partie).
     *
     * @param nbJoueurs 2 à 4
     * @param hasard générateur de hasard
     */
    public Jeu(int nbJoueurs, Random hasard) {
        this.idPartie = 0;
        this.enReseau = false;
        this.hasard = hasard;
        this.partieSQL = null;
        this.pionSQL = null;
        this.carteSQL = null;
        this.actionSQL = null;
        this.monstreSQL = null;
        this.plateau = new Plateau();
        this.pioche = Pioche.creerPiocheLocale(hasard);
        this.pions = new ArrayList<>();
        List<Recette> recettes = creerRecettesLocales();
        int n = Math.max(2, Math.min(4, nbJoueurs));
        for (int i = 0; i < n; i++) {
            Pion pion = new Pion(i + 1, "Joueur " + (i + 1), COULEURS[i], i + 1);
            pion.setPlateau(plateau);
            pion.setRecette(recettes.get(i % recettes.size()));
            completerMain(pion, CARTES_DEPART);
            pions.add(pion);
        }
        this.monstres = new GestionMonstres(plateau);
        this.deMonstre = new DeMonstre(hasard, 96);
        creerDes();
        this.ordreCourant = 1;
        ajouterLigneJournal("Partie locale à " + n + " joueurs. " + getPionCourant() + " commence.");
        annoncerTour();
    }

    /**
     * Partie EN RÉSEAU : tout est chargé depuis la base.
     *
     * @param idPartie identifiant de la partie (id_partie)
     * @param idPionLocal pion du joueur assis devant ce PC (id_pion)
     * @throws IllegalStateException si le pion local n'est pas dans la partie
     */
    public Jeu(int idPartie, int idPionLocal) {
        this.idPartie = idPartie;
        this.enReseau = true;
        this.hasard = new Random();
        this.partieSQL = new PartieSQL();
        this.pionSQL = new PionSQL();
        this.carteSQL = new CarteSQL();
        this.actionSQL = new ActionSQL();
        this.monstreSQL = new MonstreSQL();
        this.plateau = new Plateau();
        this.pions = new ArrayList<>(pionSQL.listerPions(idPartie));
        pions.sort(Comparator.comparingInt(Pion::getOrdre));
        for (Pion pion : pions) {
            pion.setPlateau(plateau);
            if (pion.getId() == idPionLocal) {
                pionLocal = pion;
            }
        }
        if (pionLocal == null) {
            throw new IllegalStateException("Pion " + idPionLocal + " introuvable dans la partie " + idPartie
                    + " : vérifier la base de données.");
        }
        this.pioche = new Pioche(carteSQL.catalogue(), hasard);
        this.monstres = new GestionMonstres(plateau);
        this.deMonstre = new DeMonstre(hasard, 96);
        creerDes();
        this.numTour = Math.max(1, partieSQL.getNumTour(idPartie));
        this.ordreCourant = pions.get(0).getOrdre();
        if (pionLocal.getMain().isEmpty() && pionLocal.getPosition() == 0 && numTour == 1) {
            completerMain(pionLocal, CARTES_DEPART);
            sauvegarderMain(pionLocal);
        }
        ajouterLigneJournal("La partie commence. " + trouverPionParOrdre(1) + " joue en premier.");
        // On ne rejoue pas l'historique : on lit seulement le journal.
        for (LigneAction ligne : actionSQL.lireDepuis(idPartie, 0)) {
            idDerniereAction = Math.max(idDerniereAction, ligne.idAction);
            ajouterLigneJournal(texteJournal(ligne));
        }
        int ordre = partieSQL.getOrdreCourant(idPartie);
        ordreApplique = ordre;
        tourApplique = numTour;
        if ("TERMINEE".equals(partieSQL.getEtat(idPartie))) {
            phase = Phase.FIN;
        } else if (ordre == 0) {
            phase = Phase.MONSTRES;
            if (estHote()) {
                demarrerTourDesMonstres();
            }
        } else if (trouverPionParOrdre(ordre) != null) {
            ordreCourant = ordre;
        }
        if (phase == Phase.ATTENTE) {
            annoncerTour();
        }
        derniereLecture = System.currentTimeMillis();
    }

    private void creerDes() {
        des[0] = new DeJoueur(hasard, TAILLE_DE);
        des[1] = new DeJoueur(hasard, TAILLE_DE);
        des[0].setVisible(false);
        des[1].setVisible(false);
        deMonstre.setVisible(false);
    }

    // ================================================================= lecture de l'état

    /** @return les pions, rangés par ordre de jeu */
    public List<Pion> getPions() {
        return Collections.unmodifiableList(pions);
    }

    /** @return pion du joueur de ce PC (en partie locale : le joueur dont c'est le tour) */
    public Pion getPionLocal() {
        return enReseau ? pionLocal : getPionCourant();
    }

    /** @return pion du joueur dont c'est le tour */
    public Pion getPionCourant() {
        Pion p = trouverPionParOrdre(ordreCourant);
        return p != null ? p : pions.get(0);
    }

    /** @return le plateau */
    public Plateau getPlateau() {
        return plateau;
    }

    /** @return la phase du tour */
    public Phase getPhase() {
        return phase;
    }

    /** @return numéro du tour */
    public int getNumTour() {
        return numTour;
    }

    /** @return identifiant de la partie (0 en local) */
    public int getIdPartie() {
        return idPartie;
    }

    /** @return vrai en partie réseau */
    public boolean estEnReseau() {
        return enReseau;
    }

    /** @return les lignes du journal, de la plus ancienne à la plus récente */
    public List<String> getJournal() {
        return Collections.unmodifiableList(journal);
    }

    /** @return annonces récentes (petites bulles), la plus récente à la fin */
    public List<Annonce> getAnnonces() {
        annonces.removeIf(a -> Horloge.maintenant() - a.debut > Annonce.DUREE);
        return Collections.unmodifiableList(annonces);
    }

    /** @return grande bannière au centre de l'écran, ou null */
    public Banniere getBanniere() {
        if (banniere != null && banniere.avancement() >= 1) {
            banniere = null;
        }
        return banniere;
    }

    /** @return la carte en train d'être jouée (animation), ou null */
    public CarteEnJeu getCarteEnJeu() {
        if (carteEnJeu != null && carteEnJeu.avancement() >= 1) {
            carteEnJeu = null;
        }
        return carteEnJeu;
    }

    /** @return bonus ajouté au dé ce tour (Turbo) */
    public int getBonusDe() {
        return bonusDe;
    }

    /** @return les deux dés des joueurs */
    public DeJoueur[] getDes() {
        return des.clone();
    }

    /** @return vrai si une carte a déjà été jouée ce tour */
    public boolean carteDejaJouee() {
        return carteJoueeCeTour;
    }

    /** @return les pions du 1er au dernier (rang 0 = pas encore classé, rangés par avance) */
    public List<Pion> getClassement() {
        List<Pion> classement = new ArrayList<>(pions);
        classement.sort(Comparator.comparingInt((Pion p) -> p.getRang() == 0 ? Integer.MAX_VALUE : p.getRang())
                .thenComparing(Comparator.comparingInt(Pion::progression).reversed()));
        return classement;
    }

    /** @return les adversaires que le joueur courant peut viser */
    public List<Pion> getCiblesPossibles() {
        List<Pion> cibles = new ArrayList<>();
        Pion courant = getPionCourant();
        for (Pion pion : pions) {
            if (pion != courant && !pion.estFini()) {
                cibles.add(pion);
            }
        }
        return cibles;
    }

    /** @return vrai si le joueur de ce PC est l'hôte (ordre 1) ; toujours vrai en local */
    public boolean estHote() {
        return pionLocal == null || pionLocal.getOrdre() == 1;
    }

    /** @return vrai si quelque chose bouge (pions, dés, monstres, carte jouée) */
    public boolean animationEnCours() {
        for (Pion p : pions) {
            if (p.estEnMouvement()) {
                return true;
            }
        }
        return monstres.estEnMouvement() || des[0].estEnMouvement() || des[1].estEnMouvement()
                || deMonstre.estEnMouvement() || faceAAnnoncer != null || getCarteEnJeu() != null;
    }

    /** @return vrai si le joueur de ce PC peut agir (jouer une carte ou lancer) */
    public boolean estMonTour() {
        if (phase != Phase.ATTENTE || carteEnResolution || animationEnCours() || !aRejouer.isEmpty()) {
            return false;
        }
        Pion courant = getPionCourant();
        return !courant.estFini() && (!enReseau || courant == pionLocal);
    }

    /** @return vrai si le joueur de ce PC doit choisir un dé */
    public boolean estEnChoix() {
        return phase == Phase.CHOIX && des[0].estVisible() && !des[0].estEnMouvement() && !des[1].estEnMouvement()
                && (!enReseau || getPionCourant() == pionLocal) && aRejouer.isEmpty();
    }

    /** @return vrai si la partie est finie et que plus rien ne bouge */
    public boolean estTermine() {
        return phase == Phase.FIN && !animationEnCours() && aRejouer.isEmpty();
    }

    // ================================================================= actions du joueur

    /**
     * Joue une carte (une seule par tour, avant de lancer les dés).
     *
     * @param carte carte de la main du joueur courant
     * @param cible adversaire visé (null si la carte n'en demande pas)
     * @return vrai si la carte a été jouée
     */
    public boolean jouerCarte(Carte carte, Pion cible) {
        Pion joueur = getPionCourant();
        if (carte == null || !estMonTour() || carteJoueeCeTour || !joueur.getMain().contains(carte)) {
            return false;
        }
        if (carte.necessiteCible() && !getCiblesPossibles().contains(cible)) {
            return false;
        }
        if (!carte.necessiteCible()) {
            cible = null;
        }
        prendrePhoto();
        joueur.getMain().remove(carte);
        carteJoueeCeTour = true;
        carteEnResolution = true;
        carteEnJeu = new CarteEnJeu(carte, joueur, cible);
        Son.jouer(Son.Effet.CARTE);
        noter("CARTE", joueur, carte, cible,
                joueur + " joue « " + carte + " »" + (cible == null ? "." : " contre " + cible + "."));
        Pion porteur = cible != null ? cible : joueur;
        final Pion cibleFinale = cible;
        porteur.attendre(CarteEnJeu.ARRIVEE);
        porteur.executer(() -> {
            carte.appliquer(joueur, cibleFinale, this);
            if (carte instanceof CarteAttaque) {
                effets.secouer(5, 300);
            }
        });
        return true;
    }

    /**
     * Lance les deux dés du joueur courant.
     *
     * @return vrai si les dés sont lancés
     */
    public boolean lancerDes() {
        if (!estMonTour()) {
            return false;
        }
        Pion joueur = getPionCourant();
        int a = 1 + hasard.nextInt(6);
        int b = 1 + hasard.nextInt(6);
        prendrePhoto();
        animerLancer(joueur, a, b);
        noter("DES", joueur, null, null, a + ";" + b);
        envoyerActions();
        return true;
    }

    /**
     * Le joueur courant choisit un des deux dés : son pion avance.
     *
     * @param index 0 ou 1
     * @return vrai si le choix est accepté
     */
    public boolean choisirDe(int index) {
        if (!estEnChoix() || index < 0 || index > 1) {
            return false;
        }
        Pion joueur = getPionCourant();
        int valeur = des[index].getValeur() + bonusDe;
        marquerChoix(index);
        noter("CHOIX", joueur, null, null, String.valueOf(index));
        phase = Phase.DEPLACEMENT;
        deSurvole = -1;
        deplacer(joueur, valeur, true);
        return true;
    }

    /**
     * La souris survole un dé (le chemin est montré sur le plateau).
     *
     * @param index 0, 1, ou -1 pour aucun
     */
    public void setDeSurvole(int index) {
        deSurvole = estEnChoix() ? index : -1;
        des[0].setSurvole(deSurvole == 0);
        des[1].setSurvole(deSurvole == 1);
    }

    /**
     * @param x x dans le plateau
     * @param y y dans le plateau
     * @return 0 ou 1 si le point est sur un dé, sinon -1
     */
    public int deSous(double x, double y) {
        for (int i = 0; i < 2; i++) {
            if (des[i].contient(x, y)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * @param index 0 ou 1
     * @return case d'arrivée si le joueur courant choisit ce dé
     */
    public int arriveeAvecDe(int index) {
        Pion joueur = getPionCourant();
        return Math.min(joueur.getPosition() + des[index].getValeur() + bonusDe, plateau.getIndexArrivee());
    }

    // ================================================================= effets (appelés par les cases et les cartes)

    /**
     * Le pion ramasse un ingrédient si sa recette en a besoin.
     *
     * @param pion le pion
     * @param ingredient l'ingrédient de la case
     * @param lieu la case (pour l'effet visuel)
     */
    public void ramasser(Pion pion, Ingredient ingredient, Case lieu) {
        if (!pion.aBesoinDe(ingredient)) {
            return;
        }
        pion.ajouterIngredient(ingredient);
        effets.icone(lieu.getX(), lieu.getY() - 10, ingredient.getNomIcone());
        effets.etincelles(lieu.getX(), lieu.getY(), new Color(255, 214, 90), 14);
        Son.jouer(Son.Effet.RAMASSER);
        int total = pion.getRecette() == null ? 4 : pion.getRecette().getIngredients().size();
        noter("RECOLTE", pion, null, null, pion + " ramasse : " + ingredient.getNom() + " ("
                + pion.getInventaire().size() + "/" + total + ").");
    }

    /**
     * Donne une carte au pion (si sa main n'est pas pleine).
     *
     * @param pion le pion
     * @param raison fin de phrase pour le journal, par exemple "pioche une carte"
     */
    public void donnerCarte(Pion pion, String raison) {
        if (pion.getMain().size() >= TAILLE_MAIN) {
            annoncer(pion + " " + raison + ", mais sa main est pleine (" + TAILLE_MAIN + " cartes).", "pioche");
            return;
        }
        Carte carte = pioche.tirer();
        if (carte == null) {
            return;
        }
        pion.getMain().add(carte);
        effets.icone(pion.getXAffiche(), pion.getYAffiche() - 12, carte.getNomIcone());
        Son.jouer(Son.Effet.BONUS);
        annoncer(pion + " " + raison + " : « " + carte.getNom() + " ».", "pioche");
    }

    /**
     * Avance un pion de quelques cases sans effet de case à l'arrivée (raccourci).
     *
     * @param pion le pion
     * @param nbCases cases gagnées
     * @param message fin de phrase du journal
     */
    public void avancerBonus(Pion pion, int nbCases, String message) {
        annoncer(pion + " " + message, "raccourci");
        effets.texte(pion.getXAffiche(), pion.getYAffiche(), "+" + nbCases, new Color(120, 230, 120));
        pion.attendre(250);
        deplacer(pion, nbCases, false);
    }

    /**
     * Fait reculer un pion (attaque, monstre, boue). Il ne perd pas ses ingrédients.
     *
     * @param pion le pion
     * @param nbCases cases perdues
     * @param message fin de phrase du journal
     */
    public void reculerPion(Pion pion, int nbCases, String message) {
        annoncer(pion + " " + message, "choc");
        pion.encaisserCoup();
        Son.jouer(Son.Effet.ATTAQUE);
        effets.texte(pion.getXAffiche(), pion.getYAffiche(), "-" + nbCases, new Color(255, 110, 100));
        pion.attendre(220);
        int depart = pion.getPosition();
        int arrivee = Math.max(0, depart - nbCases);
        for (int i = depart - 1; i >= arrivee; i--) {
            final int index = i;
            pion.sauter(index, true, () -> placer(pion, index));
        }
    }

    /**
     * Le pion passera ses prochains tours.
     *
     * @param pion le pion
     * @param nbTours nombre de tours
     * @param message fin de phrase du journal
     */
    public void bloquer(Pion pion, int nbTours, String message) {
        pion.setToursBloques(pion.getToursBloques() + nbTours);
        pion.encaisserCoup();
        Son.jouer(Son.Effet.RATE);
        effets.icone(pion.getXAffiche(), pion.getYAffiche() - 12, "bouchon");
        annoncer(pion + " " + message, "bouchon");
    }

    /**
     * Le joueur courant rejouera après ce déplacement.
     *
     * @param pion le pion
     * @param message fin de phrase du journal
     */
    public void rejouer(Pion pion, String message) {
        if (pion == getPionCourant()) {
            rejouer = true;
        }
        effets.texte(pion.getXAffiche(), pion.getYAffiche(), "Rejoue !", new Color(120, 200, 255));
        Son.jouer(Son.Effet.BONUS);
        annoncer(pion + " " + message, getPionCourant().getZone() == Zone.CUISINE ? "cloche" : "station");
    }

    /**
     * Le joueur prend une carte au hasard dans la main de la cible.
     *
     * @param joueur le voleur
     * @param cible la victime
     */
    public void volerCarte(Pion joueur, Pion cible) {
        if (cible.getMain().isEmpty()) {
            annoncer(cible + " n'a aucune carte : le vol échoue.", "vol");
            return;
        }
        Carte volee = cible.getMain().remove(hasard.nextInt(cible.getMain().size()));
        if (joueur.getMain().size() < TAILLE_MAIN) {
            joueur.getMain().add(volee);
        }
        cible.encaisserCoup();
        effets.icone(cible.getXAffiche(), cible.getYAffiche() - 12, "vol");
        annoncer(joueur + " vole une carte à " + cible + ".", "vol");
    }

    /**
     * Ajoute un bonus au dé choisi ce tour (carte Turbo).
     *
     * @param nbCases cases en plus
     */
    public void ajouterBonusDe(int nbCases) {
        bonusDe += nbCases;
        effets.texte(getPionCourant().getXAffiche(), getPionCourant().getYAffiche(), "+" + nbCases,
                new Color(255, 214, 90));
    }

    /**
     * Le pion atteint l'Assiette : il gagne et la partie se termine.
     *
     * @param pion le pion arrivé
     */
    public void arriver(Pion pion) {
        if (pion.estFini() || phase == Phase.FIN) {
            return;
        }
        pion.setRang(1);
        pion.setScore(POINTS_PAR_RANG[0]);
        String plat = pion.getRecette() == null ? "son plat" : "son plat (" + pion.getRecette().getNom() + ")";
        noter("INFO", pion, null, null, pion + " sert " + plat + " le premier : victoire !");
        effets.confettis(180);
        effets.etincelles(pion.getXAffiche(), pion.getYAffiche(), new Color(255, 214, 90), 30);
        Son.jouer(Son.Effet.VICTOIRE);
        banniere = new Banniere(pion + " gagne !", "Premier à servir " + plat.replace("son plat (", "").replace(")", ""),
                "arrivee", pion.getCouleurAffichage(), 3200);
    }

    /**
     * Ajoute une phrase au journal et une petite bulle à l'écran.
     *
     * @param texte la phrase
     * @param icone icône de la bulle (peut être null)
     */
    public void annoncer(String texte, String icone) {
        ajouterAnnonce(texte, icone);
        noter("INFO", getPionLocal(), null, null, texte);
    }

    // ================================================================= déplacements

    /**
     * Fait avancer un pion case par case. À chaque case : traverser() (ingrédients) ;
     * à la dernière : appliquer() si effetCase est vrai.
     */
    private void deplacer(Pion pion, int nbCases, boolean effetCase) {
        int depart = pion.getPosition();
        int arrivee = Math.min(depart + nbCases, plateau.getIndexArrivee());
        for (int i = depart + 1; i <= arrivee; i++) {
            final int index = i;
            final boolean dernier = i == arrivee;
            pion.sauter(index, false, () -> {
                placer(pion, index);
                Case c = plateau.getCase(index);
                c.traverser(pion, this);
                if (dernier && effetCase && !pion.estFini()) {
                    c.appliquer(pion, this);
                }
            });
        }
    }

    /** Pose le pion sur une case (logique) et fête le changement de zone. */
    private void placer(Pion pion, int index) {
        Zone avant = pion.getZone();
        pion.placer(index);
        if (pion.getZone() != avant && index > 0) {
            effets.poussiere(pion.getXAffiche(), pion.getYAffiche(), 10);
            effets.etincelles(pion.getXAffiche(), pion.getYAffiche(), pion.getCouleurAffichage(), 12);
            String texte = pion.getZone() == Zone.ROUTE ? "En route !" : pion.getZone() == Zone.CUISINE ? "En cuisine !" : "";
            if (!texte.isEmpty() && pion.getZone().ordinal() > avant.ordinal()) {
                effets.texte(pion.getXAffiche(), pion.getYAffiche() - 10, texte, Color.WHITE);
                Son.jouer(Son.Effet.BONUS);
            }
        }
    }

    // ================================================================= boucle de jeu

    /**
     * Met à jour la partie (toutes les 40 ms) : animations, enchaînement des phases,
     * lecture de la base en réseau.
     */
    public void miseAJour() {
        for (Pion pion : pions) {
            pion.miseAJour();
        }
        monstres.miseAJour();
        des[0].miseAJour();
        des[1].miseAJour();
        deMonstre.miseAJour();
        effets.miseAJour();
        if (enReseau && System.currentTimeMillis() - derniereLecture >= PERIODE_LECTURE_MS) {
            derniereLecture = System.currentTimeMillis();
            synchroniser();
        }
        if (faceAAnnoncer != null && !deMonstre.estEnMouvement()) {
            annoncerFaceMonstre(faceAAnnoncer, null);
            faceAAnnoncer = null;
            masquerDeMonstreA = Horloge.maintenant() + PAUSE_MONSTRE;
        }
        if (masquerDeMonstreA > 0 && Horloge.maintenant() >= masquerDeMonstreA) {
            masquerDeMonstreA = -1;
            deMonstre.setVisible(false);
        }
        if (masquerDesA > 0 && Horloge.maintenant() >= masquerDesA) {
            masquerDesA = -1;
            des[0].setVisible(false);
            des[1].setVisible(false);
        }
        switch (phase) {
            case LANCER:
                avancerLancer();
                break;
            case DEPLACEMENT:
                if (!animationEnCours() && (!enReseau || getPionCourant() == pionLocal)) {
                    finDuDeplacement();
                }
                break;
            case MONSTRES:
                avancerTourDesMonstres();
                break;
            default:
                break;
        }
        if (carteEnResolution && !animationEnCours()) {
            carteEnResolution = false;
            enregistrer();
        }
        if (enReseau) {
            rejouerActionsReseau();
            appliquerEtatLu();
        }
        actualiserPions();
    }

    /** Dés arrêtés : petite pause, puis ils glissent dans leur plateau et le joueur choisit. */
    private void avancerLancer() {
        if (des[0].estEnMouvement() || des[1].estEnMouvement()) {
            return;
        }
        long maintenant = Horloge.maintenant();
        if (finRoulement < 0) {
            finRoulement = maintenant;
            return;
        }
        if (maintenant - finRoulement < PAUSE_APRES_DES) {
            return;
        }
        finRoulement = -1;
        double[] p0 = positionDeDansPlateau(0);
        double[] p1 = positionDeDansPlateau(1);
        des[0].glisserVers(p0[0], p0[1], TAILLE_DE);
        des[1].glisserVers(p1[0], p1[1], TAILLE_DE);
        phase = Phase.CHOIX;
        Pion joueur = getPionCourant();
        boolean local = !enReseau || joueur == pionLocal;
        if (des[0].getValeur() == des[1].getValeur()) {
            banniere = new Banniere("Double !", "Une carte en bonus", "de", joueur.getCouleurAffichage(), 1400);
            if (local) {
                donnerCarte(joueur, "fait un double et gagne une carte");
            }
        }
    }

    /** Fin du déplacement : victoire, rejouer, ou joueur suivant ; puis écriture dans la base. */
    private void finDuDeplacement() {
        masquerDesA = Horloge.maintenant() + 250;
        bonusDe = 0;
        carteJoueeCeTour = false;
        for (Pion p : pions) {
            if (p.estFini()) {
                terminerPartie();
                enregistrer();
                return;
            }
        }
        if (rejouer) {
            rejouer = false;
            phase = Phase.ATTENTE;
            banniere = new Banniere(getPionCourant() + " rejoue !", null, "station",
                    getPionCourant().getCouleurAffichage(), 1300);
        } else {
            passerAuJoueurSuivant();
        }
        enregistrer();
    }

    /** Joueur suivant ; après le dernier, c'est aux monstres. */
    private void passerAuJoueurSuivant() {
        int suivant = chercherJoueurSuivant(ordreCourant);
        if (suivant > 0) {
            ordreCourant = suivant;
            phase = Phase.ATTENTE;
            annoncerTour();
        } else {
            phase = Phase.MONSTRES;
            etapeMonstre = null;
            if (estHote()) {
                demarrerTourDesMonstres();
            }
        }
    }

    /**
     * Prochain joueur après l'ordre donné. Un joueur bloqué passe son tour.
     *
     * @param depuisOrdre dernier ordre joué (0 = début d'un tour complet)
     * @return ordre du joueur suivant, ou 0 si le tour complet est fini
     */
    private int chercherJoueurSuivant(int depuisOrdre) {
        for (Pion pion : pions) {
            if (pion.getOrdre() <= depuisOrdre || pion.estFini()) {
                continue;
            }
            if (pion.getToursBloques() > 0) {
                pion.setToursBloques(pion.getToursBloques() - 1);
                String texte = pion + " passe son tour (panne ou bouchon).";
                ajouterAnnonce(texte, "bouchon");
                noter("PASSE", pion, null, null, texte);
                continue;
            }
            return pion.getOrdre();
        }
        return 0;
    }

    /** Bannière de début de tour. */
    private void annoncerTour() {
        Pion courant = getPionCourant();
        boolean moi = !enReseau || courant == pionLocal;
        String titre = enReseau && moi ? "À toi de jouer !" : "Au tour de " + courant;
        String detail = moi ? "Joue une carte ou lance les dés" : null;
        banniere = new Banniere(titre, detail, courant.getZone().getIconePion(), courant.getCouleurAffichage(), 1500);
        if (moi) {
            Son.jouer(Son.Effet.TOUR);
        }
    }

    /** Fin de partie : le gagnant a le rang 1, les autres sont classés d'après leur avance. */
    private void terminerPartie() {
        List<Pion> restants = new ArrayList<>();
        for (Pion pion : pions) {
            if (!pion.estFini()) {
                restants.add(pion);
            }
        }
        restants.sort(Comparator.comparingInt(Pion::progression).reversed());
        int rang = 2;
        for (Pion pion : restants) {
            pion.setRang(rang);
            pion.setScore(POINTS_PAR_RANG[Math.min(rang, POINTS_PAR_RANG.length) - 1]);
            rang++;
        }
        phase = Phase.FIN;
        StringBuilder texte = new StringBuilder("Partie terminée ! Classement :");
        for (Pion pion : getClassement()) {
            texte.append(' ').append(pion.getRang()).append(". ").append(pion.getPseudo())
                    .append(" (").append(pion.getScore()).append(" pts)");
        }
        noter("FIN", getPionLocal(), null, null, texte.toString());
    }

    // ================================================================= tour des monstres

    /** Hôte (ou partie locale) : début du tour des monstres. */
    private void demarrerTourDesMonstres() {
        prendrePhoto();
        phase = Phase.MONSTRES;
        debutEtapeMonstre = Horloge.maintenant();
        Pion appat = monstres.cibleAppat(pions);
        if (appat != null) {
            cibleMonstre = appat;
            monstreActif = monstres.getMonstre(appat.getZone());
            banniere = new Banniere("L'appât attire " + monstreActif.getNom() + " !", "Vers " + appat,
                    monstreActif.getIcone(), new Color(124, 77, 160), PAUSE_MONSTRE + 300);
            etapeMonstre = EtapeMonstre.ANNONCE;
            return;
        }
        int valeur = 1 + hasard.nextInt(6);
        lancerDeMonstre(valeur);
        etapeMonstre = EtapeMonstre.DE;
        noter("DE_MONSTRE", getPionLocal(), null, null, String.valueOf(valeur));
        envoyerActions();
    }

    private void lancerDeMonstre(int valeur) {
        deMonstre.lancer(valeur, Plateau.LARGEUR / 2.0, -80, Plateau.LARGEUR / 2.0, 330, 96);
        Son.jouer(Son.Effet.DES_ROULENT);
    }

    /** Hôte (ou partie locale) : enchaîne dé, annonce, attaque, fin. */
    private void avancerTourDesMonstres() {
        if (etapeMonstre == null || !estHote()) {
            return;
        }
        long maintenant = Horloge.maintenant();
        switch (etapeMonstre) {
            case DE:
                if (deMonstre.estEnMouvement()) {
                    return;
                }
                FaceMonstre face = deMonstre.getFace();
                cibleMonstre = monstres.choisirCible(face, pions);
                monstreActif = cibleMonstre == null ? null
                        : face == FaceMonstre.CIBLE ? monstres.getMonstre(cibleMonstre.getZone())
                        : monstres.getMonstre(zoneDe(face));
                annoncerFaceMonstre(face, cibleMonstre);
                if (face != FaceMonstre.CALME && cibleMonstre == null) {
                    noter("INFO", getPionLocal(), null, null, "Personne dans sa zone : aucune attaque.");
                }
                etapeMonstre = EtapeMonstre.ANNONCE;
                debutEtapeMonstre = maintenant;
                break;
            case ANNONCE:
                if (maintenant - debutEtapeMonstre < PAUSE_MONSTRE) {
                    return;
                }
                deMonstre.setVisible(false);
                if (cibleMonstre == null) {
                    finTourDesMonstres();
                    return;
                }
                etapeMonstre = EtapeMonstre.ATTAQUE;
                final Monstre monstre = monstreActif;
                final Pion cible = cibleMonstre;
                noter("ATTAQUE_" + monstre.getType(), getPionLocal(), null, cible,
                        capitaliser(monstre.getNom()) + " " + monstre.getVerbe() + " " + cible + " !");
                if (enReseau) {
                    // table MONSTRE : case de la dernière attaque du monstre
                    monstreSQL.sauvegarder(idPartie, monstre.getType(), cible.getZone().name(), cible.getIndexCase());
                }
                envoyerActions();
                monstre.attaquer(cible.getXAffiche(), cible.getYAffiche(), () -> impactMonstre(monstre, cible));
                break;
            default:
                if (!animationEnCours()) {
                    finTourDesMonstres();
                }
                break;
        }
    }

    /** Bannière de la face du dé des monstres (sur tous les postes). */
    private void annoncerFaceMonstre(FaceMonstre face, Pion cible) {
        String detail;
        if (!estHote() && enReseau) {
            detail = null;
        } else if (face == FaceMonstre.CALME) {
            detail = "Personne n'est attaqué.";
        } else if (cible == null) {
            detail = "Il ne trouve personne à attaquer.";
        } else {
            detail = "Il fonce sur " + cible + " !";
        }
        banniere = new Banniere(face.getAnnonce(), detail, face.getIcone(), new Color(124, 77, 160), PAUSE_MONSTRE + 300);
    }

    /** Le monstre frappe : secousse, puis recul (ou Bouclier). */
    private void impactMonstre(Monstre monstre, Pion cible) {
        effets.secouer(10, 450);
        effets.poussiere(cible.getXAffiche(), cible.getYAffiche(), 14);
        effets.icone(cible.getXAffiche(), cible.getYAffiche() - 20, "choc");
        if (cible.isProtegeCarte()) {
            cible.setProtegeCarte(false);
            annoncer("Le Bouclier de " + cible + " arrête " + monstre.getNom() + " !", "bouclier");
            return;
        }
        String cause = monstre.getNom().startsWith("la ") ? "de " + monstre.getNom() : "du " + monstre.getNom().substring(3);
        reculerPion(cible, monstre.getRecul(), "recule de " + monstre.getRecul() + " cases à cause " + cause + ".");
    }

    /** Fin du tour des monstres : protections décomptées, tour suivant, écriture dans la base. */
    private void finTourDesMonstres() {
        etapeMonstre = null;
        monstreActif = null;
        cibleMonstre = null;
        deMonstre.setVisible(false);
        for (Pion pion : pions) {
            if (pion.getToursEpouvantail() > 0) {
                pion.setToursEpouvantail(pion.getToursEpouvantail() - 1);
            }
            pion.setCibleAppat(false);
        }
        numTour++;
        int premier = chercherJoueurSuivant(0);
        if (premier > 0) {
            ordreCourant = premier;
            phase = Phase.ATTENTE;
            annoncerTour();
            enregistrer();
        } else {
            // tout le monde est bloqué ce tour-ci : les monstres rejouent
            enregistrer();
            demarrerTourDesMonstres();
        }
    }

    private static Zone zoneDe(FaceMonstre face) {
        switch (face) {
            case TEMPETE:
                return Zone.ROUTE;
            case RAT:
                return Zone.CUISINE;
            default:
                return Zone.FERME;
        }
    }

    // ================================================================= animations communes (local et réseau)

    private void animerLancer(Pion joueur, int a, int b) {
        des[0].setCouleur(joueur.getCouleurAffichage());
        des[1].setCouleur(joueur.getCouleurAffichage());
        double y = 360;
        des[0].lancer(a, PLATEAU_DES[0] + 60, Plateau.HAUTEUR + 40, Plateau.LARGEUR / 2.0 - 60, y, 84);
        des[1].lancer(b, PLATEAU_DES[0] + 170, Plateau.HAUTEUR + 60, Plateau.LARGEUR / 2.0 + 60, y, 84);
        masquerDesA = -1;
        finRoulement = -1;
        phase = Phase.LANCER;
        Son.jouer(Son.Effet.DES_ROULENT);
    }

    private void marquerChoix(int index) {
        des[index].setChoisi(true);
        des[1 - index].setGrise(true);
        des[index].setSurvole(false);
        des[1 - index].setSurvole(false);
        effets.etincelles(des[index].getX(), des[index].getY(), new Color(255, 230, 90), 12);
        Son.jouer(Son.Effet.CLIC);
    }

    /**
     * @param index 0 ou 1
     * @return centre du dé dans son plateau
     */
    public static double[] positionDeDansPlateau(int index) {
        double x = PLATEAU_DES[0] + PLATEAU_DES[2] * (index == 0 ? 0.32 : 0.68);
        double y = PLATEAU_DES[1] + PLATEAU_DES[3] * 0.56;
        return new double[]{x, y};
    }

    /** Décalage des pions qui partagent une case, et mise en valeur du joueur courant. */
    private void actualiserPions() {
        Map<Integer, List<Pion>> parCase = new HashMap<>();
        for (Pion p : pions) {
            if (!p.estEnMouvement()) {
                parCase.computeIfAbsent(p.getPosition(), k -> new ArrayList<>()).add(p);
            } else {
                p.setDecalage(0, 0, 1);
            }
        }
        for (List<Pion> groupe : parCase.values()) {
            int n = Math.min(groupe.size(), 4);
            for (int i = 0; i < groupe.size(); i++) {
                double[] d = DECALAGES[n - 1];
                int k = Math.min(i, n - 1) * 2;
                groupe.get(i).setDecalage(n == 1 ? 0 : d[k], n == 1 ? 0 : d[k + 1], n == 1 ? 1 : 0.82);
            }
        }
        Pion courant = getPionCourant();
        for (Pion p : pions) {
            p.setActif(p == courant && (phase == Phase.ATTENTE || phase == Phase.LANCER || phase == Phase.CHOIX));
        }
    }

    // ================================================================= rendu

    /**
     * Dessine la partie : plateau, chemin prévu, monstres, pions, effets, dés.
     *
     * @param g contexte graphique (1280 x 720)
     */
    public void rendu(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        double sx = effets.getSecousseX();
        double sy = effets.getSecousseY();
        g.translate(sx, sy);
        plateau.rendu(g);
        if (deSurvole >= 0 && estEnChoix()) {
            Pion joueur = getPionCourant();
            plateau.dessinerChemin(g, joueur.getPosition(), arriveeAvecDe(deSurvole), joueur.getCouleurAffichage());
        }
        List<Pion> ordreDessin = new ArrayList<>(pions);
        ordreDessin.sort(Comparator.comparingDouble(Pion::getYAffiche));
        for (Monstre m : monstres.getMonstres()) {
            if (!m.estEnMouvement()) {
                m.rendu(g);
            }
        }
        for (Pion p : ordreDessin) {
            p.rendu(g);
        }
        for (Monstre m : monstres.getMonstres()) {
            if (m.estEnMouvement()) {
                m.rendu(g);
            }
        }
        effets.rendu(g);
        g.translate(-sx, -sy);
    }

    /**
     * Dessine les dés (appelé par l'interface après le HUD, pour qu'ils passent devant).
     *
     * @param g contexte graphique
     */
    public void renduDes(Graphics2D g) {
        des[0].rendu(g);
        des[1].rendu(g);
        deMonstre.rendu(g);
    }

    // ================================================================= réseau : lecture

    /** Lit la base : nouvelles actions (rejouées dans l'ordre), puis état des pions et de la partie. */
    private void synchroniser() {
        lireNouvellesActions();
        List<Pion> lus = pionSQL.listerPions(idPartie);
        if (lus.isEmpty()) {
            return; // base injoignable : on garde l'état actuel
        }
        etatLu = new EtatLu(lus, partieSQL.getOrdreCourant(idPartie), partieSQL.getNumTour(idPartie),
                partieSQL.getEtat(idPartie), versionEcriture);
    }

    /** Lit les nouvelles lignes ACTION : journal pour toutes, animations pour celles des autres postes. */
    private void lireNouvellesActions() {
        for (LigneAction ligne : actionSQL.lireDepuis(idPartie, idDerniereAction)) {
            idDerniereAction = Math.max(idDerniereAction, ligne.idAction);
            String texte = texteJournal(ligne);
            if (!texte.isEmpty()) {
                ajouterLigneJournal(texte);
            }
            boolean deCePoste = ligne.idPionAuteur != null && ligne.idPionAuteur == pionLocal.getId();
            if (!deCePoste) {
                aRejouer.addLast(ligne);
            }
        }
    }

    /** Rejoue la prochaine action d'un autre poste quand plus rien ne bouge. */
    private void rejouerActionsReseau() {
        if (aRejouer.isEmpty() || animationEnCours() || phase == Phase.LANCER) {
            return;
        }
        LigneAction ligne = aRejouer.pollFirst();
        Pion auteur = ligne.idPionAuteur == null ? null : trouverPion(ligne.idPionAuteur);
        Pion cible = ligne.idPionCible == null ? null : trouverPion(ligne.idPionCible);
        String type = ligne.type == null ? "" : ligne.type;
        try {
            if ("DES".equals(type) && auteur != null) {
                String[] v = ligne.texte.split(";");
                animerLancer(auteur, Integer.parseInt(v[0].trim()), Integer.parseInt(v[1].trim()));
            } else if ("CHOIX".equals(type)) {
                int index = Integer.parseInt(ligne.texte.trim());
                if (des[0].estVisible() && index >= 0 && index <= 1) {
                    marquerChoix(index);
                    masquerDesA = Horloge.maintenant() + 1200;
                }
                phase = Phase.ATTENTE; // affichage seulement : ce n'est pas le tour de ce poste
            } else if ("CARTE".equals(type) && auteur != null && ligne.idCarte != null) {
                Carte carte = pioche.creerCarte(ligne.idCarte);
                if (carte != null) {
                    carteEnJeu = new CarteEnJeu(carte, auteur, cible);
                    Son.jouer(Son.Effet.CARTE);
                }
            } else if ("DE_MONSTRE".equals(type)) {
                int valeur = Integer.parseInt(ligne.texte.trim());
                phase = Phase.MONSTRES;
                lancerDeMonstre(valeur);
                faceAAnnoncer = FaceMonstre.deValeur(valeur);
            } else if (type.startsWith("ATTAQUE_") && cible != null) {
                Monstre monstre = monstres.getMonstre(type.substring("ATTAQUE_".length()));
                deMonstre.setVisible(false);
                if (monstre != null) {
                    monstre.attaquer(cible.getXAffiche(), cible.getYAffiche(), () -> {
                        effets.secouer(10, 450);
                        effets.poussiere(cible.getXAffiche(), cible.getYAffiche(), 14);
                        effets.icone(cible.getXAffiche(), cible.getYAffiche() - 20, "choc");
                        cible.encaisserCoup();
                        Son.jouer(Son.Effet.ATTAQUE);
                    });
                }
            } else if (("INFO".equals(type) || "PASSE".equals(type)) && ligne.texte != null) {
                ajouterAnnonce(ligne.texte, "PASSE".equals(type) ? "bouchon" : null);
            }
        } catch (RuntimeException e) {
            System.err.println("Action " + ligne.idAction + " ignorée : " + e.getMessage());
        }
    }

    /**
     * Recopie l'état lu dans la base quand plus rien ne bouge et que ce poste n'est pas
     * en train de jouer (sinon on effacerait son coup avant de l'avoir écrit).
     */
    private void appliquerEtatLu() {
        EtatLu lu = etatLu;
        if (lu == null || lu.version != versionEcriture || !aRejouer.isEmpty() || animationEnCours()
                || resolutionLocaleEnCours()) {
            return;
        }
        etatLu = null;
        for (Pion relu : lu.pions) {
            Pion pion = trouverPion(relu.getId());
            if (pion != null) {
                appliquerPionLu(pion, relu);
            }
        }
        if (lu.numTour > 0) {
            numTour = lu.numTour;
        }
        if ("TERMINEE".equals(lu.etat)) {
            if (phase != Phase.FIN) {
                phase = Phase.FIN;
                Pion gagnant = getClassement().get(0);
                if (gagnant.getRang() == 1) {
                    effets.confettis(180);
                    Son.jouer(Son.Effet.VICTOIRE);
                    banniere = new Banniere(gagnant + " gagne !", null, "arrivee", gagnant.getCouleurAffichage(), 3200);
                }
            }
            return;
        }
        boolean change = lu.ordre != ordreApplique || lu.numTour != tourApplique;
        ordreApplique = lu.ordre;
        tourApplique = lu.numTour;
        if (!change) {
            return;
        }
        if (lu.ordre == 0) {
            if (phase != Phase.MONSTRES || estHote() && etapeMonstre == null) {
                phase = Phase.MONSTRES;
                etapeMonstre = null;
                if (estHote()) {
                    demarrerTourDesMonstres();
                }
            }
        } else if (trouverPionParOrdre(lu.ordre) != null) {
            ordreCourant = lu.ordre;
            phase = Phase.ATTENTE;
            bonusDe = 0;
            carteJoueeCeTour = false;
            if (des[0].estVisible() && masquerDesA < 0) {
                masquerDesA = Horloge.maintenant() + 300;
            }
            annoncerTour();
        }
    }

    /** @return vrai si ce poste est en train de jouer un coup qu'il n'a pas encore écrit */
    private boolean resolutionLocaleEnCours() {
        return carteEnResolution || photoAvant != null;
    }

    /** Recopie un pion relu ; s'il a changé de case, il y va en sautant. */
    private void appliquerPionLu(Pion pion, Pion relu) {
        List<Ingredient> avant = new ArrayList<>(pion.getInventaire());
        int depart = pion.getPosition();
        pion.copierEtat(relu);
        int arrivee = plateau.indexGlobal(relu.getZone(), relu.getIndexCase());
        if (arrivee == depart) {
            return;
        }
        boolean recul = arrivee < depart;
        int pas = recul ? -1 : 1;
        for (int i = depart + pas; i != arrivee + pas; i += pas) {
            final int index = i;
            pion.sauter(index, recul, () -> {
                placer(pion, index);
                Case c = plateau.getCase(index);
                if (c instanceof CaseIngredient && !avant.contains(((CaseIngredient) c).getIngredient())
                        && pion.getInventaire().contains(((CaseIngredient) c).getIngredient())) {
                    effets.icone(c.getX(), c.getY() - 10, ((CaseIngredient) c).getIngredient().getNomIcone());
                    effets.etincelles(c.getX(), c.getY(), new Color(255, 214, 90), 14);
                    Son.jouer(Son.Effet.RAMASSER);
                }
            });
        }
    }

    /**
     * @param ligne une ligne de la table ACTION
     * @return phrase du journal (vide pour les lignes purement techniques)
     */
    private String texteJournal(LigneAction ligne) {
        Pion auteur = ligne.idPionAuteur == null ? null : trouverPion(ligne.idPionAuteur);
        String type = ligne.type == null ? "" : ligne.type;
        try {
            switch (type) {
                case "DES": {
                    String[] v = ligne.texte.split(";");
                    return (auteur == null ? "Un joueur" : auteur.getPseudo()) + " lance les dés : " + v[0] + " et " + v[1] + ".";
                }
                case "CHOIX":
                    return "";
                case "DE_MONSTRE":
                    return "Dé des monstres : " + FaceMonstre.deValeur(Integer.parseInt(ligne.texte.trim())).getAnnonce();
                default:
                    return ligne.texte == null ? "" : ligne.texte;
            }
        } catch (RuntimeException e) {
            return ligne.texte == null ? "" : ligne.texte;
        }
    }

    // ================================================================= réseau : écriture

    /** Photo des pions au début d'un coup, pour n'écrire ensuite que ce qui a changé. */
    private void prendrePhoto() {
        if (photoAvant == null) {
            photoAvant = new HashMap<>();
            for (Pion pion : pions) {
                photoAvant.put(pion.getId(), new EtatPion(pion));
            }
        }
    }

    /** Écrit les actions notées (sans toucher aux pions ni au joueur courant). */
    private void envoyerActions() {
        if (!enReseau) {
            actionsAEnvoyer.clear();
            return;
        }
        for (ActionAEnvoyer action : actionsAEnvoyer) {
            actionSQL.ajouter(idPartie, action.numTour, action.idPionAuteur, action.type,
                    action.idCarte, action.idPionCible, action.texte);
        }
        actionsAEnvoyer.clear();
    }

    /**
     * Fin d'un coup : écrit dans la base les pions modifiés, les actions, puis le joueur courant
     * (0 pendant le tour des monstres) ou la fin de la partie.
     */
    private void enregistrer() {
        Map<Integer, EtatPion> avant = photoAvant;
        photoAvant = null;
        if (!enReseau) {
            actionsAEnvoyer.clear();
            return;
        }
        if (avant != null) {
            for (Pion pion : pions) {
                EtatPion etatAvant = avant.get(pion.getId());
                if (etatAvant != null) {
                    enregistrerPion(pion, etatAvant);
                }
            }
        }
        envoyerActions();
        if (phase == Phase.FIN) {
            partieSQL.setEtat(idPartie, "TERMINEE");
        } else {
            int ordreEcrit = phase == Phase.MONSTRES ? 0 : ordreCourant;
            partieSQL.passerTour(idPartie, ordreEcrit, numTour);
            ordreApplique = ordreEcrit;
            tourApplique = numTour;
        }
        versionEcriture++;
        etatLu = null;
        lireNouvellesActions();
    }

    private void enregistrerPion(Pion pion, EtatPion avant) {
        EtatPion apres = new EtatPion(pion);
        if (!avant.memesColonnes(apres)) {
            pionSQL.sauvegarder(pion);
        }
        List<Ingredient> retires = new ArrayList<>(avant.inventaire);
        retires.removeAll(apres.inventaire);
        List<Ingredient> ajoutes = new ArrayList<>(apres.inventaire);
        ajoutes.removeAll(avant.inventaire);
        for (Ingredient ingredient : retires) {
            pionSQL.retirerIngredient(pion.getId(), ingredient.getId());
        }
        for (Ingredient ingredient : ajoutes) {
            pionSQL.ajouterIngredient(pion.getId(), ingredient.getId());
        }
        if (!avant.main.equals(apres.main)) {
            sauvegarderMain(pion);
        }
    }

    private void sauvegarderMain(Pion pion) {
        if (!enReseau) {
            return;
        }
        for (int emplacement = 1; emplacement <= TAILLE_MAIN; emplacement++) {
            carteSQL.retirerDeMain(pion.getId(), emplacement);
        }
        List<Carte> main = pion.getMain();
        for (int i = 0; i < main.size() && i < TAILLE_MAIN; i++) {
            carteSQL.poserDansMain(pion.getId(), i + 1, main.get(i).getId());
        }
    }

    /**
     * Note un événement : dans le journal tout de suite en local ; en réseau, il part
     * dans la table ACTION (et revient dans le journal à la lecture suivante).
     */
    private void noter(String type, Pion auteur, Carte carte, Pion cible, String texte) {
        if (enReseau) {
            // id_pion_auteur = poste qui écrit la ligne : il ne la rejouera pas en la relisant.
            actionsAEnvoyer.add(new ActionAEnvoyer(numTour, type, pionLocal, carte, cible, texte));
        } else if (!"DES".equals(type) && !"CHOIX".equals(type) && !"DE_MONSTRE".equals(type)) {
            ajouterLigneJournal(texte);
        } else if ("DES".equals(type)) {
            String[] v = texte.split(";");
            ajouterLigneJournal(auteur + " lance les dés : " + v[0] + " et " + v[1] + ".");
        } else if ("DE_MONSTRE".equals(type)) {
            ajouterLigneJournal("Dé des monstres : " + FaceMonstre.deValeur(Integer.parseInt(texte)).getAnnonce());
        }
    }

    private void ajouterAnnonce(String texte, String icone) {
        annonces.add(new Annonce(texte, icone));
        if (annonces.size() > 4) {
            annonces.remove(0);
        }
    }

    private void ajouterLigneJournal(String texte) {
        journal.add(texte);
        if (journal.size() > JOURNAL_MAX) {
            journal.remove(0);
        }
    }

    // ================================================================= outils

    private void completerMain(Pion pion, int nombre) {
        while (pion.getMain().size() < nombre) {
            Carte carte = pioche.tirer();
            if (carte == null) {
                return;
            }
            pion.getMain().add(carte);
        }
    }

    private Pion trouverPion(int id) {
        for (Pion pion : pions) {
            if (pion.getId() == id) {
                return pion;
            }
        }
        return null;
    }

    private Pion trouverPionParOrdre(int ordre) {
        for (Pion pion : pions) {
            if (pion.getOrdre() == ordre) {
                return pion;
            }
        }
        return null;
    }

    private static String capitaliser(String texte) {
        return texte.isEmpty() ? texte : Character.toUpperCase(texte.charAt(0)) + texte.substring(1);
    }

    /**
     * Les 4 recettes de la partie locale (mêmes plats que la table RECETTE).
     *
     * @return Tajine, Couscous, Burger, Poulet aux légumes
     */
    private List<Recette> creerRecettesLocales() {
        String[][] plats = {
            {"Tajine", "AGNEAU", "CAROTTE", "POMME_DE_TERRE", "OIGNON"},
            {"Couscous", "POULET", "BLE", "COURGETTE", "CAROTTE"},
            {"Burger", "BOEUF", "BLE", "TOMATE", "OIGNON"},
            {"Poulet aux légumes", "POULET", "POMME_DE_TERRE", "COURGETTE", "TOMATE"}
        };
        List<Recette> recettes = new ArrayList<>();
        for (int i = 0; i < plats.length; i++) {
            List<Ingredient> ingredients = new ArrayList<>();
            for (int j = 1; j < plats[i].length; j++) {
                ingredients.add(plateau.getIngredient(plats[i][j]));
            }
            recettes.add(new Recette(i + 1, plats[i][0], ingredients));
        }
        return recettes;
    }

    // ================================================================= petites classes

    /**
     * Grande bannière au centre de l'écran (début de tour, double, monstres, victoire).
     */
    public static final class Banniere {

        private final String titre;
        private final String detail;
        private final String icone;
        private final Color couleur;
        private final long debut;
        private final long duree;

        private Banniere(String titre, String detail, String icone, Color couleur, long duree) {
            this.titre = titre;
            this.detail = detail;
            this.icone = icone;
            this.couleur = couleur;
            this.debut = Horloge.maintenant();
            this.duree = duree;
        }

        /** @return titre */
        public String getTitre() {
            return titre;
        }

        /** @return ligne de détail (peut être null) */
        public String getDetail() {
            return detail;
        }

        /** @return icône (peut être null) */
        public String getIcone() {
            return icone;
        }

        /** @return couleur d'accent */
        public Color getCouleur() {
            return couleur;
        }

        /** @return avancement de 0 à 1 */
        public double avancement() {
            return Horloge.avancement(debut, duree);
        }
    }

    /**
     * Petite bulle d'information (en haut de l'écran).
     */
    public static final class Annonce {

        /** Durée d'affichage. */
        public static final long DUREE = 4200;

        private final String texte;
        private final String icone;
        private final long debut;

        private Annonce(String texte, String icone) {
            this.texte = texte;
            this.icone = icone;
            this.debut = Horloge.maintenant();
        }

        /** @return le texte */
        public String getTexte() {
            return texte;
        }

        /** @return l'icône (peut être null) */
        public String getIcone() {
            return icone;
        }

        /** @return avancement de 0 à 1 */
        public double avancement() {
            return Horloge.avancement(debut, DUREE);
        }
    }

    /**
     * Carte en train d'être jouée : elle grandit au centre de l'écran puis vole vers sa cible.
     */
    public static final class CarteEnJeu {

        /** Durée totale de l'animation. */
        public static final long DUREE = 1150;
        /** Instant où la carte touche sa cible (l'effet s'applique). */
        public static final long ARRIVEE = 900;

        private final Carte carte;
        private final Pion auteur;
        private final Pion cible;
        private final long debut;

        private CarteEnJeu(Carte carte, Pion auteur, Pion cible) {
            this.carte = carte;
            this.auteur = auteur;
            this.cible = cible;
            this.debut = Horloge.maintenant();
        }

        /** @return la carte */
        public Carte getCarte() {
            return carte;
        }

        /** @return le joueur qui la joue */
        public Pion getAuteur() {
            return auteur;
        }

        /** @return la cible (null si la carte n'en a pas) */
        public Pion getCible() {
            return cible;
        }

        /** @return avancement de 0 à 1 */
        public double avancement() {
            return Horloge.avancement(debut, DUREE);
        }
    }

    /**
     * Photo d'un pion (pour savoir ce qui a changé).
     */
    private static final class EtatPion {

        private final Zone zone;
        private final int indexCase;
        private final int toursBloques;
        private final boolean protegeCarte;
        private final int toursEpouvantail;
        private final boolean cibleAppat;
        private final int rang;
        private final int score;
        private final List<Ingredient> inventaire;
        private final List<Integer> main;

        private EtatPion(Pion pion) {
            zone = pion.getZone();
            indexCase = pion.getIndexCase();
            toursBloques = pion.getToursBloques();
            protegeCarte = pion.isProtegeCarte();
            toursEpouvantail = pion.getToursEpouvantail();
            cibleAppat = pion.isCibleAppat();
            rang = pion.getRang();
            score = pion.getScore();
            inventaire = new ArrayList<>(pion.getInventaire());
            main = new ArrayList<>();
            for (Carte c : pion.getMain()) {
                main.add(c.getId());
            }
        }

        private boolean memesColonnes(EtatPion autre) {
            return zone == autre.zone && indexCase == autre.indexCase && toursBloques == autre.toursBloques
                    && protegeCarte == autre.protegeCarte && toursEpouvantail == autre.toursEpouvantail
                    && cibleAppat == autre.cibleAppat && rang == autre.rang && score == autre.score;
        }
    }

    /**
     * État relu dans la base, appliqué quand plus rien ne bouge.
     */
    private static final class EtatLu {

        private final List<Pion> pions;
        private final int ordre;
        private final int numTour;
        private final String etat;
        private final int version;

        private EtatLu(List<Pion> pions, int ordre, int numTour, String etat, int version) {
            this.pions = pions;
            this.ordre = ordre;
            this.numTour = numTour;
            this.etat = etat;
            this.version = version;
        }
    }

    /**
     * Une ligne à écrire dans la table ACTION.
     */
    private static final class ActionAEnvoyer {

        private final int numTour;
        private final String type;
        private final Integer idPionAuteur;
        private final Integer idCarte;
        private final Integer idPionCible;
        private final String texte;

        private ActionAEnvoyer(int numTour, String type, Pion auteur, Carte carte, Pion cible, String texte) {
            this.numTour = numTour;
            this.type = type;
            this.idPionAuteur = auteur == null ? null : auteur.getId();
            this.idCarte = carte == null ? null : carte.getId();
            this.idPionCible = cible == null ? null : cible.getId();
            this.texte = texte.length() > TEXTE_MAX ? texte.substring(0, TEXTE_MAX) : texte;
        }
    }
}
