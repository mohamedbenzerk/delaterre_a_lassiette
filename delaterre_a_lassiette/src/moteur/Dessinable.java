/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Graphics2D;

/**
 * Objet qui sait se dessiner dans la fenêtre de jeu.
 * <p>
 * Implémentée par Plateau, Case, Pion, Monstre et GestionMonstres.
 * Jeu.rendu() appelle rendu() sur chaque objet, dans l'ordre :
 * décor, cases, monstres, pions.
 */
public interface Dessinable {

    /**
     * Dessine l'objet.
     *
     * @param contexte contexte graphique de la fenêtre de jeu
     */
    void rendu(Graphics2D contexte);
}
