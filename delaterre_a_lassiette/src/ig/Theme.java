/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package ig;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import moteur.Images;

/**
 * Couleurs, polices et petits outils communs à tous les écrans :
 * tous les écrans ont ainsi le même style (mêmes couleurs que les cartes du jeu).
 */
final class Theme {

    /** Largeur de la fenêtre. */
    static final int LARGEUR = 1280;
    /** Hauteur de la fenêtre. */
    static final int HAUTEUR = 640;

    static final Color CREME = new Color(253, 246, 227);
    static final Color CREME_FONCE = new Color(240, 228, 200);
    static final Color VERT = new Color(47, 93, 52);
    static final Color VERT_CLAIR = new Color(88, 150, 80);
    static final Color BRUN = new Color(140, 74, 42);
    static final Color TEXTE = new Color(51, 38, 28);
    static final Color ROUGE = new Color(190, 50, 40);
    static final Color OR = new Color(255, 200, 40);
    static final Color VOILE = new Color(20, 30, 20, 170);
    static final Color VOILE_CREME = new Color(253, 246, 227, 225);

    static final Font TITRE = new Font(Font.SANS_SERIF, Font.BOLD, 40);
    static final Font SOUS_TITRE = new Font(Font.SANS_SERIF, Font.BOLD, 22);
    static final Font NORMAL = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
    static final Font GRAS = new Font(Font.SANS_SERIF, Font.BOLD, 16);
    static final Font PETIT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);

    private static final String IMAGE_FOND = "resources/fond/fond_plateau.png";

    private Theme() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * Crée un bouton au style du jeu.
     *
     * @param texte texte du bouton
     * @param couleur couleur de fond (VERT, BRUN…)
     * @return le bouton
     */
    static JButton bouton(String texte, Color couleur) {
        JButton bouton = new JButton(texte);
        bouton.setFont(GRAS);
        bouton.setForeground(Color.WHITE);
        bouton.setBackground(couleur);
        bouton.setOpaque(true);
        bouton.setContentAreaFilled(true);
        bouton.setBorderPainted(false);
        bouton.setFocusPainted(false);
        bouton.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        bouton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return bouton;
    }

    /**
     * Crée un texte centré.
     *
     * @param texte le texte
     * @param police la police
     * @param couleur la couleur
     * @return l'étiquette
     */
    static JLabel texte(String texte, Font police, Color couleur) {
        JLabel etiquette = new JLabel(texte, SwingConstants.CENTER);
        etiquette.setFont(police);
        etiquette.setForeground(couleur);
        return etiquette;
    }

    /**
     * Peint le fond commun des écrans : le plateau en image, recouvert d'un voile crème,
     * et un bandeau vert en haut.
     *
     * @param g contexte graphique de l'écran
     * @param ecran l'écran à peindre
     */
    static void peindreFond(Graphics g, JComponent ecran) {
        Graphics2D g2 = (Graphics2D) g;
        BufferedImage fond = Images.charger(IMAGE_FOND);
        if (fond != null) {
            g2.drawImage(fond, 0, 0, ecran.getWidth(), ecran.getHeight(), null);
        }
        g2.setColor(VOILE_CREME);
        g2.fillRect(0, 0, ecran.getWidth(), ecran.getHeight());
        g2.setColor(VERT);
        g2.fillRect(0, 0, ecran.getWidth(), 8);
    }

    /**
     * Active le lissage des formes et du texte.
     *
     * @param g contexte graphique
     * @return le même contexte, en Graphics2D
     */
    static Graphics2D lisser(Graphics g) {
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g2;
    }

    /**
     * @param couleur couleur d'un pion : "BLEU", "ROUGE", "VERT" ou "JAUNE"
     * @return la couleur à l'écran
     */
    static Color couleurPion(String couleur) {
        switch (String.valueOf(couleur)) {
            case "ROUGE":
                return new Color(210, 50, 45);
            case "VERT":
                return new Color(40, 150, 60);
            case "JAUNE":
                return new Color(235, 185, 20);
            default:
                return new Color(40, 100, 210);
        }
    }

    /**
     * @param rang rang de 1 à 4
     * @return "1er", "2e", "3e" ou "4e"
     */
    static String texteRang(int rang) {
        return rang == 1 ? "1er" : rang + "e";
    }
}
