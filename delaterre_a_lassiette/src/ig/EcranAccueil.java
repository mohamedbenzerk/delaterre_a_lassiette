/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import moteur.Images;

/**
 * Écran d'accueil : titre, ingrédients qui flottent, et les boutons pour jouer.
 */
public final class EcranAccueil extends Ecran {

    private static final String[] ICONES = {"carotte", "tomate", "ble", "poulet", "oignon", "boeuf",
        "pomme_de_terre", "agneau", "courgette", "de"};
    private static final double[][] PLACES = {{150, 130}, {1120, 120}, {210, 330}, {1060, 330}, {120, 540},
        {1170, 520}, {330, 620}, {950, 620}, {380, 90}, {900, 70}};

    private final Bouton[] nombres = new Bouton[3];
    private int nbJoueurs = 4;
    private BufferedImage titre;

    /**
     * @param fenetre la fenêtre du jeu
     */
    public EcranAccueil(FenetreDeJeu fenetre) {
        super(fenetre);
        double x = Theme.LARGEUR / 2.0 - 180;
        ajouter(new Bouton("Jouer en réseau", "camion", Theme.VERT, x, 348, 360, 58, fenetre::allerConnexion));
        ajouter(new Bouton("Partie locale", "de", Theme.OR, x, 418, 360, 58, () -> fenetre.demarrerPartieLocale(nbJoueurs)));
        for (int i = 0; i < 3; i++) {
            final int n = i + 2;
            nombres[i] = ajouter(new Bouton(String.valueOf(n), null, Theme.BOIS, x + 375 + i * 50, 424, 44, 44, () -> choisirNombre(n)));
        }
        ajouter(new Bouton("Règles du jeu", "pioche", Theme.BLEU, x, 488, 360, 58, fenetre::ouvrirRegles));
        ajouter(new Bouton("Quitter", "croix", Theme.BOIS, x + 60, 558, 240, 50, fenetre::quitter));
        choisirNombre(4);
    }

    /**
     * Le titre ne change pas : il est dessiné une seule fois dans une image (plus rapide).
     *
     * @return image transparente du titre et du sous-titre
     */
    private static BufferedImage preparerTitre() {
        BufferedImage image = new BufferedImage(Theme.LARGEUR, 330, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        Theme.lisser(g);
        double cx = Theme.LARGEUR / 2.0;
        Theme.texteContour(g, "De la terre", cx, 160, Theme.titre(84f), Color.WHITE, Theme.BOIS_FONCE, 12f);
        Theme.texteContour(g, "à l'assiette", cx, 250, Theme.titre(84f), Theme.OR, Theme.BOIS_FONCE, 12f);
        Theme.texteContour(g, "Récolte, livre et cuisine ton plat avant les autres !", cx, 304,
                Theme.gras(21f), Color.WHITE, new Color(60, 40, 20), 5f);
        g.dispose();
        return image;
    }

    private void choisirNombre(int n) {
        nbJoueurs = n;
        for (int i = 0; i < 3; i++) {
            nombres[i].setChoisi(i + 2 == n);
            nombres[i].setCouleur(i + 2 == n ? Theme.OR : Theme.BOIS);
        }
    }

    @Override
    protected void dessiner(Graphics2D g) {
        Theme.fondMenu(g);
        long t = System.currentTimeMillis();
        for (int i = 0; i < ICONES.length; i++) {
            double y = PLACES[i][1] + Math.sin(t / 700.0 + i) * 9;
            AffineTransform ancien = g.getTransform();
            g.translate(PLACES[i][0], y);
            g.rotate(Math.sin(t / 900.0 + i * 1.7) * 0.15);
            g.setColor(new Color(0, 0, 0, 50));
            g.fillOval(-30, 34, 60, 14);
            Images.dessinerIcone(g, ICONES[i], 0, 0, 72);
            g.setTransform(ancien);
        }
        double cx = Theme.LARGEUR / 2.0;
        double rebond = Math.sin(t / 500.0) * 3;
        if (titre == null) {
            titre = preparerTitre();
        }
        g.drawImage(titre, 0, (int) Math.round(rebond), null);
        Theme.texteContour(g, "joueurs", cx + 270, 486, Theme.gras(13f), Color.WHITE, new Color(60, 40, 20), 3f);
        Theme.texteCentre(g, "Projet INFO2 · SUPMICROTECH-ENSMM", cx, 700, Theme.texte(13f), new Color(255, 255, 255, 170));
    }
}
