/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Une carte action. Le joueur peut en jouer une par tour, avant de lancer les dés.
 * <p>
 * Trois familles (colonne famille de la table CARTE) : ATTAQUE (contre un adversaire),
 * DEFENSE (pour se protéger) et MOUVEMENT (bonus pour son propre lancer de dés).
 */
public abstract class Carte {

    /** Couleur des cartes Attaque. */
    public static final Color ROUGE = new Color(226, 88, 79);
    /** Couleur des cartes Défense. */
    public static final Color BLEU = new Color(63, 140, 217);
    /** Couleur des cartes Bonus. */
    public static final Color OR = new Color(240, 168, 48);

    private final int id;
    private final String nom;
    private final int valeur;

    /**
     * @param id identifiant en base (id_carte)
     * @param nom nom affiché
     * @param valeur valeur numérique (bonus du Turbo, 0 sinon)
     */
    protected Carte(int id, String nom, int valeur) {
        this.id = id;
        this.nom = nom;
        this.valeur = valeur;
    }

    /**
     * Crée la bonne sous-classe d'après le nom (utilisée par CarteSQL et par la pioche locale).
     * La comparaison ignore les accents et les majuscules.
     *
     * @param id identifiant en base
     * @param nom nom de la carte
     * @param famille "ATTAQUE", "DEFENSE" ou "MOUVEMENT" (gardée pour la base)
     * @param valeur valeur numérique
     * @return la carte
     * @throws IllegalArgumentException si le nom est inconnu
     */
    public static Carte creer(int id, String nom, String famille, int valeur) {
        switch (Ingredient.versCode(String.valueOf(nom))) {
            case "SECHERESSE":
                return new CarteSecheresse(id, nom);
            case "PANNE":
                return new CartePanne(id, nom);
            case "VOL":
                return new CarteVol(id, nom);
            case "APPAT":
                return new CarteAppat(id, nom);
            case "BOUCLIER":
                return new CarteBouclier(id, nom);
            case "EPOUVANTAIL":
                return new CarteEpouvantail(id, nom);
            case "TURBO":
                return new CarteTurbo(id, nom, valeur);
            default:
                throw new IllegalArgumentException("Carte inconnue : " + nom + " (" + famille + ")");
        }
    }

    /** @return identifiant en base */
    public int getId() {
        return id;
    }

    /** @return nom affiché */
    public String getNom() {
        return nom;
    }

    /** @return valeur numérique */
    public int getValeur() {
        return valeur;
    }

    /** @return "ATTAQUE", "DEFENSE" ou "MOUVEMENT" (valeur de la base) */
    public abstract String getFamille();

    /** @return nom de la famille pour l'affichage : "Attaque", "Défense" ou "Bonus" */
    public abstract String getNomFamille();

    /** @return couleur de la famille */
    public abstract Color getCouleur();

    /** @return nom de l'icône de la carte */
    public abstract String getNomIcone();

    /** @return effet de la carte en une phrase courte */
    public abstract String getDescription();

    /** @return vrai si le joueur doit choisir un adversaire */
    public abstract boolean necessiteCible();

    /**
     * Applique l'effet de la carte.
     *
     * @param joueur celui qui joue la carte
     * @param cible l'adversaire visé (null si la carte n'en demande pas)
     * @param jeu la partie
     */
    public abstract void appliquer(Pion joueur, Pion cible, Jeu jeu);

    @Override
    public String toString() {
        return nom;
    }
}
