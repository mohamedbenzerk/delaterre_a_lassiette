/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

/**
 * Effets sonores courts (fichiers WAV de resources/sons, fabriqués pour le projet).
 * <p>
 * Un Clip garde le son en mémoire : pour le rejouer depuis le début, on remet sa position
 * à 0 avant start() (tutoriel Java Sound d'Oracle). S'il n'y a pas de carte son, le jeu reste muet.
 */
public final class Son {

    /** Les sons du jeu. */
    public enum Effet {
        DES_ROULENT("des"), DE_POSE("de_pose"), PAS("pas"), RAMASSER("ramasser"), CARTE("carte"),
        ATTAQUE("attaque"), MONSTRE("monstre"), BONUS("bonus"), TOUR("tour"), VICTOIRE("victoire"),
        CLIC("clic"), RATE("rate");

        private final String fichier;

        Effet(String fichier) {
            this.fichier = fichier;
        }
    }

    private static final Map<Effet, Clip> CLIPS = new HashMap<>();
    private static boolean muet;
    private static boolean indisponible;

    private Son() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * Joue un effet (sans attendre la fin).
     *
     * @param effet le son
     */
    public static void jouer(Effet effet) {
        if (muet || indisponible) {
            return;
        }
        try {
            Clip clip = CLIPS.get(effet);
            if (clip == null) {
                clip = charger(effet);
                CLIPS.put(effet, clip);
            }
            if (clip == null) {
                return;
            }
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        } catch (Exception | LinkageError e) {
            indisponible = true; // pas de carte son (salle de TP, serveur...) : on continue sans son
            System.err.println("Son désactivé : " + e.getMessage());
        }
    }

    private static Clip charger(Effet effet) throws Exception {
        InputStream flux = Son.class.getClassLoader().getResourceAsStream("resources/sons/" + effet.fichier + ".wav");
        if (flux == null) {
            System.err.println("Son introuvable : " + effet.fichier + ".wav");
            return null;
        }
        try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(flux))) {
            Clip clip = AudioSystem.getClip();
            clip.open(audio);
            return clip;
        }
    }

    /** @return vrai si le son est coupé */
    public static boolean estMuet() {
        return muet;
    }

    /**
     * Coupe ou remet le son.
     *
     * @param valeur vrai pour couper
     */
    public static void setMuet(boolean valeur) {
        muet = valeur;
    }
}
