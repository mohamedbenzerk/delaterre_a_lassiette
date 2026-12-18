/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Carte jouée contre un adversaire. Le Bouclier de la cible arrête l'attaque :
 * c'est vérifié une seule fois ici (méthode patron), puis chaque carte donne son effet.
 */
public abstract class CarteAttaque extends Carte {

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     */
    protected CarteAttaque(int id, String nom) {
        super(id, nom, 0);
    }

    @Override
    public final String getFamille() {
        return "ATTAQUE";
    }

    @Override
    public final String getNomFamille() {
        return "Attaque";
    }

    @Override
    public final Color getCouleur() {
        return ROUGE;
    }

    @Override
    public final boolean necessiteCible() {
        return true;
    }

    @Override
    public final void appliquer(Pion joueur, Pion cible, Jeu jeu) {
        if (cible == null) {
            return;
        }
        if (cible.isProtegeCarte()) {
            cible.setProtegeCarte(false);
            jeu.annoncer(cible.getPseudo() + " est protégé : le Bouclier arrête « " + getNom() + " » !", "bouclier");
            return;
        }
        effet(joueur, cible, jeu);
    }

    /**
     * Effet de l'attaque quand la cible n'est pas protégée.
     *
     * @param joueur l'attaquant
     * @param cible l'adversaire
     * @param jeu la partie
     */
    protected abstract void effet(Pion joueur, Pion cible, Jeu jeu);
}
