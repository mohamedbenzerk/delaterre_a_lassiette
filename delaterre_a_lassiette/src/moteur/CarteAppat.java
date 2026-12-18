/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Appât : au prochain tour des monstres, le monstre de la zone de la cible l'attaque
 * (sans lancer le dé des monstres).
 */
public class CarteAppat extends CarteAttaque {

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    public CarteAppat(int id, String nom) {
        super(id, nom);
    }

    @Override
    public String getNomIcone() {
        return "appat";
    }

    @Override
    public String getDescription() {
        return "Au tour des monstres, celui de sa zone l'attaque.";
    }

    @Override
    protected void effet(Pion joueur, Pion cible, Jeu jeu) {
        cible.setCibleAppat(true);
        jeu.annoncer(cible.getPseudo() + " sent l'appât : les monstres vont venir !", "appat");
    }
}
