/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package moteur;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Le décor du plateau dessiné avec la technique du tile mapping :
 * tileset.png (tuiles de 32 x 32) + carte_plateau.txt (20 lignes de 30 numéros).
 * <p>
 * Optimisation : le décor ne change jamais, il est donc dessiné une seule fois dans une image
 * au chargement ; rendu() n'affiche ensuite que cette image (1 dessin au lieu de 600 par image).
 */
public final class TileMap implements Dessinable {

    /** Taille d'une tuile, en pixels. */
    public static final int TAILLE_TUILE = 32;

    private final int[][] carte;
    private final BufferedImage decor;

    /**
     * Charge le tileset et la carte, puis prépare l'image du décor.
     *
     * @param cheminCarte "resources/tilemap/carte_plateau.txt"
     * @param cheminTileset "resources/tilemap/tileset.png"
     * @throws IllegalStateException si un des deux fichiers est absent ou mal écrit
     */
    public TileMap(String cheminCarte, String cheminTileset) {
        this.carte = lireCarte(cheminCarte);
        BufferedImage tileset = Images.charger(cheminTileset);
        if (tileset == null) {
            throw new IllegalStateException("Tileset introuvable : src/" + cheminTileset);
        }
        this.decor = dessinerDecor(tileset);
    }

    /** @return largeur du décor en pixels (960) */
    public int getLargeur() {
        return carte[0].length * TAILLE_TUILE;
    }

    /** @return hauteur du décor en pixels (640) */
    public int getHauteur() {
        return carte.length * TAILLE_TUILE;
    }

    /**
     * Lit la carte : une ligne de numéros de tuiles par ligne du fichier.
     *
     * @param chemin chemin du fichier dans src
     * @return les numéros de tuiles [ligne][colonne]
     */
    private int[][] lireCarte(String chemin) {
        InputStream flux = getClass().getClassLoader().getResourceAsStream(chemin);
        if (flux == null) {
            throw new IllegalStateException("Carte introuvable : src/" + chemin);
        }
        List<int[]> lignes = new ArrayList<>();
        try (BufferedReader lecteur = new BufferedReader(new InputStreamReader(flux, StandardCharsets.UTF_8))) {
            String ligne;
            while ((ligne = lecteur.readLine()) != null) {
                ligne = ligne.trim();
                if (ligne.isEmpty() || ligne.startsWith("#")) {
                    continue;
                }
                String[] nombres = ligne.split("\\s+");
                int[] tuiles = new int[nombres.length];
                for (int i = 0; i < nombres.length; i++) {
                    tuiles[i] = Integer.parseInt(nombres[i]);
                }
                if (!lignes.isEmpty() && tuiles.length != lignes.get(0).length) {
                    throw new IllegalStateException(chemin + " : toutes les lignes doivent avoir le même nombre de tuiles");
                }
                lignes.add(tuiles);
            }
        } catch (IOException | NumberFormatException e) {
            throw new IllegalStateException("Lecture impossible de " + chemin + " : " + e.getMessage(), e);
        }
        if (lignes.isEmpty()) {
            throw new IllegalStateException("La carte ne contient aucune tuile : " + chemin);
        }
        return lignes.toArray(new int[0][]);
    }

    /**
     * Dessine toutes les tuiles une seule fois dans une image.
     *
     * @param tileset l'image des tuiles
     * @return l'image du décor complet
     */
    private BufferedImage dessinerDecor(BufferedImage tileset) {
        if (tileset.getWidth() % TAILLE_TUILE != 0 || tileset.getHeight() % TAILLE_TUILE != 0) {
            throw new IllegalStateException("Le tileset doit être composé de tuiles entières de 32 × 32.");
        }
        int tuilesParLigne = tileset.getWidth() / TAILLE_TUILE;
        int nbTuiles = tuilesParLigne * (tileset.getHeight() / TAILLE_TUILE);
        BufferedImage image = new BufferedImage(getLargeur(), getHauteur(), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        for (int ligne = 0; ligne < carte.length; ligne++) {
            for (int colonne = 0; colonne < carte[ligne].length; colonne++) {
                int n = carte[ligne][colonne];
                if (n < 0 || n >= nbTuiles) {
                    g.dispose();
                    throw new IllegalStateException("Tuile " + n + " inconnue (ligne " + (ligne + 1)
                            + ", colonne " + (colonne + 1) + ")");
                }
                BufferedImage tuile = tileset.getSubimage((n % tuilesParLigne) * TAILLE_TUILE,
                        (n / tuilesParLigne) * TAILLE_TUILE, TAILLE_TUILE, TAILLE_TUILE);
                g.drawImage(tuile, colonne * TAILLE_TUILE, ligne * TAILLE_TUILE, null);
            }
        }
        g.dispose();
        return image;
    }

    @Override
    public void rendu(Graphics2D contexte) {
        contexte.drawImage(decor, 0, 0, null);
    }
}
