/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Turbo (famille MOUVEMENT) : ajoute des cases au dé choisi pendant ce tour.
 */
public class CarteTurbo extends Carte {

    /**
     * @param id identifiant en base
     * @param nom nom affiché
     * @param valeur cases ajoutées (2 si la base donne 0)
     */
    public CarteTurbo(int id, String nom, int valeur) {
        super(id, nom, valeur > 0 ? valeur : 2);
    }

    @Override
    public String getFamille() {
        return "MOUVEMENT";
    }

    @Override
    public String getNomFamille() {
        return "Bonus";
    }

    @Override
    public Color getCouleur() {
        return OR;
    }

    @Override
    public String getNomIcone() {
        return "turbo";
    }

    @Override
    public String getDescription() {
        return "+" + getValeur() + " cases à ton dé ce tour-ci.";
    }

    @Override
    public boolean necessiteCible() {
        return false;
    }

    @Override
    public void appliquer(Pion joueur, Pion cible, Jeu jeu) {
        jeu.ajouterBonusDe(getValeur());
        jeu.annoncer(joueur.getPseudo() + " active le Turbo : +" + getValeur() + " à son dé !", "turbo");
    }
}
