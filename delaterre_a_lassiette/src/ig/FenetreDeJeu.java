/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import moteur.Jeu;
import sql.ConnexionBD;

/**
 * La fenêtre du jeu (modèle du cours) : un Timer appelle toutes les 40 ms la mise à jour
 * puis le rendu de l'écran affiché.
 * <p>
 * Tout est dessiné dans un repère logique de 1280 x 720, puis agrandi ou réduit pour remplir
 * la fenêtre : le jeu s'adapte aux petits écrans et au plein écran.
 */
public final class FenetreDeJeu extends JFrame implements ActionListener {

    private static final int PERIODE_MS = 40;

    private final Panneau panneau = new Panneau();
    private final Timer timer;
    private final EcranAccueil accueil;
    private final EcranRegles regles;
    private final EcranConnexion connexion;
    private final EcranSalleAttente salle;
    private final EcranChoixRecette recette;
    private final EcranJeu ecranJeu;
    private final EcranClassement classement;
    private Ecran ecran;
    private Ecran ecranAvantRegles;
    private Jeu jeu;
    private int idJoueur;
    private int idPartie;
    private int idPion;
    private String pseudo = "";

    /** Crée la fenêtre et affiche l'accueil. */
    public FenetreDeJeu() {
        super("De la terre à l'assiette");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        accueil = new EcranAccueil(this);
        regles = new EcranRegles(this);
        connexion = new EcranConnexion(this);
        salle = new EcranSalleAttente(this);
        recette = new EcranChoixRecette(this);
        ecranJeu = new EcranJeu(this);
        classement = new EcranClassement(this);
        setContentPane(panneau);
        panneau.setPreferredSize(tailleDeDepart());
        pack();
        setMinimumSize(new Dimension(640, 400));
        setLocationRelativeTo(null);
        afficher(accueil);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                quitter();
            }
        });
        timer = new Timer(PERIODE_MS, this);
        timer.start();
    }

    /**
     * Taille de départ : 1280 x 720 si l'écran le permet, sinon plus petit (même forme).
     *
     * @return taille de la zone de dessin
     */
    private Dimension tailleDeDepart() {
        Rectangle utile = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        Insets bords = new Insets(32, 8, 8, 8);
        double echelle = Math.min(1, Math.min((utile.width - bords.left - bords.right) / (double) Theme.LARGEUR,
                (utile.height - bords.top - bords.bottom) / (double) Theme.HAUTEUR));
        return new Dimension((int) (Theme.LARGEUR * echelle), (int) (Theme.HAUTEUR * echelle));
    }

    // ================================================================= navigation

    /**
     * Affiche un écran.
     *
     * @param nouvel l'écran
     */
    public void afficher(Ecran nouvel) {
        if (ecran != null) {
            ecran.sortir();
        }
        ecran = nouvel;
        ecran.entrer();
        panneau.requestFocusInWindow();
        panneau.repaint();
    }

    /** Écran d'accueil (la partie en cours est abandonnée). */
    public void retourAccueil() {
        jeu = null;
        idPartie = 0;
        idPion = 0;
        afficher(accueil);
    }

    /** Écran de connexion (partie en réseau). */
    public void allerConnexion() {
        afficher(connexion);
    }

    /** Salle d'attente. */
    public void allerSalle() {
        afficher(salle);
    }

    /** Choix de la recette. */
    public void allerChoixRecette() {
        afficher(recette);
    }

    /** Ouvre les règles ; « Retour » revient à l'écran précédent. */
    public void ouvrirRegles() {
        ecranAvantRegles = ecran;
        afficher(regles);
    }

    /** Ferme les règles. */
    public void fermerRegles() {
        afficher(ecranAvantRegles != null ? ecranAvantRegles : accueil);
    }

    /**
     * Lance une partie en réseau (après le choix des recettes).
     *
     * @param idPartieChoisie partie
     * @param idPionLocal pion du joueur de ce PC
     */
    public void demarrerPartie(int idPartieChoisie, int idPionLocal) {
        try {
            brancherJeu(new Jeu(idPartieChoisie, idPionLocal));
        } catch (RuntimeException e) {
            retourAccueil();
            afficherErreur("Impossible de lancer la partie : " + e.getMessage());
        }
    }

    /**
     * Lance une partie locale (tous les joueurs sur ce PC).
     *
     * @param nbJoueurs 2 à 4
     */
    public void demarrerPartieLocale(int nbJoueurs) {
        try {
            brancherJeu(new Jeu(nbJoueurs));
        } catch (RuntimeException e) {
            afficherErreur("Impossible de lancer la partie locale : " + e.getMessage());
        }
    }

    private void brancherJeu(Jeu nouveau) {
        jeu = nouveau;
        ecranJeu.setJeu(nouveau);
        afficher(ecranJeu);
    }

    /** La partie est finie : écran du classement. */
    public void afficherClassement() {
        afficher(classement);
    }

    /** Ferme le jeu proprement (Timer, connexion à la base). */
    public void quitter() {
        timer.stop();
        ConnexionBD.fermer();
        dispose();
        System.exit(0);
    }

    /**
     * Affiche un message d'erreur en bas de l'écran courant.
     *
     * @param message le message
     */
    public void afficherErreur(String message) {
        if (ecran != null) {
            ecran.afficherMessage(message, Theme.ROUGE);
        }
    }

    // ================================================================= données de la session

    /** @return id du joueur connecté (0 si personne) */
    public int getIdJoueur() {
        return idJoueur;
    }

    /** @param id id du joueur connecté */
    public void setIdJoueur(int id) {
        idJoueur = id;
    }

    /** @return pseudo du joueur connecté */
    public String getPseudo() {
        return pseudo;
    }

    /** @param pseudo pseudo du joueur connecté */
    public void setPseudo(String pseudo) {
        this.pseudo = pseudo;
    }

    /** @return partie choisie (0 si aucune) */
    public int getIdPartie() {
        return idPartie;
    }

    /** @param id partie choisie */
    public void setIdPartie(int id) {
        idPartie = id;
    }

    /** @return pion du joueur dans la partie choisie */
    public int getIdPion() {
        return idPion;
    }

    /** @param id pion du joueur */
    public void setIdPion(int id) {
        idPion = id;
    }

    /** @return la partie en cours (ou null) */
    public Jeu getJeu() {
        return jeu;
    }

    /** @return l'écran affiché */
    public Ecran getEcran() {
        return ecran;
    }

    // ================================================================= boucle de jeu

    /** Toutes les 40 ms : mise à jour de l'écran puis nouveau rendu. */
    @Override
    public void actionPerformed(ActionEvent e) {
        ecran.miseAJour();
        panneau.repaint();
    }

    /**
     * Zone de dessin : agrandit le repère 1280 x 720 à la taille de la fenêtre
     * (bandes sombres si la forme n'est pas la même) et traduit la position de la souris.
     */
    private final class Panneau extends JPanel {

        private static final long serialVersionUID = 1L;
        private double echelle = 1;
        private double decalageX;
        private double decalageY;

        private Panneau() {
            setBackground(new Color(30, 24, 18));
            setFocusable(true);
            setFocusTraversalKeysEnabled(false);
            MouseAdapter souris = new MouseAdapter() {
                @Override
                public void mouseMoved(MouseEvent e) {
                    ecran.sourisBougee(versX(e), versY(e));
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    ecran.sourisBougee(versX(e), versY(e));
                }

                @Override
                public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    ecran.sourisAppuyee(versX(e), versY(e), SwingUtilities.isRightMouseButton(e));
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    ecran.sourisRelachee(versX(e), versY(e), SwingUtilities.isRightMouseButton(e));
                }
            };
            addMouseListener(souris);
            addMouseMotionListener(souris);
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    ecran.touche(e);
                }

                @Override
                public void keyTyped(KeyEvent e) {
                    ecran.touche(e);
                }
            });
        }

        private double versX(MouseEvent e) {
            return (e.getX() - decalageX) / echelle;
        }

        private double versY(MouseEvent e) {
            return (e.getY() - decalageY) / echelle;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            echelle = Math.min(getWidth() / (double) Theme.LARGEUR, getHeight() / (double) Theme.HAUTEUR);
            decalageX = (getWidth() - Theme.LARGEUR * echelle) / 2;
            decalageY = (getHeight() - Theme.HAUTEUR * echelle) / 2;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.translate(decalageX, decalageY);
            g2.scale(echelle, echelle);
            g2.clipRect(0, 0, Theme.LARGEUR, Theme.HAUTEUR);
            ecran.rendu(g2);
            g2.dispose();
        }
    }

    /**
     * Lance le jeu.
     *
     * @param args "--local 2", "--local 3" ou "--local 4" pour aller directement à une partie locale
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FenetreDeJeu fenetre = new FenetreDeJeu();
            fenetre.setVisible(true);
            if (args.length == 2 && "--local".equals(args[0])) {
                try {
                    fenetre.demarrerPartieLocale(Integer.parseInt(args[1]));
                } catch (NumberFormatException e) {
                    fenetre.afficherErreur("Nombre de joueurs incorrect : " + args[1]);
                }
            }
        });
    }
}
