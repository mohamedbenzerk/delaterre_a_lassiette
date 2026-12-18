/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Le pion d'un joueur : son état de jeu (position, recette, ingrédients, cartes, protections)
 * et son animation (sauts de case en case).
 * <p>
 * La position est gardée comme dans la base (zone + index_case). Les sauts sont rangés
 * dans une file d'étapes ; une étape peut lancer une action à l'arrivée (ramasser un
 * ingrédient, appliquer l'effet d'une case…). Ainsi ce qui se passe dans le jeu arrive
 * au moment où le joueur le voit à l'écran.
 */
public class Pion implements Dessinable, Animable {

    /** Rayon du socle du pion. */
    public static final int RAYON = 17;

    private static final long DUREE_SAUT = 230;
    private static final long DUREE_RECUL = 170;
    private static final long DUREE_ECRASEMENT = 160;
    private static final long DUREE_COUP = 450;
    private static final Color OMBRE = new Color(20, 30, 10, 90);

    // ---- identité
    private final int id;
    private final String pseudo;
    private final String couleur;
    private final int ordre;

    // ---- état de jeu (colonnes de la table PION)
    private Plateau plateau;
    private Zone zone = Zone.FERME;
    private int indexCase;
    private Recette recette;
    private final List<Ingredient> inventaire = new ArrayList<>();
    private final List<Carte> main = new ArrayList<>();
    private int toursBloques;
    private boolean protegeCarte;
    private int toursEpouvantail;
    private boolean cibleAppat;
    private boolean pret;
    private int rang;
    private int score;

    // ---- animation
    private double x;
    private double y;
    private double hauteur;
    private double decalageX;
    private double decalageY;
    private double echelle = 1;
    private boolean actif;
    private final Deque<Etape> etapes = new ArrayDeque<>();
    private Etape etapeCourante;
    private long debutEtape;
    private double departX;
    private double departY;
    private long debutEcrasement = -10_000;
    private long debutCoup = -10_000;

    /**
     * @param id identifiant en base (id_pion)
     * @param pseudo pseudo du joueur
     * @param couleur "BLEU", "ROUGE", "VERT" ou "JAUNE"
     * @param ordre ordre de jeu (1 à 4)
     */
    public Pion(int id, String pseudo, String couleur, int ordre) {
        this.id = id;
        this.pseudo = pseudo;
        this.couleur = couleur;
        this.ordre = ordre;
    }

    // ================================================================= identité

    /** @return identifiant en base */
    public int getId() {
        return id;
    }

    /** @return pseudo du joueur */
    public String getPseudo() {
        return pseudo;
    }

    /** @return "BLEU", "ROUGE", "VERT" ou "JAUNE" */
    public String getCouleur() {
        return couleur;
    }

    /** @return la couleur du joueur pour le dessin */
    public Color getCouleurAffichage() {
        return couleurDe(couleur);
    }

    /**
     * @param nom "BLEU", "ROUGE", "VERT" ou "JAUNE"
     * @return couleur à afficher
     */
    public static Color couleurDe(String nom) {
        switch (nom == null ? "" : nom) {
            case "ROUGE":
                return new Color(226, 76, 76);
            case "VERT":
                return new Color(52, 168, 90);
            case "JAUNE":
                return new Color(240, 176, 30);
            default:
                return new Color(59, 125, 216);
        }
    }

    /** @return ordre de jeu (1 à 4) */
    public int getOrdre() {
        return ordre;
    }

    // ================================================================= position

    /** @return zone actuelle */
    public Zone getZone() {
        return zone;
    }

    /** @return numéro de la case dans la zone */
    public int getIndexCase() {
        return indexCase;
    }

    /**
     * Place le pion (lecture de la base). L'affichage suit quand le plateau est connu.
     *
     * @param zone zone
     * @param indexCase numéro de la case dans la zone
     */
    public void setPosition(Zone zone, int indexCase) {
        this.zone = zone;
        this.indexCase = indexCase;
        if (plateau != null && !estEnMouvement()) {
            Case c = plateau.getCase(zone, indexCase);
            x = c.getX();
            y = c.getY();
        }
    }

    /**
     * Relie le pion au plateau et le pose sur sa case.
     *
     * @param plateau le plateau
     */
    public void setPlateau(Plateau plateau) {
        this.plateau = plateau;
        Case c = plateau.getCase(zone, indexCase);
        x = c.getX();
        y = c.getY();
    }

    /** @return indice de la case sur tout le parcours (0 = Départ) */
    public int getPosition() {
        return plateau == null ? 0 : plateau.indexGlobal(zone, indexCase);
    }

    /**
     * Change la position logique (sans animation).
     *
     * @param indexGlobal case sur tout le parcours
     */
    public void placer(int indexGlobal) {
        Case c = plateau.getCase(indexGlobal);
        zone = c.getZone();
        indexCase = c.getIndex();
    }

    /** @return la case où se trouve le pion */
    public Case getCase() {
        return plateau.getCase(getPosition());
    }

    /** @return avance sur le parcours (sert au classement des joueurs non arrivés) */
    public int progression() {
        return getPosition() * 10 + inventaire.size();
    }

    /** @return vrai si le pion est arrivé à l'Assiette (rang attribué) */
    public boolean estFini() {
        return rang > 0;
    }

    // ================================================================= recette et ingrédients

    /** @return recette choisie, ou null */
    public Recette getRecette() {
        return recette;
    }

    /** @param recette recette choisie */
    public void setRecette(Recette recette) {
        this.recette = recette;
    }

    /** @return ingrédients ramassés (liste non modifiable) */
    public List<Ingredient> getInventaire() {
        return Collections.unmodifiableList(inventaire);
    }

    /**
     * Ajoute un ingrédient (s'il n'y est pas déjà).
     *
     * @param ingredient l'ingrédient
     */
    public void ajouterIngredient(Ingredient ingredient) {
        if (ingredient != null && !inventaire.contains(ingredient)) {
            inventaire.add(ingredient);
        }
    }

    /**
     * @param ingredient un ingrédient
     * @return vrai si la recette en a besoin et qu'il n'est pas encore ramassé
     */
    public boolean aBesoinDe(Ingredient ingredient) {
        return recette != null && recette.trouver(ingredient) != null && !inventaire.contains(ingredient);
    }

    /** @return vrai si les ingrédients de la recette sont tous ramassés */
    public boolean aTousLesIngredients() {
        return recette != null && inventaire.containsAll(recette.getIngredients());
    }

    // ================================================================= cartes et protections

    /** @return la main (modifiable : le jeu y ajoute et retire des cartes) */
    public List<Carte> getMain() {
        return main;
    }

    /** @return nombre de tours à passer */
    public int getToursBloques() {
        return toursBloques;
    }

    /** @param n nombre de tours à passer */
    public void setToursBloques(int n) {
        toursBloques = Math.max(0, n);
    }

    /** @return vrai si un Bouclier protège le pion de la prochaine attaque */
    public boolean isProtegeCarte() {
        return protegeCarte;
    }

    /** @param b vrai pour protéger le pion */
    public void setProtegeCarte(boolean b) {
        protegeCarte = b;
    }

    /** @return nombre de tours des monstres pendant lesquels l'Épouvantail protège le pion */
    public int getToursEpouvantail() {
        return toursEpouvantail;
    }

    /** @param n nombre de tours de protection */
    public void setToursEpouvantail(int n) {
        toursEpouvantail = Math.max(0, n);
    }

    /** @return vrai si un Appât attire les monstres vers ce pion */
    public boolean isCibleAppat() {
        return cibleAppat;
    }

    /** @param b vrai si le pion est la cible d'un Appât */
    public void setCibleAppat(boolean b) {
        cibleAppat = b;
    }

    /** @return vrai si le joueur est prêt (salle d'attente) */
    public boolean isPret() {
        return pret;
    }

    /** @param b vrai si le joueur est prêt */
    public void setPret(boolean b) {
        pret = b;
    }

    /** @return rang final (0 = pas encore classé) */
    public int getRang() {
        return rang;
    }

    /** @param rang rang final */
    public void setRang(int rang) {
        this.rang = rang;
    }

    /** @return points gagnés */
    public int getScore() {
        return score;
    }

    /** @param score points gagnés */
    public void setScore(int score) {
        this.score = score;
    }

    /**
     * Copie l'état lu dans la base (sauf la position, gérée par le jeu pour l'animer).
     * Les cartes déjà connues gardent le même objet (même identifiant, même place).
     *
     * @param source pion relu dans la base
     */
    public void copierEtat(Pion source) {
        recette = source.recette != null ? source.recette : recette;
        inventaire.clear();
        inventaire.addAll(source.inventaire);
        if (!memesCartes(main, source.main)) {
            main.clear();
            main.addAll(source.main);
        }
        toursBloques = source.toursBloques;
        protegeCarte = source.protegeCarte;
        toursEpouvantail = source.toursEpouvantail;
        cibleAppat = source.cibleAppat;
        pret = source.pret;
        rang = source.rang;
        score = source.score;
    }

    private static boolean memesCartes(List<Carte> a, List<Carte> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i).getId() != b.get(i).getId()) {
                return false;
            }
        }
        return true;
    }

    // ================================================================= animation

    /**
     * Ajoute un saut vers une case ; l'action est lancée à l'arrivée.
     *
     * @param indexGlobal case visée
     * @param recul vrai pour un saut en arrière (plus court, plus bas)
     * @param aLArrivee action à l'arrivée (peut être null)
     */
    public void sauter(int indexGlobal, boolean recul, Runnable aLArrivee) {
        etapes.addLast(Etape.saut(indexGlobal, recul ? DUREE_RECUL : DUREE_SAUT, recul ? 10 : 22, aLArrivee));
    }

    /**
     * Ajoute une pause dans les animations du pion.
     *
     * @param millisecondes durée
     */
    public void attendre(long millisecondes) {
        etapes.addLast(Etape.pause(millisecondes));
    }

    /**
     * Ajoute une action à lancer quand les étapes précédentes sont finies.
     *
     * @param action l'action
     */
    public void executer(Runnable action) {
        etapes.addLast(Etape.action(action));
    }

    /** Petit choc visuel (le pion tremble et rougit), par exemple quand il est attaqué. */
    public void encaisserCoup() {
        debutCoup = Horloge.maintenant();
    }

    /** @return vrai si le pion a encore des étapes d'animation */
    @Override
    public boolean estEnMouvement() {
        return etapeCourante != null || !etapes.isEmpty();
    }

    /**
     * @param actif vrai si c'est le tour de ce joueur (le pion est mis en valeur)
     */
    public void setActif(boolean actif) {
        this.actif = actif;
    }

    /**
     * Décalage quand plusieurs pions sont sur la même case (le pion y glisse doucement).
     *
     * @param dx décalage x
     * @param dy décalage y
     * @param echelleVisee taille (1 seul, plus petit à plusieurs)
     */
    public void setDecalage(double dx, double dy, double echelleVisee) {
        decalageX += (dx - decalageX) * 0.3;
        decalageY += (dy - decalageY) * 0.3;
        echelle += (echelleVisee - echelle) * 0.3;
    }

    /** @return x affiché (centre) */
    public double getXAffiche() {
        return x + decalageX;
    }

    /** @return y affiché (centre du socle) */
    public double getYAffiche() {
        return y + decalageY - hauteur;
    }

    @Override
    public void miseAJour() {
        // Plusieurs étapes peuvent finir pendant la même image (actions, pauses nulles).
        for (int garde = 0; garde < 20; garde++) {
            if (etapeCourante == null) {
                if (etapes.isEmpty()) {
                    return;
                }
                etapeCourante = etapes.pollFirst();
                debutEtape = Horloge.maintenant();
                departX = x;
                departY = y;
            }
            Etape e = etapeCourante;
            double t = Horloge.avancement(debutEtape, e.duree);
            if (e.type == Etape.Type.SAUT) {
                Case c = plateau.getCase(e.cible);
                double u = Easing.entreeSortieSinus(t);
                x = Easing.lerp(departX, c.getX(), u);
                y = Easing.lerp(departY, c.getY(), u);
                hauteur = Math.sin(Math.PI * t) * e.hauteurArc;
            }
            if (t < 1) {
                return;
            }
            etapeCourante = null;
            if (e.type == Etape.Type.SAUT) {
                hauteur = 0;
                debutEcrasement = Horloge.maintenant();
                Son.jouer(Son.Effet.PAS);
            }
            if (e.action != null) {
                e.action.run();
            }
        }
    }

    @Override
    public void rendu(Graphics2D g) {
        long maintenant = Horloge.maintenant();
        double cx = x + decalageX;
        double cy = y + decalageY;
        // secousse quand le pion est touché
        double coup = 1 - Horloge.avancement(debutCoup, DUREE_COUP);
        if (coup > 0) {
            cx += Math.sin(maintenant / 22.0) * 5 * coup;
        }
        // petit rebond d'attente quand c'est son tour
        double flottement = actif && !estEnMouvement() ? Math.abs(Math.sin(maintenant / 260.0)) * 5 : 0;
        double h = hauteur + flottement;
        double s = echelle;
        // ombre au sol (plus petite quand le pion est en l'air)
        double ombre = Math.max(0.55, 1 - h / 50);
        g.setColor(OMBRE);
        g.fill(new Ellipse2D.Double(cx - RAYON * s * ombre, cy + 9 * s - 5 * ombre, 2 * RAYON * s * ombre, 10 * s * ombre));
        if (actif) {
            double p = 0.5 + 0.5 * Math.sin(maintenant / 180.0);
            g.setStroke(new BasicStroke(3f));
            g.setColor(new Color(255, 236, 120, (int) (120 + 120 * p)));
            double r = (RAYON + 7 + 3 * p) * s;
            g.draw(new Ellipse2D.Double(cx - r, cy + 4 - r * 0.45, 2 * r, r * 0.9));
        }
        // écrasement à l'atterrissage
        double e = Horloge.avancement(debutEcrasement, DUREE_ECRASEMENT);
        double ecrase = e < 1 ? Math.sin(Math.PI * e) * 0.16 : 0;
        AffineTransform ancien = g.getTransform();
        g.translate(cx, cy - h);
        g.scale(s * (1 + ecrase), s * (1 - ecrase));
        dessinerJeton(g, coup);
        g.setTransform(ancien);
    }

    /**
     * Dessine le jeton centré en (0, 0) : socle de la couleur du joueur et personnage de la zone.
     */
    private void dessinerJeton(Graphics2D g, double coup) {
        Color c = getCouleurAffichage();
        if (coup > 0) {
            c = melanger(c, new Color(255, 60, 60), coup * 0.6);
        }
        g.setColor(Case.assombrir(c, 0.35));
        g.fill(new Ellipse2D.Double(-RAYON, -RAYON + 4, 2 * RAYON, 2 * RAYON));
        g.setPaint(new RadialGradientPaint(new Point2D.Double(-5, -8), RAYON * 1.4f,
                new float[]{0f, 1f}, new Color[]{Case.eclaircir(c, 0.35), c}));
        g.fill(new Ellipse2D.Double(-RAYON, -RAYON, 2 * RAYON, 2 * RAYON));
        g.setStroke(new BasicStroke(2.2f));
        g.setColor(new Color(255, 255, 255, 230));
        g.draw(new Ellipse2D.Double(-RAYON + 2.5, -RAYON + 2.5, 2 * RAYON - 5, 2 * RAYON - 5));
        Images.dessinerIcone(g, zone.getIconePion(), 0, -9, 30);
        if (protegeCarte) {
            g.setColor(new Color(90, 170, 255, 70));
            g.fill(new Ellipse2D.Double(-RAYON - 6, -RAYON - 14, 2 * RAYON + 12, 2 * RAYON + 18));
            g.setColor(new Color(90, 170, 255, 200));
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(-RAYON - 6, -RAYON - 14, 2 * RAYON + 12, 2 * RAYON + 18));
        }
        int petite = 16;
        double bx = RAYON - 2;
        if (toursBloques > 0) {
            Images.dessinerIcone(g, "bouchon", bx, -RAYON, petite);
            bx -= 14;
        }
        if (toursEpouvantail > 0) {
            Images.dessinerIcone(g, "epouvantail", bx, -RAYON, petite);
            bx -= 14;
        }
        if (cibleAppat) {
            Images.dessinerIcone(g, "appat", bx, -RAYON, petite);
        }
        if (rang == 1) {
            Images.dessinerIcone(g, "couronne", 0, -34, 22);
        }
    }

    private static Color melanger(Color a, Color b, double t) {
        return new Color((int) Easing.lerp(a.getRed(), b.getRed(), t), (int) Easing.lerp(a.getGreen(), b.getGreen(), t),
                (int) Easing.lerp(a.getBlue(), b.getBlue(), t));
    }

    @Override
    public String toString() {
        return pseudo;
    }

    /**
     * Une étape d'animation du pion : saut, pause ou action.
     */
    private static final class Etape {

        private enum Type { SAUT, PAUSE, ACTION }

        private final Type type;
        private final int cible;
        private final long duree;
        private final double hauteurArc;
        private final Runnable action;

        private Etape(Type type, int cible, long duree, double hauteurArc, Runnable action) {
            this.type = type;
            this.cible = cible;
            this.duree = duree;
            this.hauteurArc = hauteurArc;
            this.action = action;
        }

        private static Etape saut(int cible, long duree, double hauteurArc, Runnable action) {
            return new Etape(Type.SAUT, cible, duree, hauteurArc, action);
        }

        private static Etape pause(long duree) {
            return new Etape(Type.PAUSE, 0, duree, 0, null);
        }

        private static Etape action(Runnable action) {
            return new Etape(Type.ACTION, 0, 0, 0, action);
        }
    }
}
