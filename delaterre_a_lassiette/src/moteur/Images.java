/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Chargement des images une seule fois (cache), depuis le dossier src/resources.
 * <p>
 * Les icônes viennent de Noto Emoji (Google, licence Apache 2.0) : voir resources/LICENCES.txt.
 */
public final class Images {

    /** Dossier des icônes. */
    public static final String DOSSIER_ICONES = "resources/icones/";

    private static final Map<String, BufferedImage> CACHE = new HashMap<>();
    private static final Map<String, BufferedImage> CACHE_REDUIT = new HashMap<>();

    private Images() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * Charge une image (une seule lecture du fichier, ensuite le cache).
     *
     * @param chemin chemin depuis src, par exemple "resources/tilemap/tileset.png"
     * @return l'image, ou null si le fichier est absent ou illisible
     */
    public static BufferedImage charger(String chemin) {
        if (CACHE.containsKey(chemin)) {
            return CACHE.get(chemin);
        }
        BufferedImage image = null;
        URL url = Images.class.getClassLoader().getResource(chemin);
        if (url == null) {
            System.err.println("Image introuvable : " + chemin);
        } else {
            try {
                image = ImageIO.read(url);
            } catch (IOException e) {
                System.err.println("Image illisible : " + chemin + " (" + e.getMessage() + ")");
            }
        }
        CACHE.put(chemin, image);
        return image;
    }

    /**
     * Icône réduite à la bonne taille avec une bonne qualité (réductions successives par 2).
     * Dessiner directement une image de 128 px en 32 px donne un résultat granuleux.
     *
     * @param nom nom de l'icône sans extension, par exemple "carotte"
     * @param taille côté voulu en pixels
     * @return l'icône carrée, ou null si elle n'existe pas
     */
    public static BufferedImage icone(String nom, int taille) {
        String cle = nom + "@" + taille;
        if (CACHE_REDUIT.containsKey(cle)) {
            return CACHE_REDUIT.get(cle);
        }
        BufferedImage source = charger(DOSSIER_ICONES + nom + ".png");
        BufferedImage resultat = source == null ? null : reduire(source, taille);
        CACHE_REDUIT.put(cle, resultat);
        return resultat;
    }

    /**
     * Réduit une image par étapes (au plus moitié à chaque fois), puis à la taille finale.
     *
     * @param source image d'origine
     * @param taille côté voulu
     * @return nouvelle image
     */
    private static BufferedImage reduire(BufferedImage source, int taille) {
        BufferedImage image = source;
        int cote = source.getWidth();
        while (cote / 2 >= taille) {
            cote /= 2;
            image = redimensionner(image, cote);
        }
        return cote == taille ? image : redimensionner(image, taille);
    }

    private static BufferedImage redimensionner(BufferedImage image, int taille) {
        BufferedImage resultat = new BufferedImage(taille, taille, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = resultat.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(image, 0, 0, taille, taille, null);
        g.dispose();
        return resultat;
    }

    /**
     * Dessine une icône centrée sur (x, y).
     *
     * @param g contexte graphique
     * @param nom nom de l'icône
     * @param x centre x
     * @param y centre y
     * @param taille côté en pixels
     */
    public static void dessinerIcone(Graphics2D g, String nom, double x, double y, int taille) {
        BufferedImage icone = icone(nom, taille);
        if (icone != null) {
            g.drawImage(icone, (int) Math.round(x - taille / 2.0), (int) Math.round(y - taille / 2.0), null);
        }
    }
}
