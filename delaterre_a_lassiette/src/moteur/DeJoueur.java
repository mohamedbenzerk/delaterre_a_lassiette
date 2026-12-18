/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.Random;

/**
 * Dé classique des joueurs : faces avec des points, bord de la couleur du joueur.
 */
public class DeJoueur extends De {

    /** Positions des points sur une grille 3 x 3 (-1, 0, 1) pour chaque face. */
    private static final int[][][] POINTS = {
        {},
        {{0, 0}},
        {{-1, -1}, {1, 1}},
        {{-1, -1}, {0, 0}, {1, 1}},
        {{-1, -1}, {1, -1}, {-1, 1}, {1, 1}},
        {{-1, -1}, {1, -1}, {0, 0}, {-1, 1}, {1, 1}},
        {{-1, -1}, {1, -1}, {-1, 0}, {1, 0}, {-1, 1}, {1, 1}}
    };
    private static final Color IVOIRE = new Color(255, 253, 246);
    private static final Color IVOIRE_OMBRE = new Color(232, 226, 210);
    private static final Color POINT = new Color(52, 44, 40);
    private static final Color POINT_UN = new Color(214, 48, 49);

    private Color couleur = new Color(120, 110, 100);

    /**
     * @param hasard générateur pour l'animation
     * @param taille côté en pixels
     */
    public DeJoueur(Random hasard, double taille) {
        super(hasard, taille);
    }

    /**
     * @param couleur couleur du joueur qui lance (bord du dé)
     */
    public void setCouleur(Color couleur) {
        this.couleur = couleur;
    }

    @Override
    protected Color couleurHaut() {
        return IVOIRE;
    }

    @Override
    protected Color couleurBas() {
        return IVOIRE_OMBRE;
    }

    @Override
    protected Color couleurBord() {
        return couleur;
    }

    @Override
    protected void dessinerFace(Graphics2D g, int face, double cote) {
        double ecart = cote * 0.25;
        double r = face == 1 ? cote * 0.12 : cote * 0.085;
        g.setColor(face == 1 ? POINT_UN : POINT);
        for (int[] p : POINTS[face]) {
            g.fill(new Ellipse2D.Double(p[0] * ecart - r, p[1] * ecart - r, 2 * r, 2 * r));
        }
    }
}
