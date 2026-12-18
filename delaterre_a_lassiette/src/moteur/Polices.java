/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Font;
import java.awt.FontFormatException;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Polices du jeu, livrées dans resources/polices (licence SIL Open Font License, voir LICENCES.txt).
 * <p>
 * Font.createFont donne une police de taille 1 : on la « dérive » à la taille voulue.
 * Si un fichier manque, on prend la police SansSerif de Java pour que le jeu reste utilisable.
 */
public final class Polices {

    /** Titres, boutons, textes de jeu (arrondie). */
    public static final String TITRE = "Fredoka-SemiBold";
    /** Texte courant. */
    public static final String TEXTE = "Nunito-SemiBold";
    /** Texte en gras. */
    public static final String GRAS = "Nunito-ExtraBold";

    private static final Map<String, Font> BASES = new HashMap<>();
    private static final Map<String, Font> DERIVEES = new HashMap<>();

    private Polices() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * @param nom TITRE, TEXTE ou GRAS
     * @param taille taille en points
     * @return la police à cette taille
     */
    public static Font get(String nom, float taille) {
        String cle = nom + "@" + taille;
        Font police = DERIVEES.get(cle);
        if (police == null) {
            police = base(nom).deriveFont(taille);
            DERIVEES.put(cle, police);
        }
        return police;
    }

    /** @return police des titres à la taille donnée */
    public static Font titre(float taille) {
        return get(TITRE, taille);
    }

    /** @return police du texte courant à la taille donnée */
    public static Font texte(float taille) {
        return get(TEXTE, taille);
    }

    /** @return police grasse à la taille donnée */
    public static Font gras(float taille) {
        return get(GRAS, taille);
    }

    private static Font base(String nom) {
        Font police = BASES.get(nom);
        if (police != null) {
            return police;
        }
        try (InputStream flux = Polices.class.getClassLoader().getResourceAsStream("resources/polices/" + nom + ".ttf")) {
            if (flux == null) {
                throw new IOException("fichier absent");
            }
            police = Font.createFont(Font.TRUETYPE_FONT, flux);
            GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(police);
        } catch (IOException | FontFormatException e) {
            System.err.println("Police " + nom + " indisponible (" + e.getMessage() + ") : SansSerif utilisée.");
            police = new Font(Font.SANS_SERIF, nom.equals(TEXTE) ? Font.PLAIN : Font.BOLD, 1);
        }
        BASES.put(nom, police);
        return police;
    }
}
