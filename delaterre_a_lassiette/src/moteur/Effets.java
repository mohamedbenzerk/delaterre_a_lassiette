/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Effets visuels qui rendent le jeu vivant (« juice ») : poussière, étincelles, confettis,
 * icônes et textes qui s'envolent, secousse de l'écran.
 * <p>
 * Chaque particule connaît son instant de naissance : sa position est calculée avec le temps
 * écoulé (p = p0 + v·t + g·t²/2), donc l'effet ne dépend pas de la vitesse du PC.
 */
public class Effets implements Animable, Dessinable {

    private static final Color[] COULEURS_CONFETTIS = {
        new Color(239, 83, 80), new Color(66, 165, 245), new Color(102, 187, 106),
        new Color(255, 202, 40), new Color(171, 71, 188), new Color(255, 138, 101)
    };

    private final List<Particule> particules = new ArrayList<>();
    private final List<Flottant> flottants = new ArrayList<>();
    private final Random hasard = new Random();
    private long debutSecousse = -10_000;
    private double forceSecousse;
    private long dureeSecousse = 1;

    /**
     * Nuage de poussière (atterrissage, monstre qui frappe).
     *
     * @param x centre x
     * @param y centre y
     * @param nombre nombre de bouffées
     */
    public void poussiere(double x, double y, int nombre) {
        for (int i = 0; i < nombre; i++) {
            double a = hasard.nextDouble() * Math.PI * 2;
            double v = 40 + hasard.nextDouble() * 70;
            particules.add(new Particule(Particule.Forme.ROND, x, y + 8, Math.cos(a) * v, Math.sin(a) * v * 0.45 - 15,
                    0, 500 + hasard.nextInt(250), 6 + hasard.nextDouble() * 7, new Color(205, 180, 140)));
        }
    }

    /**
     * Gerbe d'étincelles (ingrédient ramassé, carte gagnée, dé choisi).
     *
     * @param x centre x
     * @param y centre y
     * @param couleur couleur principale
     * @param nombre nombre d'étincelles
     */
    public void etincelles(double x, double y, Color couleur, int nombre) {
        for (int i = 0; i < nombre; i++) {
            double a = hasard.nextDouble() * Math.PI * 2;
            double v = 90 + hasard.nextDouble() * 160;
            Color c = hasard.nextBoolean() ? couleur : new Color(255, 245, 170);
            particules.add(new Particule(Particule.Forme.ETOILE, x, y, Math.cos(a) * v, Math.sin(a) * v - 60,
                    320, 550 + hasard.nextInt(300), 3 + hasard.nextDouble() * 3, c));
        }
    }

    /**
     * Pluie de confettis sur tout l'écran (victoire).
     *
     * @param nombre nombre de confettis
     */
    public void confettis(int nombre) {
        for (int i = 0; i < nombre; i++) {
            double x = hasard.nextDouble() * Plateau.LARGEUR;
            double y = -20 - hasard.nextDouble() * 300;
            particules.add(new Particule(Particule.Forme.CONFETTI, x, y, -40 + hasard.nextDouble() * 80,
                    60 + hasard.nextDouble() * 80, 90, 3500 + hasard.nextInt(1500), 5 + hasard.nextDouble() * 4,
                    COULEURS_CONFETTIS[hasard.nextInt(COULEURS_CONFETTIS.length)]));
        }
    }

    /**
     * Une icône apparaît avec un rebond puis monte en s'effaçant (ingrédient ramassé…).
     *
     * @param x centre x
     * @param y centre y
     * @param icone nom de l'icône
     */
    public void icone(double x, double y, String icone) {
        flottants.add(new Flottant(x, y, icone, null, null, 1300));
    }

    /**
     * Un texte monte en s'effaçant (« -2 », « +1 carte »…).
     *
     * @param x centre x
     * @param y centre y
     * @param texte le texte
     * @param couleur sa couleur
     */
    public void texte(double x, double y, String texte, Color couleur) {
        flottants.add(new Flottant(x, y, null, texte, couleur, 1300));
    }

    /**
     * Secoue l'écran (choc, attaque).
     *
     * @param force amplitude en pixels
     * @param duree durée en millisecondes
     */
    public void secouer(double force, long duree) {
        debutSecousse = Horloge.maintenant();
        forceSecousse = force;
        dureeSecousse = duree;
    }

    /** @return décalage x de l'écran dû à la secousse */
    public double getSecousseX() {
        double reste = 1 - Horloge.avancement(debutSecousse, dureeSecousse);
        return reste <= 0 ? 0 : Math.sin(Horloge.maintenant() / 17.0) * forceSecousse * reste;
    }

    /** @return décalage y de l'écran dû à la secousse */
    public double getSecousseY() {
        double reste = 1 - Horloge.avancement(debutSecousse, dureeSecousse);
        return reste <= 0 ? 0 : Math.cos(Horloge.maintenant() / 23.0) * forceSecousse * 0.6 * reste;
    }

    /** @return toujours faux : les effets ne bloquent jamais le jeu */
    @Override
    public boolean estEnMouvement() {
        return false;
    }

    @Override
    public void miseAJour() {
        long maintenant = Horloge.maintenant();
        particules.removeIf(p -> maintenant - p.naissance > p.duree);
        flottants.removeIf(f -> maintenant - f.naissance > f.duree);
    }

    @Override
    public void rendu(Graphics2D g) {
        long maintenant = Horloge.maintenant();
        Composite ancien = g.getComposite();
        for (Particule p : particules) {
            p.dessiner(g, maintenant);
        }
        for (Flottant f : flottants) {
            f.dessiner(g, maintenant);
        }
        g.setComposite(ancien);
    }

    /**
     * Une particule (position calculée avec le temps écoulé).
     */
    private static final class Particule {

        private enum Forme { ROND, ETOILE, CONFETTI }

        private final Forme forme;
        private final double x0;
        private final double y0;
        private final double vx;
        private final double vy;
        private final double gravite;
        private final long naissance;
        private final long duree;
        private final double taille;
        private final Color couleur;
        private final double tourne;

        private Particule(Forme forme, double x0, double y0, double vx, double vy, double gravite, long duree,
                double taille, Color couleur) {
            this.forme = forme;
            this.x0 = x0;
            this.y0 = y0;
            this.vx = vx;
            this.vy = vy;
            this.gravite = gravite;
            this.naissance = Horloge.maintenant();
            this.duree = duree;
            this.taille = taille;
            this.couleur = couleur;
            this.tourne = (x0 * 7 + y0 * 13) % 10 - 5;
        }

        private void dessiner(Graphics2D g, long maintenant) {
            double t = (maintenant - naissance) / 1000.0;
            double vie = Math.min(1, (maintenant - naissance) / (double) duree);
            double x = x0 + vx * t;
            double y = y0 + vy * t + 0.5 * gravite * t * t;
            float alpha = (float) Math.max(0, 1 - vie);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha * (forme == Forme.ROND ? 0.55f : 1f)));
            g.setColor(couleur);
            switch (forme) {
                case ROND: {
                    double r = taille * (1 + vie * 1.6);
                    g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
                    break;
                }
                case ETOILE: {
                    double r = taille * (1 - vie * 0.6);
                    g.setStroke(new BasicStroke((float) Math.max(1, r * 0.6), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g.draw(new java.awt.geom.Line2D.Double(x - r, y, x + r, y));
                    g.draw(new java.awt.geom.Line2D.Double(x, y - r, x, y + r));
                    break;
                }
                default: {
                    AffineTransform ancien = g.getTransform();
                    g.translate(x + Math.sin(t * 3 + tourne) * 18, y);
                    g.rotate(t * tourne);
                    g.scale(1, Math.abs(Math.cos(t * 5 + tourne)) + 0.2);
                    g.fill(new Rectangle2D.Double(-taille / 2, -taille / 4, taille, taille / 2));
                    g.setTransform(ancien);
                    break;
                }
            }
        }
    }

    /**
     * Une icône ou un texte qui apparaît avec un rebond puis monte en s'effaçant.
     */
    private static final class Flottant {

        private final double x;
        private final double y;
        private final String icone;
        private final String texte;
        private final Color couleur;
        private final long naissance;
        private final long duree;

        private Flottant(double x, double y, String icone, String texte, Color couleur, long duree) {
            this.x = x;
            this.y = y;
            this.icone = icone;
            this.texte = texte;
            this.couleur = couleur;
            this.naissance = Horloge.maintenant();
            this.duree = duree;
        }

        private void dessiner(Graphics2D g, long maintenant) {
            double t = Math.min(1, (maintenant - naissance) / (double) duree);
            double apparition = Easing.sortieRetour(Math.min(1, t * 4));
            double montee = Easing.sortieQuad(t) * 46;
            float alpha = (float) (t < 0.7 ? 1 : 1 - (t - 0.7) / 0.3);
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0, alpha)));
            AffineTransform ancien = g.getTransform();
            g.translate(x, y - 30 - montee);
            g.scale(apparition, apparition);
            if (icone != null) {
                g.setColor(new Color(255, 255, 255, 200));
                g.fill(new Ellipse2D.Double(-22, -22, 44, 44));
                Images.dessinerIcone(g, icone, 0, 0, 34);
            } else {
                Font police = Polices.titre(26f);
                g.setFont(police);
                FontMetrics fm = g.getFontMetrics();
                int w = fm.stringWidth(texte);
                g.setColor(new Color(40, 30, 20, 200));
                for (int dx = -2; dx <= 2; dx += 2) {
                    for (int dy = -2; dy <= 2; dy += 2) {
                        g.drawString(texte, -w / 2 + dx, fm.getAscent() / 2 - 2 + dy);
                    }
                }
                g.setColor(couleur);
                g.drawString(texte, -w / 2, fm.getAscent() / 2 - 2);
            }
            g.setTransform(ancien);
        }
    }
}
