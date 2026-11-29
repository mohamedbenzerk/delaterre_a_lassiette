/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package moteur;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

/**
 * Un monstre (PNJ). Le déplacement est écrit une seule fois ici ;
 * chaque monstre écrit seulement son effet dans agir() (polymorphisme).
 * <p>
 * Une attaque se passe en 3 étapes : le monstre va jusqu'au pion (ALLER), s'agite
 * un court instant sur sa case (ATTAQUE, c'est là que l'effet s'applique), puis
 * revient à sa place de repos (RETOUR).
 */
public abstract class Monstre implements Dessinable, Animable {

    /** Taille de l'image du monstre, en pixels. */
    public static final int TAILLE = 48;
    /** Vitesse du monstre, en pixels par image. */
    private static final int VITESSE = 14;
    /** Durée de l'attaque sur la case du pion, en images (12 x 40 ms ≈ 0,5 s). */
    private static final int DUREE_ATTAQUE = 12;
    private static final Color COULEUR_SECOURS = new Color(110, 70, 40);

    /** Étapes de l'animation du monstre. */
    private enum Etat {
        REPOS, ALLER, ATTAQUE, RETOUR
    }

    /** Zone où le monstre agit. */
    protected final Zone zone;
    /** Abscisse de la place de repos, en pixels. */
    protected final int xRepos;
    /** Ordonnée de la place de repos, en pixels. */
    protected final int yRepos;
    /** Abscisse actuelle, en pixels. */
    protected double x;
    /** Ordonnée actuelle, en pixels. */
    protected double y;
    /** Pion visé par l'attaque en cours (null au repos). */
    protected Pion cible;
    private final BufferedImage image;
    private Etat etat;
    private int compteur;
    private Jeu jeuAAppliquer;
    private int xCible;
    private int yCible;

    /**
     * Crée un monstre à sa place de repos.
     *
     * @param zone zone où le monstre agit
     * @param xRepos abscisse de repos en pixels
     * @param yRepos ordonnée de repos en pixels
     * @param cheminImage image du monstre, par exemple "resources/sprites/sanglier.png"
     */
    protected Monstre(Zone zone, int xRepos, int yRepos, String cheminImage) {
        this.zone = zone;
        this.xRepos = xRepos;
        this.yRepos = yRepos;
        this.x = xRepos;
        this.y = yRepos;
        this.image = Images.charger(cheminImage);
        this.etat = Etat.REPOS;
    }

    /** @return zone où le monstre agit */
    public Zone getZone() {
        return zone;
    }

    /** @return "SANGLIER", "TEMPETE" ou "RAT" */
    public abstract String getType();

    /** @return abscisse du monstre en pixels */
    public int getX() {
        return (int) Math.round(x);
    }

    /** @return ordonnée du monstre en pixels */
    public int getY() {
        return (int) Math.round(y);
    }

    /**
     * Lance l'animation jusqu'au pion visé, puis le retour à la place de repos.
     * Seulement l'animation : sert sur les postes qui ne calculent pas le tour du monstre.
     *
     * @param cible pion visé
     */
    public void seDeplacerVers(Pion cible) {
        this.cible = cible;
        // Garder la case visée même si la position du pion est relue en réseau.
        this.xCible = cible.getX() - TAILLE / 4;
        this.yCible = cible.getY() - TAILLE / 4;
        this.jeuAAppliquer = null;
        this.etat = Etat.ALLER;
    }

    /**
     * Lance l'attaque complète : animation, puis effet (agir) quand le monstre arrive sur le pion.
     * Utilisée par GestionMonstres sur le poste qui calcule le tour du monstre.
     *
     * @param cible pion visé
     * @param jeu la partie en cours
     */
    void attaquer(Pion cible, Jeu jeu) {
        seDeplacerVers(cible);
        this.jeuAAppliquer = jeu;
    }

    /**
     * Applique l'effet du monstre sur la cible (appelé quand il arrive sur sa case).
     *
     * @param cible pion visé
     * @param jeu la partie en cours
     */
    public abstract void agir(Pion cible, Jeu jeu);

    /**
     * Rapproche le monstre d'un point.
     *
     * @return vrai si le point est atteint
     */
    private boolean avancerVers(double xCible, double yCible) {
        double dx = xCible - x;
        double dy = yCible - y;
        double distance = Math.hypot(dx, dy);
        if (distance <= VITESSE) {
            x = xCible;
            y = yCible;
            return true;
        }
        x += dx / distance * VITESSE;
        y += dy / distance * VITESSE;
        return false;
    }

    @Override
    public void miseAJour() {
        switch (etat) {
            case ALLER:
                // Le centre du monstre (48 px) va sur le centre du pion (24 px).
                if (avancerVers(xCible, yCible)) {
                    if (jeuAAppliquer != null) {
                        agir(cible, jeuAAppliquer);
                        jeuAAppliquer = null;
                    }
                    compteur = DUREE_ATTAQUE;
                    etat = Etat.ATTAQUE;
                }
                break;
            case ATTAQUE:
                compteur--;
                if (compteur <= 0) {
                    etat = Etat.RETOUR;
                }
                break;
            case RETOUR:
                if (avancerVers(xRepos, yRepos)) {
                    cible = null;
                    etat = Etat.REPOS;
                }
                break;
            default:
                break;
        }
    }

    @Override
    public boolean estEnMouvement() {
        return etat != Etat.REPOS;
    }

    /**
     * Dessine le monstre ; pendant l'attaque, il tremble un peu.
     *
     * @param contexte contexte graphique
     */
    @Override
    public void rendu(Graphics2D contexte) {
        int decalage = etat == Etat.ATTAQUE ? (compteur % 2 == 0 ? 3 : -3) : 0;
        if (image != null) {
            contexte.drawImage(image, getX() + decalage, getY(), TAILLE, TAILLE, null);
        } else {
            contexte.setColor(COULEUR_SECOURS);
            contexte.fillOval(getX() + decalage, getY(), TAILLE, TAILLE);
        }
    }
}
