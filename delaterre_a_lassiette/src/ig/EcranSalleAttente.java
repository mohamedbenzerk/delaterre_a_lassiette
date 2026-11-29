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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.Timer;
import moteur.Pion;
import sql.MonstreSQL;
import sql.PartieSQL;
import sql.PionSQL;

/**
 * Salle d'attente, en deux étapes :
 * <ol>
 * <li>choisir une partie en attente (ou en créer une) ;</li>
 * <li>dans la partie : liste des joueurs, bouton Prêt, et bouton Lancer pour l'hôte.</li>
 * </ol>
 * L'écran relit la base toutes les 0,5 s. Quand l'hôte lance la partie
 * (état CHOIX_RECETTE), tous les postes passent au choix de la recette.
 */
public final class EcranSalleAttente extends JPanel {

    /** Nombre maximum de joueurs dans une partie. */
    public static final int JOUEURS_MAX = 4;

    private static final int PERIODE_MS = 500;
    private static final int X_BOITE = 290;
    private static final int Y_BOITE = 110;
    private static final int LARGEUR_BOITE = 700;
    private static final int HAUTEUR_BOITE = 470;

    private final FenetreDeJeu fenetre;
    private final transient PartieSQL partieSQL;
    private final transient PionSQL pionSQL;
    private final Timer timer;

    // Étape 1 : choisir une partie
    private final JPanel panneauChoix;
    private final DefaultListModel<String> modeleParties;
    private final JList<String> listeParties;
    private final List<Integer> idParties;
    private final JTextField champNom;

    // Étape 2 : dans la partie
    private final JPanel panneauPartie;
    private final JLabel titrePartie;
    private final JButton boutonPret;
    private final JButton boutonLancer;
    private transient List<Pion> joueurs;
    private boolean pret;

    private final JLabel message;

    /**
     * Crée l'écran.
     *
     * @param fenetre fenêtre principale (changement d'écran, identifiants de session)
     */
    public EcranSalleAttente(FenetreDeJeu fenetre) {
        this.fenetre = fenetre;
        this.partieSQL = new PartieSQL();
        this.pionSQL = new PionSQL();
        this.idParties = new ArrayList<>();
        this.joueurs = new ArrayList<>();
        setLayout(null);

        JButton retour = Theme.bouton("Accueil", Theme.BRUN);
        retour.setBounds(20, 24, 140, 36);
        retour.addActionListener(e -> fenetre.retourAccueil());
        add(retour);

        JLabel titre = Theme.texte("Salle d'attente", Theme.TITRE, Theme.VERT);
        titre.setBounds(X_BOITE, 40, LARGEUR_BOITE, 50);
        add(titre);

        // --- Étape 1
        panneauChoix = new JPanel(null);
        panneauChoix.setOpaque(false);
        panneauChoix.setBounds(X_BOITE, Y_BOITE, LARGEUR_BOITE, HAUTEUR_BOITE);
        JLabel enAttente = Theme.texte("Parties en attente de joueurs :", Theme.GRAS, Theme.TEXTE);
        enAttente.setBounds(0, 20, LARGEUR_BOITE, 24);
        panneauChoix.add(enAttente);
        modeleParties = new DefaultListModel<>();
        listeParties = new JList<>(modeleParties);
        listeParties.setFont(Theme.NORMAL);
        listeParties.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        listeParties.setFixedCellHeight(30);
        JScrollPane defilement = new JScrollPane(listeParties);
        defilement.setBorder(BorderFactory.createLineBorder(Theme.CREME_FONCE, 2));
        defilement.setBounds(60, 55, LARGEUR_BOITE - 120, 200);
        panneauChoix.add(defilement);
        JButton rejoindre = Theme.bouton("Rejoindre la partie choisie", Theme.VERT);
        rejoindre.setBounds(200, 270, 300, 44);
        rejoindre.addActionListener(e -> rejoindre());
        panneauChoix.add(rejoindre);
        JLabel nouvelle = Theme.texte("Ou crée une nouvelle partie :", Theme.GRAS, Theme.TEXTE);
        nouvelle.setBounds(0, 335, LARGEUR_BOITE, 24);
        panneauChoix.add(nouvelle);
        champNom = new JTextField("Partie de la ferme");
        champNom.setFont(Theme.NORMAL);
        champNom.setBounds(120, 370, 300, 40);
        champNom.addActionListener(e -> creer());
        panneauChoix.add(champNom);
        JButton creer = Theme.bouton("Créer", Theme.VERT_CLAIR);
        creer.setBounds(435, 370, 145, 40);
        creer.addActionListener(e -> creer());
        panneauChoix.add(creer);
        add(panneauChoix);

        // --- Étape 2
        panneauPartie = new JPanel(null);
        panneauPartie.setOpaque(false);
        panneauPartie.setBounds(X_BOITE, Y_BOITE, LARGEUR_BOITE, HAUTEUR_BOITE);
        titrePartie = Theme.texte(" ", Theme.SOUS_TITRE, Theme.TEXTE);
        titrePartie.setBounds(0, 20, LARGEUR_BOITE, 30);
        panneauPartie.add(titrePartie);
        boutonPret = Theme.bouton("Je suis prêt", Theme.VERT);
        boutonPret.setBounds(130, 360, 210, 46);
        boutonPret.addActionListener(e -> changerPret());
        panneauPartie.add(boutonPret);
        boutonLancer = Theme.bouton("Lancer la partie", Theme.BRUN);
        boutonLancer.setBounds(360, 360, 210, 46);
        boutonLancer.addActionListener(e -> lancer());
        panneauPartie.add(boutonLancer);
        add(panneauPartie);

        message = Theme.texte(" ", Theme.PETIT, Theme.ROUGE);
        message.setBounds(X_BOITE, Y_BOITE + HAUTEUR_BOITE - 40, LARGEUR_BOITE, 24);
        add(message);

        timer = new Timer(PERIODE_MS, e -> rafraichir());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                message.setText(" ");
                pret = false;
                rafraichir();
                timer.start();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                timer.stop();
            }
        });
    }

    // ----------------------------------------------------------- étape 1

    /**
     * Crée une partie : ce joueur en est l'hôte (ordre 1).
     */
    private void creer() {
        String nom = champNom.getText().trim();
        if (nom.isEmpty() || nom.length() > 30) {
            message.setText("Donne un nom de 1 à 30 caractères à la partie.");
            return;
        }
        int idPartie = partieSQL.creer(nom, fenetre.getIdJoueur());
        int idPion = idPartie > 0 ? partieSQL.getIdPion(idPartie, fenetre.getIdJoueur()) : -1;
        entrerDansLaPartie(idPartie, idPion, nom);
    }

    /**
     * Rejoint la partie choisie dans la liste.
     */
    private void rejoindre() {
        int index = listeParties.getSelectedIndex();
        if (index < 0) {
            message.setText("Choisis d'abord une partie dans la liste.");
            return;
        }
        int idPartie = idParties.get(index);
        int idPion = partieSQL.rejoindre(idPartie, fenetre.getIdJoueur());
        if (idPion <= 0) {
            message.setText("Impossible de rejoindre cette partie (elle est peut-être pleine).");
            return;
        }
        String nom = modeleParties.get(index);
        entrerDansLaPartie(idPartie, idPion, nom.substring(0, nom.lastIndexOf(" — ")));
    }

    /**
     * Passe à l'étape 2 si la base a bien répondu.
     */
    private void entrerDansLaPartie(int idPartie, int idPion, String nom) {
        if (idPartie <= 0 || idPion <= 0) {
            message.setText("La base de données n'a pas répondu. Réessaie dans un instant.");
            return;
        }
        fenetre.setIdPartie(idPartie);
        fenetre.setIdPion(idPion);
        titrePartie.setText("Partie « " + nom + " »");
        message.setText(" ");
        pret = false;
        rafraichir();
    }

    // ----------------------------------------------------------- étape 2

    /**
     * Le joueur se déclare prêt (ou plus prêt).
     */
    private void changerPret() {
        pret = !pret;
        pionSQL.setPret(fenetre.getIdPion(), pret);
        rafraichir();
    }

    /**
     * L'hôte lance la partie : tous les postes passent au choix de la recette.
     */
    private void lancer() {
        // On relit les joueurs juste avant : un joueur a pu arriver depuis la dernière lecture.
        joueurs = new ArrayList<>(pionSQL.listerPions(fenetre.getIdPartie()));
        if (!peutLancer()) {
            rafraichir();
            return;
        }
        new MonstreSQL().initialiser(fenetre.getIdPartie());
        partieSQL.setEtat(fenetre.getIdPartie(), "CHOIX_RECETTE");
        rafraichir();
    }

    /** @return vrai si ce joueur est l'hôte, avec au moins 2 joueurs tous prêts */
    private boolean peutLancer() {
        if (!estHote() || joueurs.size() < 2) {
            return false;
        }
        for (Pion joueur : joueurs) {
            if (!joueur.isPret()) {
                return false;
            }
        }
        return true;
    }

    /** @return vrai si le pion de ce PC a l'ordre 1 */
    private boolean estHote() {
        for (Pion joueur : joueurs) {
            if (joueur.getId() == fenetre.getIdPion()) {
                return joueur.getOrdre() == 1;
            }
        }
        return false;
    }

    // ----------------------------------------------------------- lecture de la base

    /**
     * Relit la base (toutes les 0,5 s) et met l'écran à jour.
     */
    private void rafraichir() {
        boolean dansUnePartie = fenetre.getIdPartie() > 0;
        panneauChoix.setVisible(!dansUnePartie);
        panneauPartie.setVisible(dansUnePartie);
        if (dansUnePartie) {
            rafraichirPartie();
        } else {
            rafraichirListe();
        }
        repaint();
    }

    /**
     * Étape 1 : recharge la liste des parties en gardant la partie choisie.
     */
    private void rafraichirListe() {
        Integer choisie = listeParties.getSelectedIndex() >= 0 ? idParties.get(listeParties.getSelectedIndex()) : null;
        List<String[]> parties = partieSQL.listerEnAttente();
        modeleParties.clear();
        idParties.clear();
        for (String[] partie : parties) {
            try {
                idParties.add(Integer.parseInt(partie[0]));
            } catch (NumberFormatException e) {
                continue;
            }
            modeleParties.addElement(partie[1] + " — " + partie[2] + "/" + JOUEURS_MAX + " joueurs");
        }
        if (choisie != null && idParties.contains(choisie)) {
            listeParties.setSelectedIndex(idParties.indexOf(choisie));
        }
    }

    /**
     * Étape 2 : recharge les joueurs, met à jour les boutons, et suit le lancement par l'hôte.
     */
    private void rafraichirPartie() {
        int idPartie = fenetre.getIdPartie();
        String etat = partieSQL.getEtat(idPartie);
        if ("CHOIX_RECETTE".equals(etat) || "EN_COURS".equals(etat)) {
            fenetre.afficherEcran(FenetreDeJeu.RECETTE);
            return;
        }
        joueurs = new ArrayList<>(pionSQL.listerPions(idPartie));
        joueurs.sort(Comparator.comparingInt(Pion::getOrdre));
        for (Pion joueur : joueurs) {
            if (joueur.getId() == fenetre.getIdPion()) {
                pret = joueur.isPret();
            }
        }
        boutonPret.setText(pret ? "Je ne suis plus prêt" : "Je suis prêt");
        boutonLancer.setVisible(estHote());
        boutonLancer.setEnabled(peutLancer());
        if (estHote() && !peutLancer()) {
            message.setText("Il faut au moins 2 joueurs, tous prêts, pour lancer.");
        } else if (!estHote()) {
            message.setText("L'hôte lancera la partie quand tout le monde sera prêt.");
        } else {
            message.setText(" ");
        }
    }

    // ----------------------------------------------------------- dessin

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Theme.peindreFond(g, this);
        Graphics2D g2 = Theme.lisser(g);
        g2.setColor(Color.WHITE);
        g2.fillRoundRect(X_BOITE, Y_BOITE, LARGEUR_BOITE, HAUTEUR_BOITE, 24, 24);
        if (fenetre.getIdPartie() > 0) {
            dessinerJoueurs(g2);
        }
    }

    /**
     * Les 4 places de la partie : couleur, pseudo, hôte, prêt ou pas.
     */
    private void dessinerJoueurs(Graphics2D g2) {
        for (int place = 0; place < JOUEURS_MAX; place++) {
            int x = X_BOITE + 60;
            int y = Y_BOITE + 80 + place * 62;
            g2.setColor(Theme.CREME);
            g2.fillRoundRect(x, y, LARGEUR_BOITE - 120, 52, 16, 16);
            if (place >= joueurs.size()) {
                g2.setColor(Color.GRAY);
                g2.setFont(Theme.NORMAL);
                g2.drawString("Place libre…", x + 60, y + 32);
                continue;
            }
            Pion joueur = joueurs.get(place);
            g2.setColor(Theme.couleurPion(joueur.getCouleur()));
            g2.fillOval(x + 14, y + 12, 28, 28);
            g2.setColor(Theme.TEXTE);
            g2.setFont(Theme.GRAS);
            String nom = joueur.getPseudo() + (joueur.getOrdre() == 1 ? "  (hôte)" : "")
                    + (joueur.getId() == fenetre.getIdPion() ? "  — moi" : "");
            g2.drawString(nom, x + 60, y + 32);
            g2.setColor(joueur.isPret() ? Theme.VERT_CLAIR : Theme.BRUN);
            g2.drawString(joueur.isPret() ? "Prêt" : "Pas prêt", x + LARGEUR_BOITE - 220, y + 32);
        }
    }
}
