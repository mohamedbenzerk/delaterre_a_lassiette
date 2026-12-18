/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Vol : le joueur prend une carte au hasard dans la main de l'adversaire.
 */
public class CarteVol extends CarteAttaque {

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    public CarteVol(int id, String nom) {
        super(id, nom);
    }

    @Override
    public String getNomIcone() {
        return "vol";
    }

    @Override
    public String getDescription() {
        return "Prends une carte au hasard à la cible.";
    }

    @Override
    protected void effet(Pion joueur, Pion cible, Jeu jeu) {
        jeu.volerCarte(joueur, cible);
    }
}
