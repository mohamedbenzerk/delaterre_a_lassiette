/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;
import java.awt.Graphics2D;
import java.util.Random;

/**
 * Le dé des monstres : violet foncé, une icône par face (voir FaceMonstre).
 */
public class DeMonstre extends De {

    private static final Color HAUT = new Color(124, 77, 160);
    private static final Color BAS = new Color(82, 46, 112);
    private static final Color BORD = new Color(48, 24, 70);

    /**
     * @param hasard générateur pour l'animation
     * @param taille côté en pixels
     */
    public DeMonstre(Random hasard, double taille) {
        super(hasard, taille);
    }

    /** @return la face actuellement tirée */
    public FaceMonstre getFace() {
        return FaceMonstre.deValeur(getValeur());
    }

    @Override
    protected Color couleurHaut() {
        return HAUT;
    }

    @Override
    protected Color couleurBas() {
        return BAS;
    }

    @Override
    protected Color couleurBord() {
        return BORD;
    }

    @Override
    protected void dessinerFace(Graphics2D g, int face, double cote) {
        // Icône toujours préparée en 64 px puis agrandie : la taille du dé change pendant le roulement.
        double echelle = cote * 0.66 / 64;
        java.awt.geom.AffineTransform ancien = g.getTransform();
        g.scale(echelle, echelle);
        Images.dessinerIcone(g, FaceMonstre.deValeur(face).getIcone(), 0, 0, 64);
        g.setTransform(ancien);
    }
}
