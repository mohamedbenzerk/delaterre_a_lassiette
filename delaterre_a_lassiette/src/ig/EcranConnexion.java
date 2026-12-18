/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import moteur.Images;
import sql.JoueurSQL;

/**
 * Connexion pour jouer en réseau : le joueur donne son pseudo (créé dans la table JOUEUR s'il est nouveau).
 */
public final class EcranConnexion extends Ecran {

    private static final int LONGUEUR_MAX = 20;
    private static final double X = 390;
    private static final double Y = 170;
    private static final double L = 500;
    private static final double H = 380;

    private final ChampTexte champPseudo;

    /**
     * @param fenetre la fenêtre du jeu
     */
    public EcranConnexion(FenetreDeJeu fenetre) {
        super(fenetre);
        ajouter(new Bouton("Accueil", null, Theme.BOIS, 20, 20, 150, 44, fenetre::retourAccueil));
        champPseudo = ajouter(new ChampTexte("Ton pseudo", LONGUEUR_MAX, X + 70, Y + 170, L - 140, 54));
        champPseudo.setAction(this::seConnecter);
        ajouter(new Bouton("Se connecter", null, Theme.VERT, X + 110, Y + 250, L - 220, 56, this::seConnecter));
    }

    private void seConnecter() {
        String pseudo = champPseudo.getTexte();
        if (pseudo.length() < 2 || !pseudo.matches("[\\p{L}0-9 _'.-]+")) {
            afficherMessage("Pseudo de 2 à 20 caractères : lettres, chiffres, espace, - ou _.", Theme.BOIS);
            return;
        }
        int idJoueur = new JoueurSQL().connecter(pseudo);
        if (idJoueur <= 0) {
            afficherMessage("Connexion à la base impossible. Vérifie bd.properties et le réseau de l'école, "
                    + "ou lance une partie locale depuis l'accueil.", Theme.ROUGE);
            return;
        }
        fenetre.setIdJoueur(idJoueur);
        fenetre.setPseudo(pseudo);
        fenetre.setIdPartie(0);
        fenetre.setIdPion(0);
        fenetre.allerSalle();
    }

    @Override
    protected void toucheEnfoncee(int code) {
        if (code == KeyEvent.VK_ESCAPE) {
            fenetre.retourAccueil();
        }
    }

    @Override
    protected void dessiner(Graphics2D g) {
        Theme.fondMenu(g);
        Theme.panneau(g, X, Y, L, H, 30, Theme.CREME, Theme.CREME_FONCE);
        Images.dessinerIcone(g, "fermier", X + L / 2, Y - 6, 88);
        Theme.texteCentre(g, "Jouer en réseau", X + L / 2, Y + 90, Theme.titre(36f), Theme.TEXTE);
        Theme.texteCentre(g, "Choisis ton pseudo (2 à 20 caractères)", X + L / 2, Y + 128, Theme.texte(17f), Theme.TEXTE_DOUX);
        Theme.texteCentre(g, "Tous les joueurs doivent être sur le réseau de l'école.", X + L / 2, Y + H - 28,
                Theme.texte(14f), Theme.TEXTE_DOUX);
        Theme.texteCentre(g, "Projet INFO2 · SUPMICROTECH-ENSMM", Theme.LARGEUR / 2.0, 700, Theme.texte(13f),
                new Color(255, 255, 255, 170));
    }
}
