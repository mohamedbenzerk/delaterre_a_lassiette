/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Graphics2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Les trois monstres (Sanglier, Tempête, Rat) et le choix de leur cible.
 * <p>
 * Règle : le monstre attaque le joueur le plus avancé de sa zone. Un joueur arrivé
 * ou protégé par un Épouvantail est ignoré.
 */
public class GestionMonstres implements Dessinable, Animable {

    private final List<Monstre> monstres = new ArrayList<>();

    /**
     * @param plateau plateau (positions de repos des monstres)
     */
    public GestionMonstres(Plateau plateau) {
        monstres.add(new Sanglier(plateau.getReposMonstre("SANGLIER")));
        monstres.add(new Tempete(plateau.getReposMonstre("TEMPETE")));
        monstres.add(new Rat(plateau.getReposMonstre("RAT")));
    }

    /** @return les trois monstres (liste non modifiable) */
    public List<Monstre> getMonstres() {
        return Collections.unmodifiableList(monstres);
    }

    /**
     * @param zone une zone
     * @return le monstre qui garde cette zone
     */
    public Monstre getMonstre(Zone zone) {
        for (Monstre m : monstres) {
            if (m.getZone() == zone) {
                return m;
            }
        }
        return monstres.get(0);
    }

    /**
     * @param type "SANGLIER", "TEMPETE" ou "RAT"
     * @return le monstre, ou null
     */
    public Monstre getMonstre(String type) {
        for (Monstre m : monstres) {
            if (m.getType().equals(type)) {
                return m;
            }
        }
        return null;
    }

    /**
     * @param pion un pion
     * @return vrai si un monstre peut l'attaquer (pas arrivé, pas d'Épouvantail)
     */
    public static boolean attaquable(Pion pion) {
        return !pion.estFini() && pion.getToursEpouvantail() == 0;
    }

    /**
     * Cherche la cible d'un Appât : le plus avancé des pions appâtés et attaquables.
     *
     * @param pions les pions
     * @return le pion appâté, ou null
     */
    public Pion cibleAppat(List<Pion> pions) {
        Pion meilleur = null;
        for (Pion p : pions) {
            if (p.isCibleAppat() && attaquable(p) && (meilleur == null || p.getPosition() > meilleur.getPosition())) {
                meilleur = p;
            }
        }
        return meilleur;
    }

    /**
     * Cible désignée par une face du dé des monstres.
     *
     * @param face face tirée
     * @param pions les pions
     * @return la cible, ou null si personne n'est attaqué
     */
    public Pion choisirCible(FaceMonstre face, List<Pion> pions) {
        switch (face) {
            case SANGLIER:
                return plusAvance(pions, Zone.FERME);
            case TEMPETE:
                return plusAvance(pions, Zone.ROUTE);
            case RAT:
                return plusAvance(pions, Zone.CUISINE);
            case CIBLE:
                return plusAvance(pions, null);
            default:
                return null;
        }
    }

    /**
     * @param pions les pions
     * @param zone zone cherchée (null = tout le parcours)
     * @return le pion attaquable le plus avancé (à égalité : le premier dans l'ordre de jeu)
     */
    private static Pion plusAvance(List<Pion> pions, Zone zone) {
        Pion meilleur = null;
        for (Pion p : pions) {
            if (attaquable(p) && (zone == null || p.getZone() == zone)
                    && (meilleur == null || p.getPosition() > meilleur.getPosition())) {
                meilleur = p;
            }
        }
        return meilleur;
    }

    /** @return vrai si un monstre est en route */
    @Override
    public boolean estEnMouvement() {
        for (Monstre m : monstres) {
            if (m.estEnMouvement()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void miseAJour() {
        for (Monstre m : monstres) {
            m.miseAJour();
        }
    }

    @Override
    public void rendu(Graphics2D g) {
        for (Monstre m : monstres) {
            if (!m.estEnMouvement()) {
                m.rendu(g);
            }
        }
        for (Monstre m : monstres) {
            if (m.estEnMouvement()) {
                m.rendu(g);
            }
        }
    }
}
