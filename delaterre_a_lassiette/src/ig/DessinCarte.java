/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import moteur.Carte;
import moteur.Images;

/**
 * Dessine les cartes (face et dos). Toutes les cartes ont la même mise en page :
 * bandeau de la couleur de la famille, grande icône, nom, effet.
 */
public final class DessinCarte {

    /** Largeur d'une carte à l'échelle 1. */
    public static final int LARGEUR = 104;
    /** Hauteur d'une carte à l'échelle 1. */
    public static final int HAUTEUR = 146;

    private static final Font FAMILLE = Theme.gras(10f);
    private static final Font NOM = Theme.titre(16f);
    private static final Font EFFET = Theme.texte(10.5f);

    private DessinCarte() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * Dessine la face d'une carte.
     *
     * @param g contexte
     * @param carte la carte
     * @param cx centre x
     * @param cy centre y
     * @param echelle taille (1 = 104 x 146)
     * @param angle rotation en radians
     * @param lueur couleur d'une lueur autour (null pour aucune)
     * @param alpha opacité de 0 à 1
     */
    public static void face(Graphics2D g, Carte carte, double cx, double cy, double echelle, double angle,
            Color lueur, double alpha) {
        AffineTransform ancien = g.getTransform();
        Composite ancienComposite = Theme.opacite(g, alpha);
        g.translate(cx, cy);
        g.rotate(angle);
        g.scale(echelle, echelle);
        double l = LARGEUR;
        double h = HAUTEUR;
        Color famille = carte.getCouleur();
        if (lueur != null) {
            for (int i = 4; i >= 1; i--) {
                g.setColor(Theme.transparence(lueur, 55 - i * 10));
                g.fill(new RoundRectangle2D.Double(-l / 2 - i * 3, -h / 2 - i * 3, l + i * 6, h + i * 6, 16 + i * 3, 16 + i * 3));
            }
        }
        Theme.ombre(g, -l / 2, -h / 2, l, h, 14, 0.9);
        Shape corps = new RoundRectangle2D.Double(-l / 2, -h / 2, l, h, 14, 14);
        g.setPaint(new GradientPaint(0, (float) (-h / 2), new Color(255, 253, 247), 0, (float) (h / 2), new Color(246, 236, 218)));
        g.fill(corps);
        // bandeau de la famille
        Shape ancienClip = g.getClip();
        g.clip(corps);
        g.setColor(famille);
        g.fillRect((int) (-l / 2), (int) (-h / 2), (int) l, 22);
        g.setClip(ancienClip);
        Theme.texteCentre(g, carte.getNomFamille().toUpperCase(), 0, -h / 2 + 15.5, FAMILLE, Color.WHITE);
        // icône
        g.setColor(Theme.eclaircir(famille, 0.78));
        g.fill(new Ellipse2D.Double(-29, -h / 2 + 27, 58, 58));
        Images.dessinerIcone(g, carte.getNomIcone(), 0, -h / 2 + 56, 44);
        // nom et effet
        Theme.texteCentre(g, carte.getNom(), 0, 22, NOM, Theme.TEXTE);
        List<String> lignes = Theme.couper(g, carte.getDescription(), EFFET, l - 14);
        for (int i = 0; i < lignes.size() && i < 3; i++) {
            Theme.texteCentre(g, lignes.get(i), 0, 39 + i * 13, EFFET, Theme.TEXTE_DOUX);
        }
        g.setStroke(new BasicStroke(3f));
        g.setColor(famille);
        g.draw(corps);
        g.setTransform(ancien);
        g.setComposite(ancienComposite);
    }

    /**
     * Dessine le dos d'une carte (cartes des adversaires).
     *
     * @param g contexte
     * @param cx centre x
     * @param cy centre y
     * @param echelle taille
     * @param angle rotation
     */
    public static void dos(Graphics2D g, double cx, double cy, double echelle, double angle) {
        AffineTransform ancien = g.getTransform();
        g.translate(cx, cy);
        g.rotate(angle);
        g.scale(echelle, echelle);
        double l = LARGEUR;
        double h = HAUTEUR;
        Shape corps = new RoundRectangle2D.Double(-l / 2, -h / 2, l, h, 14, 14);
        g.setPaint(new GradientPaint(0, (float) (-h / 2), new Color(108, 170, 84), 0, (float) (h / 2), new Color(62, 120, 52)));
        g.fill(corps);
        g.setStroke(new BasicStroke(4f));
        g.setColor(new Color(255, 248, 230));
        g.draw(new RoundRectangle2D.Double(-l / 2 + 6, -h / 2 + 6, l - 12, h - 12, 10, 10));
        Images.dessinerIcone(g, "panier", 0, 0, 52);
        g.setStroke(new BasicStroke(2f));
        g.setColor(new Color(40, 80, 30));
        g.draw(corps);
        g.setTransform(ancien);
    }
}
