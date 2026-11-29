/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package moteur;

import java.awt.Graphics2D;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Le tour du monstre, après chaque tour complet. Version 1 : seulement le Sanglier.
 * <p>
 * Règles : s'il n'y a personne dans la Ferme, le Sanglier dort. Un pion visé par une carte
 * Appât est toujours choisi en priorité (texte de la carte). Sinon, le Sanglier attaque
 * 1 fois sur 2 un pion de la Ferme tiré au hasard, le joueur en tête comptant 2 fois.
 * Jeu décompte l'Épouvantail et efface
 * l'Appât après chaque tour du monstre : ce n'est pas fait ici.
 */
public class GestionMonstres implements Dessinable, Animable {

    /** Le monstre attaque 1 fois sur CHANCE (sauf Appât, toujours suivi). */
    public static final int CHANCE = 2;

    private final List<Monstre> monstres;
    private final Random hasard;
    private final Sanglier sanglier;

    /**
     * Crée les monstres de la partie (Version 1 : le Sanglier).
     *
     * @param plateau plateau (place de repos du monstre, lue dans parcours.txt)
     */
    public GestionMonstres(Plateau plateau) {
        this(plateau, new Random());
    }

    GestionMonstres(Plateau plateau, Random hasard) {
        this.monstres = new ArrayList<>();
        this.hasard = hasard;
        Point repos = plateau.getReposMonstre("SANGLIER");
        if (repos == null) {
            System.err.println("parcours.txt : pas de ligne MONSTRE;SANGLIER, le Sanglier est placé en haut à gauche.");
            repos = new Point(0, 0);
        }
        this.sanglier = new Sanglier(repos.x, repos.y);
        monstres.add(sanglier);
    }

    /**
     * Tour du monstre, calculé sur le poste de l'hôte : choix de la cible, déplacement,
     * puis effet quand le monstre arrive sur le pion.
     *
     * @param pions les pions de la partie
     * @param jeu la partie en cours
     * @return le pion visé, ou null si le monstre n'agit pas
     */
    public Pion tourDuMonstre(List<Pion> pions, Jeu jeu) {
        if (!jeu.estHote() || estEnMouvement()) {
            return null;
        }
        List<Pion> dansLaFerme = new ArrayList<>();
        for (Pion pion : pions) {
            if (pion.getZone() == Zone.FERME && !pion.estFini()) {
                dansLaFerme.add(pion);
            }
        }
        if (dansLaFerme.isEmpty()) {
            return null;
        }
        // La carte Appât dit « Le monstre ira chez la cible » : elle passe avant le tirage.
        Pion cible = null;
        for (Pion pion : dansLaFerme) {
            if (pion.isCibleAppat()) {
                cible = pion;
                break;
            }
        }
        if (cible == null) {
            if (!jeu.estDemonstrationSanglier() && hasard.nextInt(CHANCE) != 0) {
                return null;
            }
            cible = tirerCible(dansLaFerme);
        }
        if (jeu.estDemonstrationSanglier()) {
            sanglier.seDeplacerVers(cible);
        } else {
            sanglier.attaquer(cible, jeu);
        }
        return cible;
    }

    /**
     * Tire une cible au hasard ; le pion le plus avancé a 2 chances.
     *
     * @param candidats pions de la Ferme (au moins un)
     * @return la cible
     */
    private Pion tirerCible(List<Pion> candidats) {
        Pion enTete = candidats.get(0);
        for (Pion pion : candidats) {
            if (pion.progression() > enTete.progression()) {
                enTete = pion;
            }
        }
        List<Pion> tirage = new ArrayList<>(candidats);
        tirage.add(enTete);
        return tirage.get(hasard.nextInt(tirage.size()));
    }

    /**
     * Sur les autres postes : seulement l'animation (l'effet est déjà dans la base).
     *
     * @param typeMonstre "SANGLIER", "TEMPETE" ou "RAT"
     * @param cible pion visé
     */
    public void animer(String typeMonstre, Pion cible) {
        for (Monstre monstre : monstres) {
            if (monstre.getType().equals(typeMonstre)) {
                monstre.seDeplacerVers(cible);
                return;
            }
        }
    }

    @Override
    public void miseAJour() {
        for (Monstre monstre : monstres) {
            monstre.miseAJour();
        }
    }

    @Override
    public boolean estEnMouvement() {
        for (Monstre monstre : monstres) {
            if (monstre.estEnMouvement()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void rendu(Graphics2D contexte) {
        for (Monstre monstre : monstres) {
            monstre.rendu(contexte);
        }
    }
}
