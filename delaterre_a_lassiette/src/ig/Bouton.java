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
import java.awt.geom.RoundRectangle2D;
import moteur.Images;
import moteur.Son;

/**
 * Bouton arrondi en relief : il se soulève au survol et s'enfonce quand on clique.
 */
public class Bouton extends Composant {

    private String texte;
    private String icone;
    private Color couleur;
    private final Runnable action;
    private final Font police;
    private boolean choisi;

    /**
     * @param texte texte du bouton
     * @param icone icône à gauche (peut être null)
     * @param couleur couleur du bouton
     * @param x gauche
     * @param y haut
     * @param largeur largeur
     * @param hauteur hauteur
     * @param action action au clic
     */
    public Bouton(String texte, String icone, Color couleur, double x, double y, double largeur, double hauteur,
            Runnable action) {
        super(x, y, largeur, hauteur);
        this.texte = texte;
        this.icone = icone;
        this.couleur = couleur;
        this.action = action;
        this.police = hauteur < 44 ? Theme.titre((float) Math.max(14, hauteur * 0.45)) : Theme.titre(22f);
    }

    /** @param texte nouveau texte */
    public void setTexte(String texte) {
        this.texte = texte;
    }

    /** @param couleur nouvelle couleur */
    public void setCouleur(Color couleur) {
        this.couleur = couleur;
    }

    /** @param icone nouvelle icône */
    public void setIcone(String icone) {
        this.icone = icone;
    }

    /** @param choisi vrai pour montrer le bouton comme sélectionné (choix parmi plusieurs) */
    public void setChoisi(boolean choisi) {
        this.choisi = choisi;
    }

    @Override
    public void clic() {
        if (estActif() && action != null) {
            Son.jouer(Son.Effet.CLIC);
            action.run();
        }
    }

    @Override
    public void rendu(Graphics2D g) {
        if (!estVisible()) {
            return;
        }
        Color c = estActif() ? couleur : new Color(176, 168, 158);
        double relief = estAppuye() && estActif() ? 1 : 5;
        double levee = estActif() && !estAppuye() ? survol * 2 : 0;
        double haut = y - levee + (5 - relief);
        double r = Math.min(hauteur, 26);
        Composite ancien = Theme.opacite(g, estActif() ? 1 : 0.85);
        Theme.ombre(g, x, haut, largeur, hauteur, r, 0.8);
        g.setColor(Theme.assombrir(c, 0.32));
        g.fill(new RoundRectangle2D.Double(x, haut + relief, largeur, hauteur, r, r));
        Color clair = Theme.eclaircir(c, 0.22 + 0.12 * survol);
        g.setPaint(new GradientPaint(0, (float) haut, clair, 0, (float) (haut + hauteur), c));
        RoundRectangle2D forme = new RoundRectangle2D.Double(x, haut, largeur, hauteur, r, r);
        g.fill(forme);
        g.setColor(new Color(255, 255, 255, 70));
        g.fill(new RoundRectangle2D.Double(x + 4, haut + 3, largeur - 8, hauteur * 0.42, r * 0.8, r * 0.8));
        if (choisi) {
            g.setStroke(new BasicStroke(3.5f));
            g.setColor(Theme.OR);
            g.draw(new RoundRectangle2D.Double(x - 3, haut - 3, largeur + 6, hauteur + 6, r + 4, r + 4));
        }
        g.setFont(police);
        int largeurTexte = texte == null ? 0 : g.getFontMetrics().stringWidth(texte);
        int tailleIcone = (int) Math.round(hauteur * 0.62);
        double total = largeurTexte + (icone != null ? tailleIcone + (largeurTexte > 0 ? 10 : 0) : 0);
        double depart = x + (largeur - total) / 2;
        double milieu = haut + hauteur / 2;
        if (icone != null) {
            Images.dessinerIcone(g, icone, depart + tailleIcone / 2.0, milieu, tailleIcone);
            depart += tailleIcone + 10;
        }
        if (texte != null && !texte.isEmpty()) {
            float base = (float) (milieu + g.getFontMetrics().getAscent() * 0.36);
            g.setColor(new Color(0, 0, 0, 60));
            g.drawString(texte, (float) depart, base + 2);
            g.setColor(Color.WHITE);
            g.drawString(texte, (float) depart, base);
        }
        g.setComposite(ancien);
    }
}
