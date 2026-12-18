/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Point;

/**
 * La Tempête garde la Route : elle tourbillonne, avance en ondulant et repousse sa cible de 3 cases.
 */
public class Tempete extends Monstre {

    /**
     * @param repos position de repos (au-dessus de la rivière)
     */
    public Tempete(Point repos) {
        super(Zone.ROUTE, repos);
    }

    @Override
    public String getType() {
        return "TEMPETE";
    }

    @Override
    public String getNom() {
        return "la Tempête";
    }

    @Override
    public String getIcone() {
        return "tempete";
    }

    @Override
    public int getRecul() {
        return 3;
    }

    @Override
    public String getVerbe() {
        return "souffle sur";
    }

    @Override
    protected double getVitesse() {
        return 380;
    }

    @Override
    protected int getTaille() {
        return 60;
    }

    @Override
    protected double decalageTrajet(double t, double ecart) {
        return Math.sin(t * Math.PI * 4) * 14;
    }

    @Override
    protected double flottementRepos(long temps) {
        return Math.sin(temps / 600.0) * 4;
    }

    @Override
    protected double rotation(long temps) {
        return Math.sin(temps / 300.0) * 0.18;
    }

    @Override
    protected boolean regardeAGauche() {
        return false;
    }
}
