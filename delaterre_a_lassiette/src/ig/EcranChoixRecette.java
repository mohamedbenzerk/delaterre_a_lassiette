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
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.Timer;
import moteur.Images;
import moteur.Ingredient;
import moteur.Pion;
import moteur.Recette;
import sql.PartieSQL;
import sql.PionSQL;
import sql.RecetteSQL;

/**
 * Choix de la recette parmi les 4 fiches (PionSQL.setRecette).
 * <p>
 * Quand tous les joueurs ont choisi, l'hôte passe la partie à l'état EN_COURS
 * et tous les postes lancent le jeu.
 */
public final class EcranChoixRecette extends JPanel {

    private static final int PERIODE_MS = 500;
    private static final int LARGEUR_FICHE = 140;
    private static final int HAUTEUR_FICHE = 190;
    private static final int ECART = 30;
    private static final int Y_FICHES = 130;
    private static final int Y_JOUEURS = 470;

    private final FenetreDeJeu fenetre;
    private final transient PartieSQL partieSQL;
    private final transient PionSQL pionSQL;
    private final Timer timer;
    private final JPanel panneauFiches;
    private final JButton boutonValider;
    private final JLabel message;
    private final List<JToggleButton> fiches;
    private transient List<Recette> recettes;
    private transient List<Pion> joueurs;
    private boolean valide;

    /**
     * Crée l'écran.
     *
     * @param fenetre fenêtre principale (changement d'écran, identifiants de session)
     */
    public EcranChoixRecette(FenetreDeJeu fenetre) {
        this.fenetre = fenetre;
        this.partieSQL = new PartieSQL();
        this.pionSQL = new PionSQL();
        this.fiches = new ArrayList<>();
        this.recettes = new ArrayList<>();
        this.joueurs = new ArrayList<>();
        setLayout(null);

        JLabel titre = Theme.texte("Choisis ta recette", Theme.TITRE, Theme.VERT);
        titre.setBounds(0, 40, Theme.LARGEUR, 50);
        add(titre);
        JLabel aide = Theme.texte("Tu devras récolter ses 4 ingrédients dans la Ferme.", Theme.NORMAL, Theme.TEXTE);
        aide.setBounds(0, 90, Theme.LARGEUR, 24);
        add(aide);

        panneauFiches = new JPanel(null);
        panneauFiches.setOpaque(false);
        panneauFiches.setBounds(0, Y_FICHES, Theme.LARGEUR, HAUTEUR_FICHE + 20);
        add(panneauFiches);

        boutonValider = Theme.bouton("Valider ma recette", Theme.VERT);
        boutonValider.setBounds((Theme.LARGEUR - 260) / 2, Y_FICHES + HAUTEUR_FICHE + 40, 260, 46);
        boutonValider.addActionListener(e -> valider());
        add(boutonValider);

        message = Theme.texte(" ", Theme.GRAS, Theme.BRUN);
        message.setBounds(0, Y_FICHES + HAUTEUR_FICHE + 95, Theme.LARGEUR, 24);
        add(message);

        timer = new Timer(PERIODE_MS, e -> rafraichir());
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                preparer();
                timer.start();
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                timer.stop();
            }
        });
    }

    /**
     * Charge les 4 recettes de la base et crée une fiche cliquable pour chacune.
     */
    private void preparer() {
        valide = false;
        message.setText(" ");
        panneauFiches.removeAll();
        fiches.clear();
        recettes = new RecetteSQL().listerRecettes();
        ButtonGroup groupe = new ButtonGroup();
        int largeurTotale = recettes.size() * LARGEUR_FICHE + Math.max(0, recettes.size() - 1) * ECART;
        int x = (Theme.LARGEUR - largeurTotale) / 2;
        for (Recette recette : recettes) {
            JToggleButton fiche = creerFiche(recette);
            fiche.setBounds(x, 10, LARGEUR_FICHE, HAUTEUR_FICHE);
            groupe.add(fiche);
            fiches.add(fiche);
            panneauFiches.add(fiche);
            x += LARGEUR_FICHE + ECART;
        }
        boutonValider.setEnabled(!recettes.isEmpty());
        if (recettes.isEmpty()) {
            message.setText("Les recettes n'ont pas pu être lues dans la base.");
        }
        panneauFiches.revalidate();
        repaint();
    }

    /**
     * Crée la fiche d'une recette : son image, entourée en or quand elle est choisie.
     *
     * @param recette la recette
     * @return le bouton à deux états
     */
    private JToggleButton creerFiche(Recette recette) {
        BufferedImage image = Images.charger(cheminImage(recette));
        JToggleButton fiche = image != null ? new JToggleButton(new ImageIcon(image)) : new JToggleButton(recette.getNom());
        fiche.setToolTipText(texteIngredients(recette));
        fiche.setContentAreaFilled(false);
        fiche.setFocusPainted(false);
        fiche.setBorder(BorderFactory.createLineBorder(Theme.CREME, 4));
        fiche.addItemListener(e -> fiche.setBorder(BorderFactory.createLineBorder(
                fiche.isSelected() ? Theme.OR : Theme.CREME, 4)));
        return fiche;
    }

    /**
     * @param recette la recette
     * @return chemin de la fiche, par exemple "resources/recettes/recette_tajine.png"
     */
    private static String cheminImage(Recette recette) {
        String code = Ingredient.versCode(recette.getNom());
        String fichier = code.startsWith("POULET") ? "poulet_legumes" : code.toLowerCase(Locale.ROOT);
        return "resources/recettes/recette_" + fichier + ".png";
    }

    /** @return la liste des ingrédients, par exemple "Agneau, Carotte, Pomme de terre, Oignon" */
    private static String texteIngredients(Recette recette) {
        List<String> noms = new ArrayList<>();
        for (Ingredient ingredient : recette.getIngredients()) {
            noms.add(ingredient.getNom());
        }
        return String.join(", ", noms);
    }

    /**
     * Enregistre la recette choisie, puis attend les autres joueurs.
     */
    private void valider() {
        for (int i = 0; i < fiches.size(); i++) {
            if (fiches.get(i).isSelected()) {
                pionSQL.setRecette(fenetre.getIdPion(), recettes.get(i).getId());
                valide = true;
                for (JToggleButton fiche : fiches) {
                    fiche.setEnabled(fiche.isSelected());
                }
                boutonValider.setEnabled(false);
                message.setText("Recette « " + recettes.get(i).getNom() + " » choisie. On attend les autres joueurs…");
                rafraichir();
                return;
            }
        }
        message.setText("Clique d'abord sur une fiche.");
    }

    /**
     * Relit la base (toutes les 0,5 s). L'hôte démarre la partie quand tout le monde a choisi ;
     * chaque poste lance le jeu dès que la partie est EN_COURS.
     */
    private void rafraichir() {
        int idPartie = fenetre.getIdPartie();
        if ("EN_COURS".equals(partieSQL.getEtat(idPartie))) {
            timer.stop();
            fenetre.demarrerPartie(idPartie, fenetre.getIdPion());
            return;
        }
        joueurs = new ArrayList<>(pionSQL.listerPions(idPartie));
        joueurs.sort(Comparator.comparingInt(Pion::getOrdre));
        if (estHote() && valide && tousOntChoisi()) {
            partieSQL.setEtat(idPartie, "EN_COURS");
        }
        repaint();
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

    /** @return vrai si chaque joueur de la partie a une recette */
    private boolean tousOntChoisi() {
        if (joueurs.isEmpty()) {
            return false;
        }
        for (Pion joueur : joueurs) {
            if (joueur.getRecette() == null) {
                return false;
            }
        }
        return true;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Theme.peindreFond(g, this);
        Graphics2D g2 = Theme.lisser(g);
        int largeur = joueurs.size() * 230;
        int x = (Theme.LARGEUR - largeur) / 2;
        for (Pion joueur : joueurs) {
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(x, Y_JOUEURS, 220, 60, 16, 16);
            g2.setColor(Theme.couleurPion(joueur.getCouleur()));
            g2.fillOval(x + 12, Y_JOUEURS + 16, 28, 28);
            g2.setColor(Theme.TEXTE);
            g2.setFont(Theme.GRAS);
            g2.drawString(joueur.getPseudo(), x + 52, Y_JOUEURS + 26);
            g2.setFont(Theme.PETIT);
            boolean choisi = joueur.getRecette() != null;
            g2.setColor(choisi ? Theme.VERT_CLAIR : Color.GRAY);
            g2.drawString(choisi ? "a choisi sa recette" : "réfléchit…", x + 52, Y_JOUEURS + 46);
            x += 230;
        }
    }
}
