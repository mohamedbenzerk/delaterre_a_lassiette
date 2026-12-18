/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Les faces du dé des monstres (lancé après chaque tour complet).
 * Faces 1 et 2 : calme. 3 : Sanglier. 4 : Tempête. 5 : Rat.
 * 6 : cible, le monstre de la zone du premier de la course l'attaque.
 */
public enum FaceMonstre {
    CALME("dodo", "Les monstres dorment."),
    SANGLIER("sanglier", "Le Sanglier sort de la forêt !"),
    TEMPETE("tempete", "La Tempête se lève sur la route !"),
    RAT("rat", "Le Rat surgit dans la cuisine !"),
    CIBLE("cible", "Les monstres visent le premier !");

    private static final FaceMonstre[] FACES = {CALME, CALME, SANGLIER, TEMPETE, RAT, CIBLE};

    private final String icone;
    private final String annonce;

    FaceMonstre(String icone, String annonce) {
        this.icone = icone;
        this.annonce = annonce;
    }

    /**
     * @param valeur valeur du dé (1 à 6)
     * @return la face correspondante
     */
    public static FaceMonstre deValeur(int valeur) {
        return FACES[Math.max(1, Math.min(6, valeur)) - 1];
    }

    /** @return nom de l'icône de la face */
    public String getIcone() {
        return icone;
    }

    /** @return phrase annoncée quand la face sort */
    public String getAnnonce() {
        return annonce;
    }
}
