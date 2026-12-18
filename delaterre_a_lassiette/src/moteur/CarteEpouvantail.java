/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Épouvantail : les monstres ignorent le joueur pendant les 2 prochains tours des monstres.
 */
public class CarteEpouvantail extends CarteDefense {

    /** Nombre de tours des monstres protégés. */
    public static final int DUREE = 2;

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    public CarteEpouvantail(int id, String nom) {
        super(id, nom);
    }

    @Override
    public String getNomIcone() {
        return "epouvantail";
    }

    @Override
    public String getDescription() {
        return "Les monstres t'ignorent pendant " + DUREE + " tours.";
    }

    @Override
    public void appliquer(Pion joueur, Pion cible, Jeu jeu) {
        joueur.setToursEpouvantail(DUREE);
        jeu.annoncer(joueur.getPseudo() + " plante un épouvantail : les monstres l'évitent.", "epouvantail");
    }
}
