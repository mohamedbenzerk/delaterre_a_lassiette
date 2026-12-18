/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Sécheresse : l'adversaire recule de 3 cases.
 */
public class CarteSecheresse extends CarteAttaque {

    /** Nombre de cases perdues par la cible. */
    public static final int RECUL = 3;

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    public CarteSecheresse(int id, String nom) {
        super(id, nom);
    }

    @Override
    public String getNomIcone() {
        return "secheresse";
    }

    @Override
    public String getDescription() {
        return "La cible recule de " + RECUL + " cases.";
    }

    @Override
    protected void effet(Pion joueur, Pion cible, Jeu jeu) {
        jeu.reculerPion(cible, RECUL, "subit la sécheresse : -" + RECUL + " cases.");
    }
}
