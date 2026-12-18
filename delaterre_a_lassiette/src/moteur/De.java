/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.util.Random;

/**
 * Un dé à 6 faces animé : il roule (il tourne et change de face de plus en plus lentement),
 * rebondit en arrivant, puis montre sa valeur.
 * <p>
 * La valeur est choisie AVANT l'animation (par le poste qui lance) : l'animation ne fait
 * que la montrer. Ainsi tous les postes voient le même résultat.
 * <p>
 * Les sous-classes dessinent les faces (points pour le dé des joueurs, icônes pour le dé des monstres).
 */
public abstract class De implements Animable, Dessinable {

    /** Durée du roulement, en millisecondes. */
    public static final long DUREE_LANCER = 1100;
    private static final long DUREE_GLISSE = 380;

    private final Random hasard;
    private int valeur = 1;
    private int valeurFinale = 1;
    private double x;
    private double y;
    private double taille;
    private double angle;
    private boolean visible;

    // roulement
    private boolean roule;
    private long debutLancer;
    private double departX;
    private double departY;
    private double arriveeX;
    private double arriveeY;
    private double tours;
    private long prochainChangement;

    // glissement vers une autre place
    private boolean glisse;
    private long debutGlisse;
    private double glisseX0;
    private double glisseY0;
    private double glisseT0;
    private double glisseX1;
    private double glisseY1;
    private double glisseT1;

    // état d'affichage
    private boolean survole;
    private boolean choisi;
    private boolean grise;
    private double levee;

    /**
     * @param hasard générateur pour les faces montrées pendant le roulement
     * @param taille côté du dé en pixels
     */
    protected De(Random hasard, double taille) {
        this.hasard = hasard;
        this.taille = taille;
    }

    /**
     * Lance l'animation : le dé part de (x0, y0), roule et s'arrête en (x1, y1) sur la valeur donnée.
     *
     * @param valeurFinale valeur tirée (1 à 6)
     * @param x0 départ x
     * @param y0 départ y
     * @param x1 arrivée x
     * @param y1 arrivée y
     * @param tailleDe côté du dé pendant le roulement
     */
    public void lancer(int valeurFinale, double x0, double y0, double x1, double y1, double tailleDe) {
        this.valeurFinale = Math.max(1, Math.min(6, valeurFinale));
        this.departX = x0;
        this.departY = y0;
        this.arriveeX = x1;
        this.arriveeY = y1;
        this.x = x0;
        this.y = y0;
        this.taille = tailleDe;
        this.tours = 2 + hasard.nextDouble() * 1.5;
        this.debutLancer = Horloge.maintenant();
        this.prochainChangement = debutLancer;
        this.roule = true;
        this.glisse = false;
        this.visible = true;
        this.choisi = false;
        this.grise = false;
        this.valeur = 1 + hasard.nextInt(6);
    }

    /**
     * Fait glisser le dé (déjà arrêté) vers une nouvelle place et une nouvelle taille.
     *
     * @param x1 arrivée x
     * @param y1 arrivée y
     * @param nouvelleTaille côté à l'arrivée
     */
    public void glisserVers(double x1, double y1, double nouvelleTaille) {
        glisseX0 = x;
        glisseY0 = y;
        glisseT0 = taille;
        glisseX1 = x1;
        glisseY1 = y1;
        glisseT1 = nouvelleTaille;
        debutGlisse = Horloge.maintenant();
        glisse = true;
    }

    /**
     * Pose le dé directement (sans animation), par exemple pour l'afficher au repos.
     *
     * @param valeurAffichee valeur montrée
     * @param px centre x
     * @param py centre y
     * @param tailleDe côté
     */
    public void poser(int valeurAffichee, double px, double py, double tailleDe) {
        valeur = valeurAffichee;
        valeurFinale = valeurAffichee;
        x = px;
        y = py;
        taille = tailleDe;
        angle = 0;
        roule = false;
        glisse = false;
        visible = true;
    }

    @Override
    public void miseAJour() {
        long maintenant = Horloge.maintenant();
        if (roule) {
            double t = Horloge.avancement(debutLancer, DUREE_LANCER);
            x = Easing.lerp(departX, arriveeX, Easing.sortieCubique(t));
            y = Easing.lerp(departY, arriveeY, Easing.sortieRebond(t));
            angle = (1 - Easing.sortieCubique(t)) * tours * 2 * Math.PI;
            if (t < 0.82) {
                if (maintenant >= prochainChangement) {
                    int nouvelle;
                    do {
                        nouvelle = 1 + hasard.nextInt(6);
                    } while (nouvelle == valeur);
                    valeur = nouvelle;
                    prochainChangement = maintenant + (long) (45 + 220 * t);
                }
            } else {
                valeur = valeurFinale;
            }
            if (t >= 1) {
                roule = false;
                angle = 0;
                valeur = valeurFinale;
                Son.jouer(Son.Effet.DE_POSE);
            }
        } else if (glisse) {
            double t = Easing.sortieCubique(Horloge.avancement(debutGlisse, DUREE_GLISSE));
            x = Easing.lerp(glisseX0, glisseX1, t);
            y = Easing.lerp(glisseY0, glisseY1, t);
            taille = Easing.lerp(glisseT0, glisseT1, t);
            if (t >= 1) {
                glisse = false;
            }
        }
        double viseLevee = survole && !grise ? 8 : 0;
        levee += (viseLevee - levee) * 0.35;
    }

    /** @return vrai pendant le roulement ou le glissement */
    @Override
    public boolean estEnMouvement() {
        return roule || glisse;
    }

    /** @return valeur tirée (celle qui reste affichée à la fin) */
    public int getValeur() {
        return valeurFinale;
    }

    /** @return vrai si le dé est affiché */
    public boolean estVisible() {
        return visible;
    }

    /** @param visible vrai pour afficher le dé */
    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    /** @param survole vrai si la souris est sur le dé */
    public void setSurvole(boolean survole) {
        this.survole = survole;
    }

    /** @param choisi vrai si le joueur a choisi ce dé */
    public void setChoisi(boolean choisi) {
        this.choisi = choisi;
    }

    /** @param grise vrai pour un dé non choisi (affiché en transparence) */
    public void setGrise(boolean grise) {
        this.grise = grise;
    }

    /**
     * @param px x de la souris
     * @param py y de la souris
     * @return vrai si le point est sur le dé
     */
    public boolean contient(double px, double py) {
        return visible && Math.abs(px - x) <= taille / 2 + 4 && Math.abs(py - (y - levee)) <= taille / 2 + 4;
    }

    @Override
    public void rendu(Graphics2D g) {
        if (!visible) {
            return;
        }
        double t = roule ? Horloge.avancement(debutLancer, DUREE_LANCER) : 1;
        double grossissement = 1 + 0.22 * Math.sin(Math.PI * Math.min(1, t * 1.2));
        double cote = taille * grossissement;
        AffineTransform ancien = g.getTransform();
        java.awt.Composite ancienComposite = g.getComposite();
        if (grise) {
            g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, 0.45f));
        }
        // ombre au sol, plus petite quand le dé est « en l'air »
        g.setColor(new Color(0, 0, 0, 60));
        double ombre = cote * (roule ? 0.85 : 1);
        g.fill(new RoundRectangle2D.Double(x - ombre / 2 + 4, y - ombre / 2 + 7, ombre, ombre, ombre * 0.28, ombre * 0.28));
        g.translate(x, y - levee);
        g.rotate(angle);
        if (choisi) {
            double p = 0.5 + 0.5 * Math.sin(Horloge.maintenant() / 150.0);
            g.setColor(new Color(255, 230, 90, (int) (110 + 110 * p)));
            g.fill(new RoundRectangle2D.Double(-cote / 2 - 8, -cote / 2 - 8, cote + 16, cote + 16, cote * 0.4, cote * 0.4));
        }
        RoundRectangle2D corps = new RoundRectangle2D.Double(-cote / 2, -cote / 2, cote, cote, cote * 0.26, cote * 0.26);
        g.setColor(couleurBord());
        g.fill(new RoundRectangle2D.Double(-cote / 2, -cote / 2 + cote * 0.06, cote, cote, cote * 0.26, cote * 0.26));
        g.setPaint(new GradientPaint(0, (float) (-cote / 2), couleurHaut(), 0, (float) (cote / 2), couleurBas()));
        g.fill(corps);
        g.setStroke(new BasicStroke((float) Math.max(1.5, cote * 0.035)));
        g.setColor(couleurBord());
        g.draw(corps);
        dessinerFace(g, valeur, cote);
        g.setTransform(ancien);
        g.setComposite(ancienComposite);
    }

    /** @return centre x */
    public double getX() {
        return x;
    }

    /** @return centre y */
    public double getY() {
        return y;
    }

    /** @return couleur du haut du dé */
    protected abstract Color couleurHaut();

    /** @return couleur du bas du dé */
    protected abstract Color couleurBas();

    /** @return couleur du bord */
    protected abstract Color couleurBord();

    /**
     * Dessine une face, centrée en (0, 0).
     *
     * @param g contexte (déjà tourné et centré)
     * @param face valeur de 1 à 6
     * @param cote côté du dé
     */
    protected abstract void dessinerFace(Graphics2D g, int face, double cote);
}
