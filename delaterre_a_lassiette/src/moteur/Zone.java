/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Les trois parties du parcours. Le pion change d'apparence dans chaque zone :
 * fermier dans la Ferme, camion sur la Route, chef dans la Cuisine.
 */
public enum Zone {
    FERME("la Ferme", "fermier", new Color(250, 238, 205)),
    ROUTE("la Route", "camion", new Color(214, 228, 242)),
    CUISINE("la Cuisine", "chef", new Color(255, 231, 214));

    private final String nom;
    private final String icone;
    private final Color couleurCase;

    Zone(String nom, String icone, Color couleurCase) {
        this.nom = nom;
        this.icone = icone;
        this.couleurCase = couleurCase;
    }

    /** @return nom affiché, par exemple "la Ferme" */
    public String getNom() {
        return nom;
    }

    /** @return icône du pion dans cette zone */
    public String getIconePion() {
        return icone;
    }

    /** @return couleur de fond des cases ordinaires de la zone */
    public Color getCouleurCase() {
        return couleurCase;
    }
}
