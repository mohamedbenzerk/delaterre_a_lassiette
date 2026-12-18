/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Panne : l'adversaire passe son prochain tour.
 */
public class CartePanne extends CarteAttaque {

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    public CartePanne(int id, String nom) {
        super(id, nom);
    }

    @Override
    public String getNomIcone() {
        return "panne";
    }

    @Override
    public String getDescription() {
        return "La cible passe son prochain tour.";
    }

    @Override
    protected void effet(Pion joueur, Pion cible, Jeu jeu) {
        jeu.bloquer(cible, 1, "tombe en panne et passera son prochain tour.");
    }
}
