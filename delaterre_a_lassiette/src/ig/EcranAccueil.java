/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package ig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import javax.swing.JButton;
import javax.swing.JPanel;
import moteur.Images;
import moteur.Jeu;
import moteur.Pion;
import moteur.Plateau;
import moteur.TileMap;
import moteur.Zone;

/**
 * Écran d'accueil : titre du jeu, image miniature du plateau, et trois boutons
 * (jouer en réseau, partie locale sur un seul PC, quitter).
 */
public final class EcranAccueil extends JPanel {

    private static final Font GRAND_TITRE = new Font(Font.SANS_SERIF, Font.BOLD, 54);
    private static final int X_VIGNETTE = 70;
    private static final int Y_VIGNETTE = 150;
    private static final int LARGEUR_VIGNETTE = 510;
    private static final int HAUTEUR_VIGNETTE = 340;
    private static final int X_COLONNE = 660;
    private static final Color BOUTON_GRIS = new Color(110, 100, 90);
    private static final Color OMBRE = new Color(0, 0, 0, 90);
    private static final BasicStroke CADRE = new BasicStroke(6f);

    private final transient BufferedImage vignette;

    /**
     * Crée l'écran d'accueil.
     *
     * @param fenetre fenêtre principale (changement d'écran)
     */
    public EcranAccueil(FenetreDeJeu fenetre) {
        setLayout(null);
        setBackground(Theme.VERT);
        vignette = creerVignette();

        JButton reseau = Theme.bouton("Jouer en réseau", Theme.VERT_CLAIR);
        reseau.setBounds(X_COLONNE + 40, 330, 360, 50);
        reseau.addActionListener(e -> fenetre.afficherEcran(FenetreDeJeu.CONNEXION));
        add(reseau);

        JButton local = Theme.bouton("Partie locale (4 joueurs, 1 PC)", Theme.BRUN);
        local.setBounds(X_COLONNE + 40, 395, 360, 50);
        local.addActionListener(e -> fenetre.demarrerPartieLocale());
        add(local);

        JButton quitter = Theme.bouton("Quitter", BOUTON_GRIS);
        quitter.setBounds(X_COLONNE + 40, 460, 360, 50);
        quitter.addActionListener(e -> fenetre.quitter());
        add(quitter);
    }

    /**
     * Dessine une fois l'image miniature : le vrai plateau, avec des pions et le Sanglier.
     *
     * @return l'image, ou null si les ressources sont introuvables
     */
    private static BufferedImage creerVignette() {
        try {
            Plateau plateau = new Plateau(new TileMap(Jeu.FICHIER_CARTE_PLATEAU, Jeu.FICHIER_TILESET));
            BufferedImage image = new BufferedImage(960, 640, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = Theme.lisser(image.getGraphics());
            plateau.rendu(g);
            Object[][] pions = {{"BLEU", Zone.FERME, 5}, {"ROUGE", Zone.ROUTE, 4}, {"VERT", Zone.FERME, 12},
                {"JAUNE", Zone.CUISINE, 3}};
            for (int i = 0; i < pions.length; i++) {
                Pion pion = new Pion(i + 1, "", (String) pions[i][0], i + 1);
                pion.setPlateau(plateau);
                pion.setPosition((Zone) pions[i][1], (Integer) pions[i][2]);
                pion.rendu(g);
            }
            BufferedImage sanglier = Images.charger("resources/sprites/sanglier.png");
            if (sanglier != null) {
                g.drawImage(sanglier, 250, 330, 48, 48, null);
            }
            g.dispose();
            return image;
        } catch (RuntimeException e) {
            System.err.println("Image de l'accueil impossible : " + e.getMessage());
            return null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = Theme.lisser(g);
        BufferedImage fond = Images.charger("resources/fond/fond_plateau.png");
        if (fond != null) {
            g2.drawImage(fond, 0, -106, Theme.LARGEUR, 853, null);
        }
        g2.setColor(Theme.VOILE);
        g2.fillRect(0, 0, getWidth(), getHeight());

        if (vignette != null) {
            g2.setColor(OMBRE);
            g2.fillRoundRect(X_VIGNETTE + 8, Y_VIGNETTE + 10, LARGEUR_VIGNETTE, HAUTEUR_VIGNETTE, 24, 24);
            g2.drawImage(vignette, X_VIGNETTE, Y_VIGNETTE, LARGEUR_VIGNETTE, HAUTEUR_VIGNETTE, null);
            g2.setStroke(CADRE);
            g2.setColor(Theme.CREME);
            g2.drawRoundRect(X_VIGNETTE, Y_VIGNETTE, LARGEUR_VIGNETTE, HAUTEUR_VIGNETTE, 24, 24);
        }

        g2.setColor(Color.WHITE);
        g2.setFont(GRAND_TITRE);
        g2.drawString("De la terre", X_COLONNE, 190);
        g2.setColor(Theme.OR);
        g2.drawString("à l'assiette", X_COLONNE, 250);
        g2.setColor(Theme.CREME);
        g2.setFont(Theme.NORMAL);
        g2.drawString("Récolte, livre et cuisine ton plat avant les autres !", X_COLONNE, 290);
        g2.setFont(Theme.PETIT);
        g2.drawString("Projet INFO2 · SUPMICROTECH-ENSMM", X_VIGNETTE, Theme.HAUTEUR - 30);
    }
}
