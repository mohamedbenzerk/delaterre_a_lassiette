/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package ig;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import sql.JoueurSQL;

/**
 * Écran de connexion : le joueur saisit son pseudo (JoueurSQL.connecter),
 * puis va dans la salle d'attente.
 */
public final class EcranConnexion extends JPanel {

    private static final int LONGUEUR_MAX = 20;
    private static final int X_BOITE = 410;
    private static final int Y_BOITE = 150;
    private static final int LARGEUR_BOITE = 460;
    private static final int HAUTEUR_BOITE = 330;

    private final FenetreDeJeu fenetre;
    private final JTextField champPseudo;
    private final JLabel message;

    /**
     * Crée l'écran.
     *
     * @param fenetre fenêtre principale (changement d'écran, identifiants de session)
     */
    public EcranConnexion(FenetreDeJeu fenetre) {
        this.fenetre = fenetre;
        setLayout(null);

        JButton retour = Theme.bouton("Accueil", Theme.BRUN);
        retour.setBounds(20, 24, 140, 36);
        retour.addActionListener(e -> fenetre.afficherEcran(FenetreDeJeu.ACCUEIL));
        add(retour);

        JLabel titre = Theme.texte("Connexion", Theme.TITRE, Theme.VERT);
        titre.setBounds(X_BOITE, Y_BOITE + 20, LARGEUR_BOITE, 50);
        add(titre);

        JLabel invite = Theme.texte("Ton pseudo (2 à 20 caractères) :", Theme.NORMAL, Theme.TEXTE);
        invite.setBounds(X_BOITE, Y_BOITE + 95, LARGEUR_BOITE, 24);
        add(invite);

        champPseudo = new JTextField();
        champPseudo.setFont(Theme.SOUS_TITRE);
        champPseudo.setHorizontalAlignment(JTextField.CENTER);
        champPseudo.setBorder(BorderFactory.createLineBorder(Theme.VERT, 2));
        champPseudo.setBounds(X_BOITE + 60, Y_BOITE + 125, LARGEUR_BOITE - 120, 44);
        champPseudo.addActionListener(e -> seConnecter());
        add(champPseudo);

        JButton connexion = Theme.bouton("Se connecter", Theme.VERT);
        connexion.setBounds(X_BOITE + 110, Y_BOITE + 190, LARGEUR_BOITE - 220, 46);
        connexion.addActionListener(e -> seConnecter());
        add(connexion);

        message = Theme.texte(" ", Theme.PETIT, Theme.ROUGE);
        message.setBounds(X_BOITE + 10, Y_BOITE + 250, LARGEUR_BOITE - 20, 60);
        add(message);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                message.setText(" ");
                champPseudo.requestFocusInWindow();
            }
        });
    }

    /**
     * Vérifie le pseudo, puis connecte le joueur (il est créé s'il n'existe pas).
     */
    private void seConnecter() {
        String pseudo = champPseudo.getText().trim();
        if (pseudo.length() < 2 || pseudo.length() > LONGUEUR_MAX || !pseudo.matches("[\\p{L}0-9 _-]+")) {
            message.setText("Pseudo de 2 à 20 caractères : lettres, chiffres, espace, - ou _.");
            return;
        }
        int idJoueur = new JoueurSQL().connecter(pseudo);
        if (idJoueur <= 0) {
            message.setText("<html><center>Connexion à la base impossible. Vérifie bd.properties et le réseau "
                    + "de l'école,<br>ou lance une partie locale depuis l'accueil.</center></html>");
            return;
        }
        fenetre.setIdJoueur(idJoueur);
        fenetre.setIdPartie(0);
        fenetre.setIdPion(0);
        fenetre.afficherEcran(FenetreDeJeu.SALLE);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Theme.peindreFond(g, this);
        Graphics2D g2 = Theme.lisser(g);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(X_BOITE, Y_BOITE, LARGEUR_BOITE, HAUTEUR_BOITE, 24, 24);
        g2.setColor(Theme.CREME_FONCE);
        g2.drawRoundRect(X_BOITE, Y_BOITE, LARGEUR_BOITE, HAUTEUR_BOITE, 24, 24);
    }
}
