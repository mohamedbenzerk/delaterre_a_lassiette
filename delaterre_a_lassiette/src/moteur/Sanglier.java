/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Point;

/**
 * Le Sanglier garde la Ferme : il galope (petits bonds) et fait reculer sa cible de 2 cases.
 */
public class Sanglier extends Monstre {

    /**
     * @param repos position de son repaire (dans le champ)
     */
    public Sanglier(Point repos) {
        super(Zone.FERME, repos);
    }

    @Override
    public String getType() {
        return "SANGLIER";
    }

    @Override
    public String getNom() {
        return "le Sanglier";
    }

    @Override
    public String getIcone() {
        return "sanglier";
    }

    @Override
    public int getRecul() {
        return 2;
    }

    @Override
    public String getVerbe() {
        return "charge";
    }

    @Override
    protected double getVitesse() {
        return 520;
    }

    @Override
    protected int getTaille() {
        return 56;
    }

    @Override
    protected double decalageTrajet(double t, double ecart) {
        return -Math.abs(Math.sin(t * Math.PI * 6)) * 9;
    }

    @Override
    protected double flottementRepos(long temps) {
        return Math.sin(temps / 420.0) * 1.5;
    }
}
