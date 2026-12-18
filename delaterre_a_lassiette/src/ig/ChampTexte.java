/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

/**
 * Champ de saisie d'une ligne de texte (pseudo, nom de partie), dessiné dans le style du jeu.
 */
public class ChampTexte extends Composant {

    private static final Font POLICE = Theme.texte(21f);

    private final StringBuilder texte = new StringBuilder();
    private final String indication;
    private final int longueurMax;
    private boolean focus;
    private Runnable aLaValidation;

    /**
     * @param indication texte gris affiché quand le champ est vide
     * @param longueurMax nombre maximum de caractères
     * @param x gauche
     * @param y haut
     * @param largeur largeur
     * @param hauteur hauteur
     */
    public ChampTexte(String indication, int longueurMax, double x, double y, double largeur, double hauteur) {
        super(x, y, largeur, hauteur);
        this.indication = indication;
        this.longueurMax = longueurMax;
    }

    /** @param action action quand on appuie sur Entrée */
    public void setAction(Runnable action) {
        this.aLaValidation = action;
    }

    /** @return le texte saisi, sans espaces autour */
    public String getTexte() {
        return texte.toString().trim();
    }

    /** @param valeur nouveau texte */
    public void setTexte(String valeur) {
        texte.setLength(0);
        texte.append(valeur, 0, Math.min(valeur.length(), longueurMax));
    }

    @Override
    public boolean prendFocus() {
        return true;
    }

    @Override
    public void setFocus(boolean focus) {
        this.focus = focus;
    }

    @Override
    public void clic() {
        // le focus est donné par l'écran
    }

    @Override
    public void touche(KeyEvent e) {
        if (e.getID() == KeyEvent.KEY_TYPED) {
            char c = e.getKeyChar();
            if (c == '\b') {
                if (texte.length() > 0) {
                    texte.deleteCharAt(texte.length() - 1);
                }
            } else if (c == '\n' || c == '\r') {
                if (aLaValidation != null) {
                    aLaValidation.run();
                }
            } else if (!Character.isISOControl(c) && texte.length() < longueurMax
                    && (Character.isLetterOrDigit(c) || " _-'.".indexOf(c) >= 0)) {
                texte.append(c);
            }
        }
    }

    @Override
    public void rendu(Graphics2D g) {
        if (!estVisible()) {
            return;
        }
        Shape forme = new RoundRectangle2D.Double(x, y, largeur, hauteur, 16, 16);
        Theme.ombre(g, x, y, largeur, hauteur, 16, 0.5);
        g.setColor(Color.WHITE);
        g.fill(forme);
        g.setStroke(new BasicStroke(focus ? 3f : 2f));
        g.setColor(focus ? Theme.VERT : Theme.CREME_FONCE);
        g.draw(forme);
        g.setFont(POLICE);
        float base = (float) (y + hauteur / 2 + g.getFontMetrics().getAscent() * 0.36);
        if (texte.length() == 0 && !focus) {
            g.setColor(Theme.GRIS);
            g.drawString(indication, (float) (x + 16), base);
        } else {
            g.setColor(Theme.TEXTE);
            g.drawString(texte.toString(), (float) (x + 16), base);
            if (focus && (System.currentTimeMillis() / 500) % 2 == 0) {
                int l = g.getFontMetrics().stringWidth(texte.toString());
                g.fillRect((int) (x + 18 + l), (int) (y + hauteur * 0.25), 2, (int) (hauteur * 0.5));
            }
        }
    }
}
