/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import moteur.Easing;

/**
 * Un écran du jeu (accueil, salle d'attente, partie…). Tout est dessiné dans le repère
 * logique 1280 x 720 : la fenêtre agrandit ou réduit l'image selon la taille de l'écran.
 * <p>
 * L'écran reçoit miseAJour() toutes les 40 ms, puis rendu(). Les clics et les touches
 * sont envoyés à ses composants (boutons, champs de texte).
 */
public abstract class Ecran {

    private static final long DUREE_MESSAGE = 4500;

    protected final FenetreDeJeu fenetre;
    protected final List<Composant> composants = new ArrayList<>();
    private Composant focus;
    private String message;
    private Color couleurMessage;
    private long debutMessage;

    /**
     * @param fenetre la fenêtre du jeu
     */
    protected Ecran(FenetreDeJeu fenetre) {
        this.fenetre = fenetre;
    }

    /**
     * Ajoute un composant à l'écran.
     *
     * @param c le composant
     * @param <T> type du composant
     * @return le composant (pour l'écrire en une ligne)
     */
    protected <T extends Composant> T ajouter(T c) {
        composants.add(c);
        return c;
    }

    /** Appelée quand l'écran apparaît. */
    public void entrer() {
        message = null;
        for (Composant c : composants) {
            if (c.prendFocus() && c.estVisible()) {
                donnerFocus(c);
                return;
            }
        }
    }

    /** Appelée quand l'écran disparaît. */
    public void sortir() {
        // rien par défaut
    }

    /** Mise à jour toutes les 40 ms (animations, lecture de la base…). */
    public void miseAJour() {
        for (Composant c : composants) {
            c.miseAJour();
        }
    }

    /**
     * Dessine le fond et le contenu propre à l'écran (avant les composants).
     *
     * @param g contexte (repère 1280 x 720)
     */
    protected abstract void dessiner(Graphics2D g);

    /**
     * Dessine ce qui passe devant les composants (fenêtres par-dessus…). Rien par défaut.
     *
     * @param g contexte
     */
    protected void dessinerDevant(Graphics2D g) {
        // rien par défaut
    }

    /**
     * Dessine l'écran complet.
     *
     * @param g contexte
     */
    public final void rendu(Graphics2D g) {
        Theme.lisser(g);
        dessiner(g);
        for (Composant c : composants) {
            c.rendu(g);
        }
        dessinerDevant(g);
        dessinerMessage(g);
    }

    /**
     * Affiche un message en bas de l'écran pendant quelques secondes.
     *
     * @param texte le message
     * @param couleur couleur du bandeau
     */
    public void afficherMessage(String texte, Color couleur) {
        message = texte;
        couleurMessage = couleur;
        debutMessage = System.currentTimeMillis();
    }

    private void dessinerMessage(Graphics2D g) {
        if (message == null) {
            return;
        }
        double t = (System.currentTimeMillis() - debutMessage) / (double) DUREE_MESSAGE;
        if (t >= 1) {
            message = null;
            return;
        }
        double entree = Easing.sortieRetour(Math.min(1, t * 8));
        double sortie = t > 0.9 ? (1 - t) / 0.1 : 1;
        Font police = Theme.gras(17f);
        List<String> lignes = Theme.couper(g, message, police, 760);
        double h = 26 + lignes.size() * 24;
        double l = 820;
        double x = (Theme.LARGEUR - l) / 2;
        double y = Theme.HAUTEUR - 30 - h + (1 - entree) * 40;
        java.awt.Composite ancien = Theme.opacite(g, sortie);
        Theme.panneau(g, x, y, l, h, 22, couleurMessage, null);
        for (int i = 0; i < lignes.size(); i++) {
            Theme.texteCentre(g, lignes.get(i), Theme.LARGEUR / 2.0, y + 32 + i * 24, police, Color.WHITE);
        }
        g.setComposite(ancien);
    }

    // ================================================================= souris et clavier

    /**
     * La souris bouge.
     *
     * @param x x logique
     * @param y y logique
     */
    public void sourisBougee(double x, double y) {
        for (Composant c : composants) {
            c.setSurvole(c.contient(x, y) && c.estActif());
        }
    }

    /**
     * Bouton de la souris enfoncé.
     *
     * @param x x logique
     * @param y y logique
     * @param droit vrai pour le bouton droit
     */
    public void sourisAppuyee(double x, double y, boolean droit) {
        if (droit) {
            return;
        }
        for (Composant c : composants) {
            c.setAppuye(c.contient(x, y) && c.estActif());
        }
    }

    /**
     * Bouton de la souris relâché : c'est un clic si on est toujours sur le composant.
     *
     * @param x x logique
     * @param y y logique
     * @param droit vrai pour le bouton droit
     */
    public void sourisRelachee(double x, double y, boolean droit) {
        Composant touche = null;
        for (int i = composants.size() - 1; i >= 0; i--) {
            Composant c = composants.get(i);
            if (touche == null && c.estAppuye() && c.contient(x, y) && c.estActif() && !droit) {
                touche = c;
            }
            c.setAppuye(false);
        }
        if (touche != null) {
            if (touche.prendFocus()) {
                donnerFocus(touche);
            }
            touche.clic();
        } else {
            clicAilleurs(x, y, droit);
        }
    }

    /**
     * Clic qui ne tombe sur aucun composant (le plateau de jeu par exemple).
     *
     * @param x x logique
     * @param y y logique
     * @param droit vrai pour le bouton droit
     */
    protected void clicAilleurs(double x, double y, boolean droit) {
        // rien par défaut
    }

    /**
     * Touche du clavier (tapée ou enfoncée).
     *
     * @param e l'événement
     */
    public void touche(KeyEvent e) {
        if (focus != null && focus.estVisible()) {
            if (e.getID() == KeyEvent.KEY_PRESSED && e.getKeyCode() == KeyEvent.VK_TAB) {
                focusSuivant();
                return;
            }
            focus.touche(e);
        }
        if (e.getID() == KeyEvent.KEY_PRESSED) {
            toucheEnfoncee(e.getKeyCode());
        }
    }

    /**
     * Raccourci clavier propre à l'écran.
     *
     * @param code code de la touche (KeyEvent.VK_...)
     */
    protected void toucheEnfoncee(int code) {
        // rien par défaut
    }

    /**
     * Donne le clavier à un composant.
     *
     * @param c le composant (ou null)
     */
    protected void donnerFocus(Composant c) {
        if (focus != null) {
            focus.setFocus(false);
        }
        focus = c;
        if (c != null) {
            c.setFocus(true);
        }
    }

    private void focusSuivant() {
        List<Composant> champs = new ArrayList<>();
        for (Composant c : composants) {
            if (c.prendFocus() && c.estVisible()) {
                champs.add(c);
            }
        }
        if (!champs.isEmpty()) {
            int i = champs.indexOf(focus);
            donnerFocus(champs.get((i + 1) % champs.size()));
        }
    }
}
