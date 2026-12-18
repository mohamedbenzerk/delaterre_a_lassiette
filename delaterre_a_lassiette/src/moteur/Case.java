/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;

/**
 * Une case du parcours. Chaque sorte de case a son icône, sa couleur et son effet
 * (polymorphisme : Jeu appelle traverser() et appliquer() sans connaître la sorte de case).
 */
public abstract class Case implements Dessinable {

    /** Rayon d'une case ordinaire, en pixels. */
    public static final int RAYON = 26;
    /** Taille de l'icône dessinée sur la case. */
    protected static final int TAILLE_ICONE = 34;

    private static final Color OMBRE = new Color(40, 50, 20, 70);
    private static final Color ANNEAU_BLANC = new Color(255, 253, 247);

    private final Zone zone;
    private final int index;
    private final int x;
    private final int y;
    private int indexGlobal;

    /**
     * @param zone zone de la case
     * @param index numéro de la case dans sa zone (0 = première)
     * @param x centre x en pixels
     * @param y centre y en pixels
     */
    protected Case(Zone zone, int index, int x, int y) {
        this.zone = zone;
        this.index = index;
        this.x = x;
        this.y = y;
    }

    /** @return zone de la case */
    public Zone getZone() {
        return zone;
    }

    /** @return numéro dans la zone (colonne index_case de la base) */
    public int getIndex() {
        return index;
    }

    /** @return numéro sur tout le parcours (0 = Départ) */
    public int getIndexGlobal() {
        return indexGlobal;
    }

    /**
     * Fixé par le Plateau au chargement.
     *
     * @param indexGlobal numéro sur tout le parcours
     */
    void setIndexGlobal(int indexGlobal) {
        this.indexGlobal = indexGlobal;
    }

    /** @return centre x */
    public int getX() {
        return x;
    }

    /** @return centre y */
    public int getY() {
        return y;
    }

    /** @return rayon de la case dessinée */
    public int getRayon() {
        return RAYON;
    }

    /** @return nom de l'icône (resources/icones), ou null pour une case sans icône */
    public abstract String getNomIcone();

    /** @return nom court de la case, par exemple "Pioche" */
    public abstract String getEtiquette();

    /** @return phrase d'aide affichée quand la souris survole la case */
    public abstract String getDescription();

    /** @return couleur de l'intérieur de la case */
    public Color getCouleur() {
        return zone.getCouleurCase();
    }

    /** @return couleur de l'anneau autour de la case (blanc pour une case ordinaire) */
    public Color getCouleurAnneau() {
        return ANNEAU_BLANC;
    }

    /**
     * Effet quand un pion qui avance passe sur la case ou s'y arrête
     * (par exemple ramasser un ingrédient). Par défaut : rien.
     *
     * @param pion le pion qui avance
     * @param jeu la partie
     */
    public void traverser(Pion pion, Jeu jeu) {
        // rien par défaut
    }

    /**
     * Effet quand un pion termine son déplacement sur la case (après un lancer de dé).
     * Par défaut : rien.
     *
     * @param pion le pion arrêté sur la case
     * @param jeu la partie
     */
    public void appliquer(Pion pion, Jeu jeu) {
        // rien par défaut
    }

    /**
     * Dessine la case : ombre, anneau, intérieur dégradé, icône.
     * Le plateau appelle cette méthode une seule fois pour préparer son image.
     */
    @Override
    public void rendu(Graphics2D g) {
        int r = getRayon();
        g.setColor(OMBRE);
        g.fill(new Ellipse2D.Double(x - r + 1, y - r + 4, 2 * r, 2 * r));
        g.setColor(getCouleurAnneau());
        g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
        int ri = r - 5;
        Color c = getCouleur();
        g.setPaint(new RadialGradientPaint(new Point2D.Double(x - ri * 0.35, y - ri * 0.45), ri * 1.6f,
                new float[]{0f, 1f}, new Color[]{eclaircir(c, 0.45), c}));
        g.fill(new Ellipse2D.Double(x - ri, y - ri, 2 * ri, 2 * ri));
        g.setStroke(new BasicStroke(1.2f));
        g.setColor(assombrir(getCouleurAnneau(), 0.18));
        g.draw(new Ellipse2D.Double(x - r + 0.6, y - r + 0.6, 2 * r - 1.2, 2 * r - 1.2));
        String icone = getNomIcone();
        if (icone != null) {
            Images.dessinerIcone(g, icone, x, y, tailleIcone());
        }
    }

    /** @return taille de l'icône sur cette case */
    protected int tailleIcone() {
        return TAILLE_ICONE;
    }

    /**
     * @param c couleur
     * @param part part de blanc ajoutée (0 à 1)
     * @return couleur plus claire
     */
    public static Color eclaircir(Color c, double part) {
        return new Color((int) (c.getRed() + (255 - c.getRed()) * part), (int) (c.getGreen() + (255 - c.getGreen()) * part),
                (int) (c.getBlue() + (255 - c.getBlue()) * part), c.getAlpha());
    }

    /**
     * @param c couleur
     * @param part part de noir ajoutée (0 à 1)
     * @return couleur plus foncée
     */
    public static Color assombrir(Color c, double part) {
        return new Color((int) (c.getRed() * (1 - part)), (int) (c.getGreen() * (1 - part)),
                (int) (c.getBlue() * (1 - part)), c.getAlpha());
    }

    @Override
    public String toString() {
        return getEtiquette() + " (" + zone.name() + " " + index + ")";
    }
}
