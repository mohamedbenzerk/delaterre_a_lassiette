/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package ig;

import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JPanel;
import moteur.Jeu;
import moteur.Pion;
import sql.JoueurSQL;

/**
 * Classement de fin de partie : « Victoire ! » ou le rang du joueur, puis les rangs et scores.
 * En réseau, le résultat du joueur de ce PC est enregistré une fois (JoueurSQL).
 */
public final class EcranClassement extends JPanel {

    private static final int X_TABLEAU = 290;
    private static final int Y_TABLEAU = 190;
    private static final int LARGEUR_TABLEAU = 700;
    private static final int HAUTEUR_LIGNE = 66;
    private static final Color[] MEDAILLES = {
        new Color(230, 180, 30), new Color(170, 170, 180), new Color(190, 120, 60), new Color(130, 110, 90)
    };

    private final FenetreDeJeu fenetre;
    private transient Jeu jeu;
    private transient Jeu dernierJeuEnregistre;
    private transient List<Pion> classement;

    /**
     * Crée l'écran.
     *
     * @param fenetre fenêtre principale (changement d'écran, identifiants de session)
     */
    public EcranClassement(FenetreDeJeu fenetre) {
        this.fenetre = fenetre;
        this.classement = new ArrayList<>();
        setLayout(null);

        JButton accueil = Theme.bouton("Retour à l'accueil", Theme.VERT);
        accueil.setBounds(Theme.LARGEUR / 2 - 270, 560, 260, 46);
        accueil.addActionListener(e -> fenetre.retourAccueil());
        add(accueil);

        JButton quitter = Theme.bouton("Quitter", Theme.BRUN);
        quitter.setBounds(Theme.LARGEUR / 2 + 10, 560, 260, 46);
        quitter.addActionListener(e -> fenetre.quitter());
        add(quitter);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                afficherResultat();
            }
        });
    }

    /**
     * Lit le classement de la partie et enregistre le résultat de ce joueur (une seule fois).
     */
    private void afficherResultat() {
        jeu = fenetre.getJeu();
        classement = jeu == null ? new ArrayList<>() : jeu.getClassement();
        boolean enReseau = jeu != null && jeu.getIdPartie() > 0;
        if (enReseau && fenetre.getIdJoueur() > 0 && jeu != dernierJeuEnregistre && jeu.getPionLocal() != null) {
            new JoueurSQL().enregistrerResultat(fenetre.getIdJoueur(), jeu.getPionLocal().getRang());
            dernierJeuEnregistre = jeu;
        }
        repaint();
    }

    /** @return le grand titre : victoire, rang du joueur, ou gagnant de la partie locale */
    private String titre() {
        if (jeu == null || classement.isEmpty()) {
            return "Partie terminée";
        }
        if (jeu.getIdPartie() == 0) {
            return "Victoire de " + classement.get(0).getPseudo() + " !";
        }
        int rang = jeu.getPionLocal().getRang();
        return rang == 1 ? "Victoire !" : "Tu termines " + Theme.texteRang(rang);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Theme.peindreFond(g, this);
        Graphics2D g2 = Theme.lisser(g);

        String titre = titre();
        g2.setFont(Theme.TITRE);
        FontMetrics mesure = g2.getFontMetrics();
        g2.setColor(titre.startsWith("Victoire") ? Theme.VERT : Theme.BRUN);
        g2.drawString(titre, (getWidth() - mesure.stringWidth(titre)) / 2, 100);
        g2.setFont(Theme.NORMAL);
        String sousTitre = "Bravo à tous les cuisiniers !";
        g2.setColor(Theme.TEXTE);
        g2.drawString(sousTitre, (getWidth() - g2.getFontMetrics().stringWidth(sousTitre)) / 2, 140);

        for (int i = 0; i < classement.size(); i++) {
            dessinerLigne(g2, classement.get(i), Y_TABLEAU + i * HAUTEUR_LIGNE);
        }
    }

    /**
     * Une ligne du classement : médaille et rang, couleur, pseudo, recette, score.
     */
    private void dessinerLigne(Graphics2D g2, Pion pion, int y) {
        boolean moi = jeu != null && jeu.getIdPartie() > 0 && pion == jeu.getPionLocal();
        g2.setColor(moi ? Theme.CREME_FONCE : Color.WHITE);
        g2.fillRoundRect(X_TABLEAU, y, LARGEUR_TABLEAU, HAUTEUR_LIGNE - 10, 18, 18);

        int rang = Math.max(1, pion.getRang());
        g2.setColor(MEDAILLES[Math.min(rang, MEDAILLES.length) - 1]);
        g2.fillOval(X_TABLEAU + 14, y + 8, 40, 40);
        g2.setColor(Color.WHITE);
        g2.setFont(Theme.SOUS_TITRE);
        String texteRang = Theme.texteRang(rang);
        g2.drawString(texteRang, X_TABLEAU + 34 - g2.getFontMetrics().stringWidth(texteRang) / 2, y + 36);

        g2.setColor(Theme.couleurPion(pion.getCouleur()));
        g2.fillOval(X_TABLEAU + 76, y + 18, 20, 20);
        g2.setColor(Theme.TEXTE);
        g2.setFont(Theme.GRAS);
        g2.drawString(pion.getPseudo() + (moi ? "  (moi)" : ""), X_TABLEAU + 110, y + 34);
        g2.setFont(Theme.NORMAL);
        if (pion.getRecette() != null) {
            g2.drawString(pion.getRecette().getNom(), X_TABLEAU + 360, y + 34);
        }
        g2.setFont(Theme.GRAS);
        String score = pion.getScore() + " pts";
        g2.drawString(score, X_TABLEAU + LARGEUR_TABLEAU - 24 - g2.getFontMetrics().stringWidth(score), y + 34);
    }
}
