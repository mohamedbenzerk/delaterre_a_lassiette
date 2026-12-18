/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.util.ArrayList;
import java.util.List;
import moteur.Plateau;
import moteur.Polices;

/**
 * Couleurs, polices et petits outils de dessin communs à tous les écrans,
 * pour que tout le jeu ait le même style.
 */
public final class Theme {

    /** Largeur logique de la fenêtre (tout est dessiné dans ce repère puis agrandi ou réduit). */
    public static final int LARGEUR = Plateau.LARGEUR;
    /** Hauteur logique de la fenêtre. */
    public static final int HAUTEUR = Plateau.HAUTEUR;

    public static final Color CREME = new Color(255, 248, 236);
    public static final Color CREME_FONCE = new Color(241, 227, 200);
    public static final Color BOIS = new Color(161, 110, 72);
    public static final Color BOIS_FONCE = new Color(110, 70, 40);
    public static final Color VERT = new Color(76, 175, 80);
    public static final Color VERT_FONCE = new Color(46, 125, 50);
    public static final Color ROUGE = new Color(226, 88, 79);
    public static final Color OR = new Color(242, 182, 50);
    public static final Color BLEU = new Color(63, 140, 217);
    public static final Color VIOLET = new Color(124, 77, 160);
    public static final Color GRIS = new Color(150, 140, 130);
    public static final Color TEXTE = new Color(62, 44, 30);
    public static final Color TEXTE_DOUX = new Color(122, 98, 80);

    private static BufferedImage fondMenu;

    private Theme() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * Active l'anticrénelage (formes et textes lisses).
     *
     * @param g contexte
     */
    public static void lisser(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    /**
     * Fond des écrans de menu : le plateau, flouté et assombri (préparé une seule fois).
     *
     * @param g contexte
     */
    public static void fondMenu(Graphics2D g) {
        if (fondMenu == null) {
            fondMenu = preparerFondMenu();
        }
        g.drawImage(fondMenu, 0, 0, null);
    }

    private static BufferedImage preparerFondMenu() {
        BufferedImage plateau;
        try {
            plateau = new Plateau().getImage();
        } catch (RuntimeException e) {
            plateau = new BufferedImage(LARGEUR, HAUTEUR, BufferedImage.TYPE_INT_RGB);
        }
        // Flou : on réduit, on floute, on agrandit (beaucoup plus rapide qu'un grand flou).
        int l = LARGEUR / 4;
        int h = HAUTEUR / 4;
        BufferedImage petit = new BufferedImage(l, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D gp = petit.createGraphics();
        gp.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        gp.drawImage(plateau, 0, 0, l, h, null);
        gp.dispose();
        float[] noyau = new float[25];
        java.util.Arrays.fill(noyau, 1f / 25);
        BufferedImage floute = new ConvolveOp(new Kernel(5, 5, noyau), ConvolveOp.EDGE_NO_OP, null).filter(petit, null);
        BufferedImage resultat = new BufferedImage(LARGEUR, HAUTEUR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resultat.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(floute, -8, -8, LARGEUR + 16, HAUTEUR + 16, null);
        g.setColor(new Color(40, 30, 20, 70));
        g.fillRect(0, 0, LARGEUR, HAUTEUR);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(LARGEUR / 2.0, HAUTEUR / 2.0), LARGEUR * 0.7f,
                new float[]{0.3f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(20, 15, 5, 150)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fillRect(0, 0, LARGEUR, HAUTEUR);
        g.dispose();
        return resultat;
    }

    /**
     * Ombre douce sous une forme (plusieurs couches transparentes de plus en plus larges).
     *
     * @param g contexte
     * @param x gauche
     * @param y haut
     * @param l largeur
     * @param h hauteur
     * @param r rayon des coins
     * @param force opacité de 0 à 1
     */
    public static void ombre(Graphics2D g, double x, double y, double l, double h, double r, double force) {
        for (int i = 6; i >= 1; i--) {
            g.setColor(new Color(30, 20, 10, (int) (force * 22 * (7 - i) / 6)));
            g.fill(new RoundRectangle2D.Double(x - i + 2, y - i + 6, l + 2 * i - 4, h + 2 * i - 2, r + i, r + i));
        }
    }

    /**
     * Panneau arrondi avec ombre, fond et bordure.
     *
     * @param g contexte
     * @param x gauche
     * @param y haut
     * @param l largeur
     * @param h hauteur
     * @param r rayon des coins
     * @param fond couleur de fond
     * @param bord couleur de la bordure (null pour aucune)
     */
    public static void panneau(Graphics2D g, double x, double y, double l, double h, double r, Color fond, Color bord) {
        ombre(g, x, y, l, h, r, 1);
        RoundRectangle2D forme = new RoundRectangle2D.Double(x, y, l, h, r, r);
        g.setPaint(new GradientPaint(0, (float) y, eclaircir(fond, 0.25), 0, (float) (y + h), fond));
        g.fill(forme);
        if (bord != null) {
            g.setStroke(new BasicStroke(2.5f));
            g.setColor(bord);
            g.draw(forme);
        }
    }

    /**
     * Texte aligné à gauche.
     *
     * @param g contexte
     * @param texte texte
     * @param x gauche
     * @param y ligne de base
     * @param police police
     * @param couleur couleur
     */
    public static void texte(Graphics2D g, String texte, double x, double y, Font police, Color couleur) {
        g.setFont(police);
        g.setColor(couleur);
        g.drawString(texte, (float) x, (float) y);
    }

    /**
     * Texte centré horizontalement.
     *
     * @param g contexte
     * @param texte texte
     * @param cx centre x
     * @param y ligne de base
     * @param police police
     * @param couleur couleur
     */
    public static void texteCentre(Graphics2D g, String texte, double cx, double y, Font police, Color couleur) {
        g.setFont(police);
        g.setColor(couleur);
        int l = g.getFontMetrics().stringWidth(texte);
        g.drawString(texte, (float) (cx - l / 2.0), (float) y);
    }

    /**
     * Texte centré avec un contour épais (titres, bannières).
     *
     * @param g contexte
     * @param texte texte
     * @param cx centre x
     * @param y ligne de base
     * @param police police
     * @param remplissage couleur du texte
     * @param contour couleur du contour
     * @param epaisseur épaisseur du contour
     */
    public static void texteContour(Graphics2D g, String texte, double cx, double y, Font police,
            Color remplissage, Color contour, float epaisseur) {
        FontRenderContext frc = g.getFontRenderContext();
        TextLayout mise = new TextLayout(texte, police, frc);
        double l = mise.getAdvance();
        Shape forme = mise.getOutline(AffineTransform.getTranslateInstance(cx - l / 2, y));
        g.setStroke(new BasicStroke(epaisseur, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(contour);
        g.draw(forme);
        g.setColor(remplissage);
        g.fill(forme);
    }

    /**
     * Coupe un texte en lignes qui tiennent dans une largeur.
     *
     * @param g contexte (pour mesurer)
     * @param texte texte
     * @param police police
     * @param largeur largeur maximale
     * @return les lignes
     */
    public static List<String> couper(Graphics2D g, String texte, Font police, double largeur) {
        FontMetrics fm = g.getFontMetrics(police);
        List<String> lignes = new ArrayList<>();
        StringBuilder ligne = new StringBuilder();
        for (String mot : texte.split(" ")) {
            String essai = ligne.length() == 0 ? mot : ligne + " " + mot;
            if (fm.stringWidth(essai) > largeur && ligne.length() > 0) {
                lignes.add(ligne.toString());
                ligne = new StringBuilder(mot);
            } else {
                ligne = new StringBuilder(essai);
            }
        }
        if (ligne.length() > 0) {
            lignes.add(ligne.toString());
        }
        return lignes;
    }

    /**
     * Change l'opacité des dessins suivants.
     *
     * @param g contexte
     * @param alpha de 0 à 1
     * @return l'ancien réglage (à remettre avec g.setComposite)
     */
    public static Composite opacite(Graphics2D g, double alpha) {
        Composite ancien = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, alpha))));
        return ancien;
    }

    /**
     * @param c couleur
     * @param part part de blanc (0 à 1)
     * @return couleur plus claire
     */
    public static Color eclaircir(Color c, double part) {
        return new Color((int) (c.getRed() + (255 - c.getRed()) * part), (int) (c.getGreen() + (255 - c.getGreen()) * part),
                (int) (c.getBlue() + (255 - c.getBlue()) * part), c.getAlpha());
    }

    /**
     * @param c couleur
     * @param part part de noir (0 à 1)
     * @return couleur plus foncée
     */
    public static Color assombrir(Color c, double part) {
        return new Color((int) (c.getRed() * (1 - part)), (int) (c.getGreen() * (1 - part)),
                (int) (c.getBlue() * (1 - part)), c.getAlpha());
    }

    /**
     * @param c couleur
     * @param alpha opacité de 0 à 255
     * @return même couleur avec cette opacité
     */
    public static Color transparence(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    /**
     * @param rang rang de 1 à 4
     * @return "1er", "2e"…
     */
    public static String texteRang(int rang) {
        return rang == 1 ? "1er" : rang + "e";
    }

    /** @return police des titres */
    public static Font titre(float taille) {
        return Polices.titre(taille);
    }

    /** @return police du texte courant */
    public static Font texte(float taille) {
        return Polices.texte(taille);
    }

    /** @return police grasse */
    public static Font gras(float taille) {
        return Polices.gras(taille);
    }
}
