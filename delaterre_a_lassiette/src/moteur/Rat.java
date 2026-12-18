/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Point;

/**
 * Le Rat garde la Cuisine : il sort de son trou, file en zigzag et fait reculer sa cible de 2 cases.
 */
public class Rat extends Monstre {

    /**
     * @param repos position de son trou dans le mur
     */
    public Rat(Point repos) {
        super(Zone.CUISINE, repos);
    }

    @Override
    public String getType() {
        return "RAT";
    }

    @Override
    public String getNom() {
        return "le Rat";
    }

    @Override
    public String getIcone() {
        return "rat";
    }

    @Override
    public int getRecul() {
        return 2;
    }

    @Override
    public String getVerbe() {
        return "mord";
    }

    @Override
    protected double getVitesse() {
        return 640;
    }

    @Override
    protected int getTaille() {
        return 44;
    }

    @Override
    protected double decalageTrajet(double t, double ecart) {
        return Math.sin(t * Math.PI * 10) * 6 * (1 - t);
    }

    @Override
    protected double flottementRepos(long temps) {
        return (temps / 180) % 7 == 0 ? -2 : 0;
    }
}
