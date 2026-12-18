/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Objet animé à l'écran.
 * <p>
 * Implémentée par Pion, De, Monstre, GestionMonstres et Effets.
 * Jeu.miseAJour() appelle miseAJour() sur chaque objet toutes les 40 ms.
 */
public interface Animable {

    /**
     * Fait avancer l'animation d'une image (appelée toutes les 40 ms).
     */
    void miseAJour();

    /**
     * Indique si l'objet est en train de se déplacer.
     *
     * @return vrai pendant toute l'animation
     */
    boolean estEnMouvement();
}
