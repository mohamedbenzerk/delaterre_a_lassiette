/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package ig;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.Stroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import moteur.Carte;
import moteur.Images;
import moteur.Ingredient;
import moteur.Jeu;
import moteur.Pion;
import moteur.Recette;
import moteur.Zone;

/**
 * Panneau du joueur, à droite du plateau (320 x 640) : joueur dont c'est le tour,
 * recette et ingrédients, 3 cartes cliquables, choix de l'adversaire, journal.
 * <p>
 * Utilisation : clic sur une carte. Si la carte vise un adversaire, ses boutons
 * apparaissent sous les cartes ; clic sur l'adversaire pour jouer (clic droit = annuler).
 */
public final class PanneauHUD extends JPanel implements MouseListener {

    private static final int LARGEUR = 320;
    private static final int HAUTEUR = 640;
    private static final int MARGE = 10;
    private static final int LARGEUR_CARTE = 100;
    private static final int HAUTEUR_CARTE = 140;
    private static final int ECART_CARTES = 5;
    private static final int Y_CARTES = 228;
    private static final int Y_CIBLES = 392;
    private static final int HAUTEUR_CIBLE = 24;
    private static final int Y_JOURNAL = 486;
    private static final int HAUTEUR_LIGNE_JOURNAL = 15;
    private static final int TAILLE_ICONE = 36;
    private static final int LARGEUR_INGREDIENT = 75;

    private static final Color FOND = Theme.CREME;
    private static final Color GRIS = new Color(120, 110, 100);
    private static final Color VOILE_CARTE = new Color(255, 255, 255, 140);
    private static final BasicStroke TRAIT_SELECTION = new BasicStroke(3f);
    private static final BasicStroke TRAIT_COCHE = new BasicStroke(2.5f);
    private static final Font MINUSCULE = new Font(Font.SANS_SERIF, Font.PLAIN, 10);
    private static final AlphaComposite TRANSPARENT = AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.3f);

    private transient Jeu jeu;
    private transient Carte carteChoisie;
    private int carteSurvolee = -1;

    /**
     * Crée le panneau du joueur.
     */
    public PanneauHUD() {
        setPreferredSize(new Dimension(LARGEUR, HAUTEUR));
        setBackground(FOND);
        setFocusable(false);
        addMouseListener(this);
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int survol = carteSous(e.getX(), e.getY());
                if (survol != carteSurvolee) {
                    carteSurvolee = survol;
                    repaint();
                }
            }
        });
    }

    /** @param jeu la partie à afficher (null : rien à afficher) */
    public void setJeu(Jeu jeu) {
        this.jeu = jeu;
        this.carteChoisie = null;
        this.carteSurvolee = -1;
    }

    // ----------------------------------------------------------- dessin

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        if (jeu == null) {
            return;
        }
        Graphics2D g2 = Theme.lisser(g.create());
        Pion joueur = jeu.getPionLocal();
        if (carteChoisie != null && (!jeu.estMonTour() || joueur == null || !joueur.getMain().contains(carteChoisie))) {
            carteChoisie = null;
        }
        dessinerEnTete(g2);
        if (joueur != null) {
            dessinerJoueur(g2, joueur);
            dessinerCartes(g2, joueur);
        }
        dessinerConsigne(g2);
        dessinerJournal(g2);
        g2.dispose();
    }

    /**
     * En-tête vert : numéro du tour, message principal, joueur dont c'est le tour.
     */
    private void dessinerEnTete(Graphics2D g2) {
        g2.setColor(Theme.VERT);
        g2.fillRect(0, 0, LARGEUR, 86);
        g2.setColor(Color.WHITE);
        g2.setFont(Theme.PETIT);
        String tour = "Tour " + jeu.getNumTour();
        g2.drawString(tour, LARGEUR - MARGE - g2.getFontMetrics().stringWidth(tour), 20);
        g2.setFont(Theme.SOUS_TITRE);
        g2.drawString(messagePrincipal(), MARGE, 44);

        Pion courant = jeu.getPionCourant();
        if (courant != null && !jeu.estTourDuMonstre()) {
            g2.setColor(Theme.couleurPion(courant.getCouleur()));
            g2.fillOval(MARGE, 58, 16, 16);
            g2.setColor(Color.WHITE);
            g2.drawOval(MARGE, 58, 16, 16);
            g2.setFont(Theme.NORMAL);
            g2.drawString("Au tour de " + courant.getPseudo(), MARGE + 24, 72);
        }
    }

    /** @return le message principal de l'en-tête */
    private String messagePrincipal() {
        if (jeu.estTermine()) {
            return "Partie terminée !";
        }
        if (jeu.estTourDuMonstre()) {
            return "Tour du Sanglier…";
        }
        if (jeu.estMonTour()) {
            return "À toi de jouer !";
        }
        if (jeu.animationEnCours()) {
            return "…";
        }
        return "Attends ton tour…";
    }

    /**
     * Recette du joueur, ingrédients récoltés (cochés) et état du pion.
     */
    private void dessinerJoueur(Graphics2D g2, Pion joueur) {
        g2.setColor(Theme.TEXTE);
        g2.setFont(Theme.GRAS);
        String titre = jeu.getIdPartie() == 0 ? joueur.getPseudo() : "Moi : " + joueur.getPseudo();
        g2.drawString(titre, MARGE, 110);
        g2.setColor(Theme.couleurPion(joueur.getCouleur()));
        g2.fillRect(MARGE, 116, LARGEUR - 2 * MARGE, 3);

        Recette recette = joueur.getRecette();
        g2.setColor(Theme.TEXTE);
        g2.setFont(Theme.NORMAL);
        if (recette == null) {
            g2.drawString("Pas encore de recette", MARGE, 140);
            return;
        }
        g2.drawString("Recette : " + recette.getNom() + "  (" + joueur.getInventaire().size() + "/"
                + recette.getIngredients().size() + ")", MARGE, 140);
        List<Ingredient> ingredients = recette.getIngredients();
        g2.setFont(MINUSCULE);
        FontMetrics mesure = g2.getFontMetrics();
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            int case0 = MARGE + i * LARGEUR_INGREDIENT;
            int x = case0 + (LARGEUR_INGREDIENT - TAILLE_ICONE) / 2;
            boolean recolte = joueur.getInventaire().contains(ingredient);
            BufferedImage icone = Images.charger(ingredient.getCheminIcone());
            Composite ancien = g2.getComposite();
            if (!recolte) {
                g2.setComposite(TRANSPARENT);
            }
            if (icone != null) {
                g2.drawImage(icone, x, 150, TAILLE_ICONE, TAILLE_ICONE, null);
            }
            g2.setComposite(ancien);
            if (recolte) {
                dessinerCoche(g2, x + 26, 146);
            }
            g2.setColor(recolte ? Theme.TEXTE : GRIS);
            String nom = ingredient.getNom();
            g2.drawString(nom, case0 + (LARGEUR_INGREDIENT - mesure.stringWidth(nom)) / 2, 200);
        }
        g2.setFont(Theme.PETIT);
        g2.setColor(GRIS);
        g2.drawString(texteEtat(joueur), MARGE, 218);
    }

    /**
     * Petite coche verte dans un rond (ingrédient récolté).
     */
    private static void dessinerCoche(Graphics2D g2, int x, int y) {
        g2.setColor(Theme.VERT_CLAIR);
        g2.fillOval(x, y, 16, 16);
        Stroke ancien = g2.getStroke();
        g2.setStroke(TRAIT_COCHE);
        g2.setColor(Color.WHITE);
        g2.drawPolyline(new int[]{x + 4, x + 7, x + 12}, new int[]{y + 8, y + 11, y + 5}, 3);
        g2.setStroke(ancien);
    }

    /** @return position et protections du pion, par exemple "Ferme, case 5 · Bouclier" */
    private String texteEtat(Pion joueur) {
        if (joueur.estFini()) {
            return "Plat terminé : " + Theme.texteRang(joueur.getRang()) + " !";
        }
        String zone = joueur.getZone() == Zone.FERME ? "Ferme" : joueur.getZone() == Zone.ROUTE ? "Route" : "Cuisine";
        StringBuilder texte = new StringBuilder(zone + ", case " + joueur.getIndexCase());
        if (joueur.isProtegeCarte()) {
            texte.append(" · Bouclier");
        }
        if (joueur.getToursEpouvantail() > 0) {
            texte.append(" · Épouvantail (").append(joueur.getToursEpouvantail()).append(")");
        }
        if (joueur.getToursBloques() > 0) {
            texte.append(" · En panne");
        }
        return texte.toString();
    }

    /**
     * Les cartes en main : la carte survolée monte un peu, la carte choisie est entourée.
     */
    private void dessinerCartes(Graphics2D g2, Pion joueur) {
        List<Carte> main = joueur.getMain();
        boolean monTour = jeu.estMonTour();
        for (int i = 0; i < main.size(); i++) {
            Carte carte = main.get(i);
            Rectangle r = rectangleCarte(i);
            int y = r.y - (monTour && i == carteSurvolee ? 6 : 0);
            BufferedImage image = carte.getImage();
            if (image != null) {
                g2.drawImage(image, r.x, y, r.width, r.height, null);
            } else {
                g2.setColor(Theme.CREME_FONCE);
                g2.fillRoundRect(r.x, y, r.width, r.height, 12, 12);
                g2.setColor(Theme.TEXTE);
                g2.drawString(carte.getNom(), r.x + 8, y + 70);
            }
            if (!monTour) {
                g2.setColor(VOILE_CARTE);
                g2.fillRoundRect(r.x, y, r.width, r.height, 12, 12);
            }
            if (carte == carteChoisie) {
                Stroke ancien = g2.getStroke();
                g2.setStroke(TRAIT_SELECTION);
                g2.setColor(Theme.OR);
                g2.drawRoundRect(r.x - 2, y - 2, r.width + 3, r.height + 3, 14, 14);
                g2.setStroke(ancien);
            }
        }
    }

    /**
     * Sous les cartes : la consigne, ou les boutons des adversaires à viser.
     */
    private void dessinerConsigne(Graphics2D g2) {
        g2.setColor(Theme.TEXTE);
        if (carteChoisie == null) {
            g2.setFont(Theme.NORMAL);
            if (jeu.estMonTour()) {
                g2.drawString("Clique sur une carte pour la jouer.", MARGE, Y_CIBLES);
            }
            return;
        }
        g2.setFont(Theme.PETIT);
        g2.drawString("Choisis un adversaire (clic droit : annuler)", MARGE, Y_CIBLES - 6);
        g2.setFont(Theme.NORMAL);
        List<Pion> cibles = jeu.getCiblesPossibles();
        for (int i = 0; i < cibles.size(); i++) {
            Rectangle r = rectangleCible(i);
            Pion cible = cibles.get(i);
            g2.setColor(Theme.CREME_FONCE);
            g2.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
            g2.setColor(Theme.couleurPion(cible.getCouleur()));
            g2.fillOval(r.x + 6, r.y + 5, 14, 14);
            g2.setColor(Theme.TEXTE);
            g2.drawString(cible.getPseudo(), r.x + 28, r.y + 17);
        }
    }

    /**
     * Le journal : les derniers messages, coupés à la largeur du panneau.
     */
    private void dessinerJournal(Graphics2D g2) {
        g2.setColor(Theme.BRUN);
        g2.fillRect(0, Y_JOURNAL, LARGEUR, 22);
        g2.setColor(Color.WHITE);
        g2.setFont(Theme.GRAS);
        g2.drawString("Journal", MARGE, Y_JOURNAL + 16);

        g2.setFont(Theme.PETIT);
        FontMetrics mesure = g2.getFontMetrics();
        int nbLignes = (HAUTEUR - Y_JOURNAL - 30) / HAUTEUR_LIGNE_JOURNAL;
        List<String> lignes = dernieresLignes(jeu.getJournal(), mesure, LARGEUR - 2 * MARGE, nbLignes);
        for (int i = 0; i < lignes.size(); i++) {
            boolean derniere = i == lignes.size() - 1;
            g2.setColor(derniere ? Theme.TEXTE : GRIS);
            g2.drawString(lignes.get(i), MARGE, Y_JOURNAL + 40 + i * HAUTEUR_LIGNE_JOURNAL);
        }
    }

    /**
     * Coupe les derniers messages en lignes qui tiennent dans la largeur.
     *
     * @param messages tous les messages (le plus récent à la fin)
     * @param mesure mesure de la police
     * @param largeur largeur disponible en pixels
     * @param nbLignes nombre de lignes à afficher
     * @return les lignes à afficher, de la plus ancienne à la plus récente
     */
    private static List<String> dernieresLignes(List<String> messages, FontMetrics mesure, int largeur, int nbLignes) {
        List<String> resultat = new ArrayList<>();
        for (int m = messages.size() - 1; m >= 0 && resultat.size() < nbLignes; m--) {
            List<String> coupees = couper(messages.get(m), mesure, largeur);
            for (int i = coupees.size() - 1; i >= 0 && resultat.size() < nbLignes; i--) {
                resultat.add(coupees.get(i));
            }
        }
        Collections.reverse(resultat);
        return resultat;
    }

    /**
     * Coupe un message en lignes, entre les mots.
     *
     * @return les lignes du message
     */
    private static List<String> couper(String message, FontMetrics mesure, int largeur) {
        List<String> lignes = new ArrayList<>();
        StringBuilder ligne = new StringBuilder();
        for (String mot : message.split(" ")) {
            String essai = ligne.length() == 0 ? mot : ligne + " " + mot;
            if (mesure.stringWidth(essai) > largeur && ligne.length() > 0) {
                lignes.add(ligne.toString());
                ligne = new StringBuilder(mot);
            } else {
                ligne = new StringBuilder(essai);
            }
        }
        if (ligne.length() > 0) {
            lignes.add(ligne.toString());
        }
        return lignes;
    }

    // ----------------------------------------------------------- zones cliquables

    /** @return rectangle de la carte n° index */
    private static Rectangle rectangleCarte(int index) {
        int x = (LARGEUR - 3 * LARGEUR_CARTE - 2 * ECART_CARTES) / 2 + index * (LARGEUR_CARTE + ECART_CARTES);
        return new Rectangle(x, Y_CARTES, LARGEUR_CARTE, HAUTEUR_CARTE);
    }

    /** @return rectangle du bouton de l'adversaire n° index */
    private static Rectangle rectangleCible(int index) {
        return new Rectangle(MARGE, Y_CIBLES + index * (HAUTEUR_CIBLE + 4), LARGEUR - 2 * MARGE, HAUTEUR_CIBLE);
    }

    /**
     * @return index de la carte sous la souris, ou -1
     */
    private int carteSous(int x, int y) {
        if (jeu == null || jeu.getPionLocal() == null) {
            return -1;
        }
        int nbCartes = jeu.getPionLocal().getMain().size();
        for (int i = 0; i < nbCartes; i++) {
            Rectangle r = rectangleCarte(i);
            r.y -= 6;
            r.height += 6;
            if (r.contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * @return index de l'adversaire sous la souris, ou -1
     */
    private int cibleSous(int x, int y) {
        List<Pion> cibles = jeu.getCiblesPossibles();
        for (int i = 0; i < cibles.size(); i++) {
            if (rectangleCible(i).contains(x, y)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Joue la carte (avec la cible choisie, ou sans cible) et efface le choix.
     */
    private void jouer(Carte carte, Pion cible) {
        jeu.jouerCarte(carte, cible);
        carteChoisie = null;
        repaint();
    }

    // ----------------------------------------------------------- souris

    /**
     * Clic gauche sur une carte : la joue, ou la choisit si elle vise un adversaire.
     * Clic gauche sur un adversaire : joue la carte choisie. Clic droit : annule.
     *
     * @param e le clic
     */
    @Override
    public void mousePressed(MouseEvent e) {
        if (jeu == null || !jeu.estMonTour()) {
            return;
        }
        if (SwingUtilities.isRightMouseButton(e)) {
            carteChoisie = null;
            repaint();
            return;
        }
        if (!SwingUtilities.isLeftMouseButton(e)) {
            return;
        }
        if (carteChoisie != null) {
            int indexCible = cibleSous(e.getX(), e.getY());
            if (indexCible >= 0) {
                jouer(carteChoisie, jeu.getCiblesPossibles().get(indexCible));
                return;
            }
        }
        int indexCarte = carteSous(e.getX(), e.getY());
        if (indexCarte < 0) {
            return;
        }
        Carte carte = jeu.getPionLocal().getMain().get(indexCarte);
        if (carte.necessiteCible() && !jeu.getCiblesPossibles().isEmpty()) {
            carteChoisie = carte == carteChoisie ? null : carte;
            repaint();
        } else {
            jouer(carte, null);
        }
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        // Tout est fait dans mousePressed (plus fiable si la souris bouge pendant le clic).
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        // Rien à faire.
    }

    @Override
    public void mouseEntered(MouseEvent e) {
        // Rien à faire.
    }

    @Override
    public void mouseExited(MouseEvent e) {
        if (carteSurvolee != -1) {
            carteSurvolee = -1;
            repaint();
        }
    }
}
