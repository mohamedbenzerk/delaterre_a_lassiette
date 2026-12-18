/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Temps utilisé par toutes les animations (en millisecondes).
 * <p>
 * Le Timer de Swing ne tombe pas pile toutes les 40 ms : une animation calcule donc
 * son avancement avec le temps réellement écoulé (System.nanoTime), pas avec le nombre d'images.
 * <p>
 * En mode test, le temps n'avance que quand on appelle avancer() : TestMoteur peut ainsi
 * jouer une partie entière très vite et toujours de la même façon.
 */
public final class Horloge {

    private static boolean modeTest;
    private static long tempsTest;

    private Horloge() {
        // Classe utilitaire : pas d'objet.
    }

    /** @return le temps actuel en millisecondes */
    public static long maintenant() {
        return modeTest ? tempsTest : System.nanoTime() / 1_000_000L;
    }

    /**
     * Passe en mode test : le temps est arrêté et n'avance qu'avec avancer().
     *
     * @param actif vrai pour le mode test
     */
    public static void modeTest(boolean actif) {
        modeTest = actif;
        tempsTest = 1_000_000L;
    }

    /**
     * Fait avancer le temps (mode test seulement).
     *
     * @param millisecondes durée à ajouter
     */
    public static void avancer(long millisecondes) {
        tempsTest += millisecondes;
    }

    /**
     * Avancement d'une animation entre 0 et 1.
     *
     * @param debut instant de départ (ms)
     * @param duree durée (ms)
     * @return 0 au départ, 1 à la fin (jamais plus)
     */
    public static double avancement(long debut, long duree) {
        if (duree <= 0) {
            return 1;
        }
        double t = (maintenant() - debut) / (double) duree;
        return Math.max(0, Math.min(1, t));
    }
}
