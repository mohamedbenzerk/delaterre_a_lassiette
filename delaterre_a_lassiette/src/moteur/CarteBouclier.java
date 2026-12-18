/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Bouclier : arrête la prochaine attaque (carte ou monstre) contre le joueur.
 */
public class CarteBouclier extends CarteDefense {

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    public CarteBouclier(int id, String nom) {
        super(id, nom);
    }

    @Override
    public String getNomIcone() {
        return "bouclier";
    }

    @Override
    public String getDescription() {
        return "Bloque la prochaine attaque contre toi.";
    }

    @Override
    public void appliquer(Pion joueur, Pion cible, Jeu jeu) {
        joueur.setProtegeCarte(true);
        jeu.annoncer(joueur.getPseudo() + " lève son bouclier.", "bouclier");
    }
}
