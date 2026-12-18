/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.Graphics2D;
import java.awt.event.KeyEvent;

/**
 * Élément d'un écran dessiné par le jeu lui-même (bouton, champ de texte).
 * Toutes les coordonnées sont dans le repère logique 1280 x 720.
 */
public abstract class Composant {

    protected double x;
    protected double y;
    protected double largeur;
    protected double hauteur;
    private boolean visible = true;
    private boolean actif = true;
    private boolean survole;
    private boolean appuye;
    /** Animation du survol, de 0 à 1. */
    protected double survol;

    /**
     * @param x gauche
     * @param y haut
     * @param largeur largeur
     * @param hauteur hauteur
     */
    protected Composant(double x, double y, double largeur, double hauteur) {
        this.x = x;
        this.y = y;
        this.largeur = largeur;
        this.hauteur = hauteur;
    }

    /**
     * Déplace le composant.
     *
     * @param nx gauche
     * @param ny haut
     */
    public void placer(double nx, double ny) {
        x = nx;
        y = ny;
    }

    /**
     * @param px x de la souris
     * @param py y de la souris
     * @return vrai si le point est sur le composant
     */
    public boolean contient(double px, double py) {
        return visible && px >= x && px <= x + largeur && py >= y && py <= y + hauteur;
    }

    /** Avance les petites animations (appelée toutes les 40 ms). */
    public void miseAJour() {
        double vise = survole && actif ? 1 : 0;
        survol += (vise - survol) * 0.35;
    }

    /**
     * Dessine le composant.
     *
     * @param g contexte
     */
    public abstract void rendu(Graphics2D g);

    /** Clic gauche sur le composant. */
    public abstract void clic();

    /**
     * Touche tapée quand le composant a le focus (champ de texte).
     *
     * @param e l'événement
     */
    public void touche(KeyEvent e) {
        // rien par défaut
    }

    /** @return vrai si le composant peut recevoir le clavier */
    public boolean prendFocus() {
        return false;
    }

    /** @param focus vrai quand le composant reçoit le clavier */
    public void setFocus(boolean focus) {
        // rien par défaut
    }

    /** @return vrai si affiché */
    public boolean estVisible() {
        return visible;
    }

    /** @param visible vrai pour afficher */
    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    /** @return vrai si on peut cliquer dessus */
    public boolean estActif() {
        return actif;
    }

    /** @param actif vrai pour permettre le clic */
    public void setActif(boolean actif) {
        this.actif = actif;
    }

    /** @param survole vrai si la souris est dessus */
    public void setSurvole(boolean survole) {
        this.survole = survole;
    }

    /** @param appuye vrai pendant l'appui du bouton de la souris */
    public void setAppuye(boolean appuye) {
        this.appuye = appuye;
    }

    /** @return vrai pendant l'appui */
    public boolean estAppuye() {
        return appuye;
    }
}
