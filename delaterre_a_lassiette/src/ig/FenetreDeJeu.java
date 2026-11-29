/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package ig;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import moteur.Jeu;
import sql.ConnexionBD;

/**
 * La fenêtre du jeu (1280 x 640), sur le modèle FenetreDeJeu du prof :
 * un Timer de 40 ms appelle jeu.miseAJour() puis redessine.
 * <p>
 * Les écrans sont gérés par un CardLayout, dans cet ordre :
 * ACCUEIL → CONNEXION → SALLE (attente) → RECETTE → JEU → CLASSEMENT.
 * La partie locale va directement de l'ACCUEIL au JEU.
 */
public final class FenetreDeJeu extends JFrame implements ActionListener {

    /** Écran d'accueil (titre, image du plateau, choix réseau ou local). */
    public static final String ACCUEIL = "ACCUEIL";
    /** Écran de connexion (pseudo). */
    public static final String CONNEXION = "CONNEXION";
    /** Salle d'attente (créer ou rejoindre une partie). */
    public static final String SALLE = "SALLE";
    /** Choix de la recette. */
    public static final String RECETTE = "RECETTE";
    /** Plateau et panneau du joueur. */
    public static final String JEU = "JEU";
    /** Classement de fin de partie. */
    public static final String CLASSEMENT = "CLASSEMENT";

    private static final int PERIODE_MS = 40;

    private final CardLayout cartes;
    private final JPanel conteneur;
    private final PanneauPlateau panneauPlateau;
    private final PanneauHUD panneauHUD;
    private final Timer timer;
    private String ecranCourant;
    private Jeu jeu;
    private int idJoueur;
    private int idPartie;
    private int idPion;

    /**
     * Crée la fenêtre et ses écrans, puis affiche l'accueil.
     */
    public FenetreDeJeu() {
        super("De la terre à l'assiette");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        cartes = new CardLayout();
        conteneur = new JPanel(cartes);
        panneauPlateau = new PanneauPlateau();
        panneauHUD = new PanneauHUD();

        JPanel ecranJeu = new JPanel(new BorderLayout());
        ecranJeu.add(panneauPlateau, BorderLayout.CENTER);
        ecranJeu.add(panneauHUD, BorderLayout.EAST);

        conteneur.add(new EcranAccueil(this), ACCUEIL);
        conteneur.add(new EcranConnexion(this), CONNEXION);
        conteneur.add(new EcranSalleAttente(this), SALLE);
        conteneur.add(new EcranChoixRecette(this), RECETTE);
        conteneur.add(ecranJeu, JEU);
        conteneur.add(new EcranClassement(this), CLASSEMENT);
        setContentPane(conteneur);
        pack();
        setLocationRelativeTo(null);
        ecranCourant = ACCUEIL;

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                ConnexionBD.fermer();
            }
        });
        timer = new Timer(PERIODE_MS, this);
        timer.start();
    }

    /**
     * Affiche un écran.
     *
     * @param nom ACCUEIL, CONNEXION, SALLE, RECETTE, JEU ou CLASSEMENT
     */
    public void afficherEcran(String nom) {
        ecranCourant = nom;
        cartes.show(conteneur, nom);
    }

    /**
     * Démarre une partie en réseau.
     *
     * @param idPartie identifiant de la partie
     * @param idPionLocal pion du joueur de ce PC
     */
    public void demarrerPartie(int idPartie, int idPionLocal) {
        try {
            brancherJeu(new Jeu(idPartie, idPionLocal));
        } catch (RuntimeException e) {
            afficherErreur("Impossible de lancer la partie : " + e.getMessage());
            retourAccueil();
        }
    }

    /**
     * Démarre une partie locale de test (4 joueurs sur ce PC), sans base de données.
     */
    public void demarrerPartieLocale() {
        try {
            brancherJeu(new Jeu());
        } catch (RuntimeException e) {
            afficherErreur("Impossible de lancer la partie locale : " + e.getMessage());
        }
    }

    /**
     * Revient à l'accueil et oublie la partie en cours.
     */
    public void retourAccueil() {
        jeu = null;
        panneauPlateau.setJeu(null);
        panneauHUD.setJeu(null);
        idPartie = 0;
        idPion = 0;
        afficherEcran(ACCUEIL);
    }

    /**
     * Ferme la connexion à la base et quitte le jeu.
     */
    public void quitter() {
        timer.stop();
        ConnexionBD.fermer();
        dispose();
        System.exit(0);
    }

    /**
     * Affiche un message d'erreur dans une petite fenêtre.
     *
     * @param message le message
     */
    public void afficherErreur(String message) {
        JOptionPane.showMessageDialog(this, message, "Erreur", JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Branche une nouvelle partie sur les deux panneaux et affiche le plateau.
     *
     * @param nouveauJeu la partie
     */
    private void brancherJeu(Jeu nouveauJeu) {
        this.jeu = nouveauJeu;
        panneauPlateau.setJeu(nouveauJeu);
        panneauHUD.setJeu(nouveauJeu);
        afficherEcran(JEU);
    }

    /** @return identifiant du joueur connecté (0 avant la connexion) */
    public int getIdJoueur() {
        return idJoueur;
    }

    /** @param id identifiant du joueur connecté */
    public void setIdJoueur(int id) {
        this.idJoueur = id;
    }

    /** @return identifiant de la partie (0 hors partie) */
    public int getIdPartie() {
        return idPartie;
    }

    /** @param id identifiant de la partie */
    public void setIdPartie(int id) {
        this.idPartie = id;
    }

    /** @return identifiant du pion du joueur de ce PC (0 hors partie) */
    public int getIdPion() {
        return idPion;
    }

    /** @param id identifiant du pion du joueur de ce PC */
    public void setIdPion(int id) {
        this.idPion = id;
    }

    /** @return la partie en cours (null avant la partie) */
    public Jeu getJeu() {
        return jeu;
    }

    /**
     * Boucle de jeu appelée par le Timer toutes les 40 ms, seulement sur l'écran JEU.
     * Quand la partie est terminée, le classement s'affiche.
     *
     * @param e événement du Timer
     */
    @Override
    public void actionPerformed(ActionEvent e) {
        if (jeu == null || !JEU.equals(ecranCourant)) {
            return;
        }
        jeu.miseAJour();
        if (jeu.estTermine()) {
            afficherEcran(CLASSEMENT);
        }
        panneauPlateau.repaint();
        panneauHUD.repaint();
    }

    /**
     * Lance le jeu.
     *
     * @param args utiliser --demo-sanglier pour montrer le déplacement sans effet (IG-3)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            FenetreDeJeu fenetre = new FenetreDeJeu();
            if (args.length == 1 && "--demo-sanglier".equals(args[0])) {
                fenetre.brancherJeu(Jeu.demonstrationSanglier());
            }
            fenetre.setVisible(true);
        });
    }
}
