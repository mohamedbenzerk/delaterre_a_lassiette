/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Fonctions d'interpolation (« easing ») pour des mouvements naturels :
 * un objet réel ne démarre pas et ne s'arrête pas d'un coup.
 * <p>
 * Chaque fonction reçoit t entre 0 et 1 (avancement du temps) et renvoie l'avancement
 * du mouvement. Formules de Robert Penner, présentées sur https://easings.net.
 */
public final class Easing {

    private static final double C1 = 1.70158;
    private static final double C3 = C1 + 1;

    private Easing() {
        // Classe utilitaire : pas d'objet.
    }

    /** Démarre vite puis ralentit (déplacements). */
    public static double sortieQuad(double t) {
        return 1 - (1 - t) * (1 - t);
    }

    /** Ralentit encore plus à la fin (objets qui glissent). */
    public static double sortieCubique(double t) {
        return 1 - Math.pow(1 - t, 3);
    }

    /** Dépasse un peu la cible puis revient (apparition « élastique »). */
    public static double sortieRetour(double t) {
        return 1 + C3 * Math.pow(t - 1, 3) + C1 * Math.pow(t - 1, 2);
    }

    /** Rebondit à l'arrivée, comme un dé qui tombe sur la table. */
    public static double sortieRebond(double t) {
        final double n1 = 7.5625;
        final double d1 = 2.75;
        if (t < 1 / d1) {
            return n1 * t * t;
        } else if (t < 2 / d1) {
            t -= 1.5 / d1;
            return n1 * t * t + 0.75;
        } else if (t < 2.5 / d1) {
            t -= 2.25 / d1;
            return n1 * t * t + 0.9375;
        }
        t -= 2.625 / d1;
        return n1 * t * t + 0.984375;
    }

    /** Lent au début et à la fin (sauts de pion, balancements). */
    public static double entreeSortieSinus(double t) {
        return -(Math.cos(Math.PI * t) - 1) / 2;
    }

    /**
     * Interpolation linéaire entre deux valeurs.
     *
     * @param a valeur de départ
     * @param b valeur d'arrivée
     * @param t avancement entre 0 et 1
     * @return la valeur intermédiaire
     */
    public static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }
}
