/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;

/**
 * Un monstre qui garde une zone. Quand le dé des monstres le désigne, il quitte son repaire,
 * fonce sur sa cible, la frappe (la cible recule) puis rentre.
 * <p>
 * États : REPOS → ALLER → ATTAQUE → RETOUR → REPOS. Les sous-classes donnent la vitesse,
 * la façon de se déplacer, l'animation au repos et le recul infligé.
 */
public abstract class Monstre implements Dessinable, Animable {

    private static final long DUREE_ATTAQUE = 520;
    private static final Color OMBRE = new Color(20, 30, 10, 80);

    private enum Etat {
        REPOS, ALLER, ATTAQUE, RETOUR
    }

    private final Zone zone;
    private final double xRepos;
    private final double yRepos;
    private double x;
    private double y;
    private double departX;
    private double departY;
    private double cibleX;
    private double cibleY;
    private long debutEtat;
    private long dureeEtat;
    private Etat etat = Etat.REPOS;
    private Runnable impact;
    private boolean versLaDroite;

    /**
     * @param zone zone gardée par le monstre
     * @param repos position de repos (repaire)
     */
    protected Monstre(Zone zone, Point repos) {
        this.zone = zone;
        this.xRepos = repos.x;
        this.yRepos = repos.y;
        this.x = repos.x;
        this.y = repos.y;
    }

    /** @return zone gardée */
    public Zone getZone() {
        return zone;
    }

    /** @return "SANGLIER", "TEMPETE" ou "RAT" (colonne type de la table MONSTRE) */
    public abstract String getType();

    /** @return nom affiché, par exemple "le Sanglier" */
    public abstract String getNom();

    /** @return nom de l'icône */
    public abstract String getIcone();

    /** @return nombre de cases de recul infligées */
    public abstract int getRecul();

    /** @return phrase du journal quand le monstre frappe, par exemple "charge" */
    public abstract String getVerbe();

    /** @return vitesse en pixels par seconde */
    protected abstract double getVitesse();

    /** @return taille de l'icône */
    protected abstract int getTaille();

    /**
     * Position pendant un trajet (les sous-classes ajoutent des bonds, des vagues…).
     *
     * @param t avancement du trajet (0 à 1)
     * @param ecart décalage de base (0 en ligne droite)
     * @return décalage vertical à ajouter, en pixels
     */
    protected abstract double decalageTrajet(double t, double ecart);

    /**
     * Petit mouvement au repos, pour que le monstre ait l'air vivant.
     *
     * @param temps temps actuel en millisecondes
     * @return décalage vertical en pixels
     */
    protected abstract double flottementRepos(long temps);

    /**
     * Rotation de l'icône (la Tempête tourne sur elle-même).
     *
     * @param temps temps actuel
     * @return angle en radians
     */
    protected double rotation(long temps) {
        return 0;
    }

    /** @return vrai si l'icône d'origine regarde vers la gauche (on la retourne pour aller à droite) */
    protected boolean regardeAGauche() {
        return true;
    }

    /**
     * Le monstre fonce vers un point, frappe, puis rentre.
     *
     * @param px x visé (le pion)
     * @param py y visé
     * @param aLImpact action lancée au moment du coup (recul de la cible…)
     */
    public void attaquer(double px, double py, Runnable aLImpact) {
        this.cibleX = px + (px > x ? -22 : 22);
        this.cibleY = py - 6;
        this.impact = aLImpact;
        commencer(Etat.ALLER, cibleX, cibleY);
        Son.jouer(Son.Effet.MONSTRE);
    }

    private void commencer(Etat nouvelEtat, double versX, double versY) {
        etat = nouvelEtat;
        departX = x;
        departY = y;
        debutEtat = Horloge.maintenant();
        double distance = Math.hypot(versX - x, versY - y);
        dureeEtat = nouvelEtat == Etat.ATTAQUE ? DUREE_ATTAQUE : (long) Math.max(350, distance / getVitesse() * 1000);
        if (Math.abs(versX - x) > 1) {
            versLaDroite = versX > x;
        }
    }

    @Override
    public void miseAJour() {
        if (etat == Etat.REPOS) {
            return;
        }
        double t = Horloge.avancement(debutEtat, dureeEtat);
        switch (etat) {
            case ALLER:
                deplacer(t, cibleX, cibleY);
                if (t >= 1) {
                    if (impact != null) {
                        impact.run();
                        impact = null;
                    }
                    commencer(Etat.ATTAQUE, x, y);
                }
                break;
            case ATTAQUE:
                if (t >= 1) {
                    commencer(Etat.RETOUR, xRepos, yRepos);
                }
                break;
            case RETOUR:
                deplacer(t, xRepos, yRepos);
                if (t >= 1) {
                    etat = Etat.REPOS;
                    x = xRepos;
                    y = yRepos;
                }
                break;
            default:
                break;
        }
    }

    private void deplacer(double t, double versX, double versY) {
        double u = Easing.entreeSortieSinus(t);
        x = Easing.lerp(departX, versX, u);
        y = Easing.lerp(departY, versY, u) + decalageTrajet(t, 0);
    }

    /** @return vrai tant que le monstre n'est pas rentré */
    @Override
    public boolean estEnMouvement() {
        return etat != Etat.REPOS;
    }

    /** @return x actuel */
    public double getX() {
        return x;
    }

    /** @return y actuel */
    public double getY() {
        return y;
    }

    @Override
    public void rendu(Graphics2D g) {
        long temps = Horloge.maintenant();
        double dy = etat == Etat.REPOS ? flottementRepos(temps) : 0;
        double dx = 0;
        if (etat == Etat.ATTAQUE) {
            dx = Math.sin(temps / 25.0) * 4;
        }
        int taille = getTaille();
        g.setColor(OMBRE);
        g.fill(new Ellipse2D.Double(x - taille * 0.38, y + taille * 0.32, taille * 0.76, taille * 0.2));
        AffineTransform ancien = g.getTransform();
        g.translate(x + dx, y + dy);
        g.rotate(rotation(temps));
        if (versLaDroite == regardeAGauche() && etat != Etat.REPOS) {
            g.scale(-1, 1);
        }
        Images.dessinerIcone(g, getIcone(), 0, 0, taille);
        g.setTransform(ancien);
    }
}
