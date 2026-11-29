/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package ig;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import javax.swing.JPanel;
import moteur.Jeu;

/**
 * Zone de dessin du plateau (960 x 640) : appelle jeu.rendu() à chaque image,
 * puis affiche un bandeau pendant le tour du monstre.
 */
public final class PanneauPlateau extends JPanel {

    private static final int LARGEUR = 960;
    private static final int HAUTEUR = 640;
    private static final Color FOND_BANDEAU = new Color(60, 35, 20, 200);

    private transient Jeu jeu;

    /**
     * Crée le panneau du plateau.
     */
    public PanneauPlateau() {
        setPreferredSize(new Dimension(LARGEUR, HAUTEUR));
        setBackground(Theme.VERT);
        setFocusable(false);
    }

    /** @param jeu la partie à afficher (null : rien à afficher) */
    public void setJeu(Jeu jeu) {
        this.jeu = jeu;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (jeu == null) {
            return;
        }
        Graphics2D g2 = Theme.lisser(g.create());
        jeu.rendu(g2);
        if (jeu.estTourDuMonstre()) {
            dessinerBandeau(g2, "Tour du Sanglier…");
        }
        g2.dispose();
    }

    /**
     * Dessine un bandeau arrondi en haut du plateau.
     *
     * @param g2 contexte graphique
     * @param texte texte du bandeau
     */
    private void dessinerBandeau(Graphics2D g2, String texte) {
        g2.setFont(Theme.SOUS_TITRE);
        FontMetrics mesure = g2.getFontMetrics();
        int largeur = mesure.stringWidth(texte) + 40;
        int x = (LARGEUR - largeur) / 2;
        g2.setColor(FOND_BANDEAU);
        g2.fillRoundRect(x, 12, largeur, 40, 20, 20);
        g2.setColor(Color.WHITE);
        g2.drawString(texte, x + 20, 12 + 28);
    }
}
