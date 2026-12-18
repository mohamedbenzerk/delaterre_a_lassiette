/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import moteur.Images;
import moteur.Pion;
import sql.MonstreSQL;
import sql.PartieSQL;
import sql.PionSQL;

/**
 * Salle d'attente : choisir ou créer une partie, puis attendre que tout le monde soit prêt.
 * L'hôte (le joueur qui a créé la partie) la lance. La base est relue toutes les 0,5 s.
 */
public final class EcranSalleAttente extends Ecran {

    /** Nombre maximum de joueurs. */
    public static final int JOUEURS_MAX = 4;

    private static final long PERIODE_MS = 500;
    private static final double LISTE_X = 110;
    private static final double LISTE_Y = 200;
    private static final double LIGNE_H = 52;
    private static final int LIGNES_MAX = 6;

    private final PartieSQL partieSQL = new PartieSQL();
    private final PionSQL pionSQL = new PionSQL();

    // étape 1 : choisir une partie
    private final List<Integer> idParties = new ArrayList<>();
    private final List<String> nomsParties = new ArrayList<>();
    private final List<String> nbJoueursParties = new ArrayList<>();
    private int choisie = -1;
    private int survolee = -1;
    private final Bouton boutonRejoindre;
    private final ChampTexte champNom;
    private final Bouton boutonCreer;

    // étape 2 : dans la partie
    private List<Pion> joueurs = new ArrayList<>();
    private String nomPartie = "";
    private boolean pret;
    private final Bouton boutonPret;
    private final Bouton boutonLancer;
    private long derniereLecture;

    /**
     * @param fenetre la fenêtre du jeu
     */
    public EcranSalleAttente(FenetreDeJeu fenetre) {
        super(fenetre);
        ajouter(new Bouton("Accueil", null, Theme.BOIS, 20, 20, 150, 44, fenetre::retourAccueil));
        boutonRejoindre = ajouter(new Bouton("Rejoindre", "fleche", Theme.VERT, LISTE_X + 130, 550, 260, 54, this::rejoindre));
        champNom = ajouter(new ChampTexte("Nom de la partie", 30, 740, 290, 430, 54));
        champNom.setTexte("Partie de la ferme");
        champNom.setAction(this::creer);
        boutonCreer = ajouter(new Bouton("Créer la partie", "etoile", Theme.OR, 800, 370, 310, 54, this::creer));
        boutonPret = ajouter(new Bouton("Je suis prêt", "check", Theme.VERT, 380, 560, 250, 56, this::changerPret));
        boutonLancer = ajouter(new Bouton("Lancer la partie", "de", Theme.OR, 650, 560, 250, 56, this::lancer));
    }

    @Override
    public void entrer() {
        super.entrer();
        pret = false;
        choisie = -1;
        rafraichir();
    }

    @Override
    public void miseAJour() {
        super.miseAJour();
        if (System.currentTimeMillis() - derniereLecture >= PERIODE_MS) {
            rafraichir();
        }
        boolean dans = fenetre.getIdPartie() > 0;
        boutonRejoindre.setVisible(!dans);
        champNom.setVisible(!dans);
        boutonCreer.setVisible(!dans);
        boutonRejoindre.setActif(choisie >= 0);
        boutonPret.setVisible(dans);
        boutonLancer.setVisible(dans && estHote());
        boutonLancer.setActif(peutLancer());
        boutonPret.setTexte(pret ? "Pas encore prêt" : "Je suis prêt");
        boutonPret.setCouleur(pret ? Theme.BOIS : Theme.VERT);
        if (!estHote()) {
            boutonPret.placer(515, 560);
        } else {
            boutonPret.placer(380, 560);
        }
    }

    // ================================================================= étape 1

    private void creer() {
        String nom = champNom.getTexte();
        if (nom.isEmpty() || nom.length() > 30) {
            afficherMessage("Donne un nom de 1 à 30 caractères à la partie.", Theme.BOIS);
            return;
        }
        int idPartie = partieSQL.creer(nom, fenetre.getIdJoueur());
        int idPion = idPartie > 0 ? partieSQL.getIdPion(idPartie, fenetre.getIdJoueur()) : -1;
        entrer(idPartie, idPion, nom);
    }

    private void rejoindre() {
        if (choisie < 0 || choisie >= idParties.size()) {
            afficherMessage("Choisis d'abord une partie dans la liste.", Theme.BOIS);
            return;
        }
        int idPartie = idParties.get(choisie);
        int idPion = partieSQL.rejoindre(idPartie, fenetre.getIdJoueur());
        if (idPion <= 0) {
            afficherMessage("Impossible de rejoindre cette partie (elle est peut-être pleine).", Theme.ROUGE);
            return;
        }
        entrer(idPartie, idPion, nomsParties.get(choisie));
    }

    private void entrer(int idPartie, int idPion, String nom) {
        if (idPartie <= 0 || idPion <= 0) {
            afficherMessage("La base de données n'a pas répondu. Réessaie dans un instant.", Theme.ROUGE);
            return;
        }
        fenetre.setIdPartie(idPartie);
        fenetre.setIdPion(idPion);
        nomPartie = nom;
        pret = false;
        donnerFocus(null);
        rafraichir();
    }

    // ================================================================= étape 2

    private void changerPret() {
        pret = !pret;
        pionSQL.setPret(fenetre.getIdPion(), pret);
        rafraichir();
    }

    private void lancer() {
        // On relit les joueurs juste avant : quelqu'un a pu arriver depuis la dernière lecture.
        joueurs = new ArrayList<>(pionSQL.listerPions(fenetre.getIdPartie()));
        if (!peutLancer()) {
            afficherMessage("Il faut au moins 2 joueurs, tous prêts.", Theme.BOIS);
            return;
        }
        new MonstreSQL().initialiser(fenetre.getIdPartie());
        partieSQL.setEtat(fenetre.getIdPartie(), "CHOIX_RECETTE");
        rafraichir();
    }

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

    private boolean estHote() {
        for (Pion joueur : joueurs) {
            if (joueur.getId() == fenetre.getIdPion()) {
                return joueur.getOrdre() == 1;
            }
        }
        return false;
    }

    // ================================================================= lecture de la base

    private void rafraichir() {
        derniereLecture = System.currentTimeMillis();
        if (fenetre.getIdPartie() > 0) {
            String etat = partieSQL.getEtat(fenetre.getIdPartie());
            if ("CHOIX_RECETTE".equals(etat) || "EN_COURS".equals(etat)) {
                fenetre.allerChoixRecette();
                return;
            }
            joueurs = new ArrayList<>(pionSQL.listerPions(fenetre.getIdPartie()));
            joueurs.sort(Comparator.comparingInt(Pion::getOrdre));
            for (Pion joueur : joueurs) {
                if (joueur.getId() == fenetre.getIdPion()) {
                    pret = joueur.isPret();
                }
            }
        } else {
            Integer ancienne = choisie >= 0 && choisie < idParties.size() ? idParties.get(choisie) : null;
            idParties.clear();
            nomsParties.clear();
            nbJoueursParties.clear();
            for (String[] partie : partieSQL.listerEnAttente()) {
                try {
                    idParties.add(Integer.parseInt(partie[0]));
                    nomsParties.add(partie[1]);
                    nbJoueursParties.add(partie[2]);
                } catch (NumberFormatException e) {
                    // ligne illisible : ignorée
                }
            }
            choisie = ancienne == null ? -1 : idParties.indexOf(ancienne);
        }
    }

    // ================================================================= souris

    @Override
    public void sourisBougee(double x, double y) {
        super.sourisBougee(x, y);
        survolee = ligneSous(x, y);
    }

    @Override
    protected void clicAilleurs(double x, double y, boolean droit) {
        int ligne = ligneSous(x, y);
        if (ligne >= 0) {
            choisie = ligne;
        }
    }

    private int ligneSous(double x, double y) {
        if (fenetre.getIdPartie() > 0 || x < LISTE_X + 20 || x > LISTE_X + 500) {
            return -1;
        }
        int ligne = (int) ((y - LISTE_Y) / LIGNE_H);
        return y >= LISTE_Y && ligne < Math.min(LIGNES_MAX, idParties.size()) ? ligne : -1;
    }

    @Override
    protected void toucheEnfoncee(int code) {
        if (code == KeyEvent.VK_ESCAPE) {
            fenetre.retourAccueil();
        }
    }

    // ================================================================= dessin

    @Override
    protected void dessiner(Graphics2D g) {
        Theme.fondMenu(g);
        Theme.texteContour(g, "Salle d'attente", Theme.LARGEUR / 2.0, 70, Theme.titre(48f), Color.WHITE, Theme.BOIS_FONCE, 10f);
        if (fenetre.getIdPartie() > 0) {
            dessinerPartie(g);
        } else {
            dessinerChoix(g);
        }
    }

    private void dessinerChoix(Graphics2D g) {
        Theme.panneau(g, LISTE_X - 20, 110, 560, 520, 28, Theme.CREME, Theme.CREME_FONCE);
        Theme.texte(g, "Rejoindre une partie", LISTE_X + 10, 160, Theme.titre(26f), Theme.TEXTE);
        if (idParties.isEmpty()) {
            Images.dessinerIcone(g, "sablier", LISTE_X + 260, 330, 70);
            Theme.texteCentre(g, "Aucune partie en attente pour l'instant.", LISTE_X + 260, 400, Theme.texte(16f), Theme.TEXTE_DOUX);
            Theme.texteCentre(g, "Crée-en une à droite !", LISTE_X + 260, 424, Theme.texte(16f), Theme.TEXTE_DOUX);
        }
        for (int i = 0; i < Math.min(LIGNES_MAX, idParties.size()); i++) {
            double y = LISTE_Y + i * LIGNE_H;
            boolean sel = i == choisie;
            g.setColor(sel ? Theme.eclaircir(Theme.OR, 0.55) : i == survolee ? Theme.CREME_FONCE : Theme.transparence(Theme.CREME_FONCE, 120));
            g.fill(new RoundRectangle2D.Double(LISTE_X + 10, y, 500, LIGNE_H - 8, 14, 14));
            if (sel) {
                g.setStroke(new BasicStroke(2.5f));
                g.setColor(Theme.OR);
                g.draw(new RoundRectangle2D.Double(LISTE_X + 10, y, 500, LIGNE_H - 8, 14, 14));
            }
            Images.dessinerIcone(g, "grange", LISTE_X + 36, y + 22, 26);
            Theme.texte(g, nomsParties.get(i), LISTE_X + 60, y + 29, Theme.gras(17f), Theme.TEXTE);
            Theme.texte(g, nbJoueursParties.get(i) + "/" + JOUEURS_MAX + " joueurs", LISTE_X + 390, y + 29,
                    Theme.texte(15f), Theme.TEXTE_DOUX);
        }
        Theme.panneau(g, 710, 110, 490, 340, 28, Theme.CREME, Theme.CREME_FONCE);
        Theme.texte(g, "Créer une partie", 740, 160, Theme.titre(26f), Theme.TEXTE);
        Theme.texte(g, "Tu seras l'hôte : tu la lanceras quand tout", 740, 210, Theme.texte(15f), Theme.TEXTE_DOUX);
        Theme.texte(g, "le monde sera prêt (2 à 4 joueurs).", 740, 232, Theme.texte(15f), Theme.TEXTE_DOUX);
        String pseudo = fenetre.getPseudo();
        if (!pseudo.isEmpty()) {
            Theme.panneau(g, 710, 470, 490, 70, 24, Theme.transparence(Theme.CREME, 235), null);
            Images.dessinerIcone(g, "fermier", 750, 505, 40);
            Theme.texte(g, "Connecté : " + pseudo, 780, 512, Theme.gras(17f), Theme.TEXTE);
        }
    }

    private void dessinerPartie(Graphics2D g) {
        Theme.panneau(g, 290, 110, 700, 520, 28, Theme.CREME, Theme.CREME_FONCE);
        Theme.texteCentre(g, "Partie « " + nomPartie + " »", Theme.LARGEUR / 2.0, 160, Theme.titre(28f), Theme.TEXTE);
        for (int place = 0; place < JOUEURS_MAX; place++) {
            double x = 340;
            double y = 190 + place * 82;
            g.setColor(Theme.transparence(Theme.CREME_FONCE, place < joueurs.size() ? 200 : 90));
            g.fill(new RoundRectangle2D.Double(x, y, 600, 70, 20, 20));
            if (place >= joueurs.size()) {
                Theme.texte(g, "Place libre…", x + 80, y + 43, Theme.texte(17f), Theme.GRIS);
                continue;
            }
            Pion joueur = joueurs.get(place);
            Color couleur = Pion.couleurDe(joueur.getCouleur());
            g.setColor(couleur);
            g.fill(new Ellipse2D.Double(x + 14, y + 9, 52, 52));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new Ellipse2D.Double(x + 17, y + 12, 46, 46));
            Images.dessinerIcone(g, "fermier", x + 40, y + 34, 36);
            String nom = joueur.getPseudo() + (joueur.getId() == fenetre.getIdPion() ? "  (toi)" : "");
            Theme.texte(g, nom, x + 82, y + 34, Theme.gras(19f), Theme.TEXTE);
            Theme.texte(g, joueur.getOrdre() == 1 ? "Hôte de la partie" : "Joueur " + joueur.getOrdre(), x + 82, y + 56,
                    Theme.texte(14f), Theme.TEXTE_DOUX);
            Images.dessinerIcone(g, joueur.isPret() ? "check" : "sablier", x + 520, y + 35, 30);
            Theme.texte(g, joueur.isPret() ? "Prêt" : "…", x + 542, y + 42, Theme.gras(16f),
                    joueur.isPret() ? Theme.VERT_FONCE : Theme.TEXTE_DOUX);
        }
        String aide = estHote()
                ? (peutLancer() ? "Tout le monde est prêt : lance la partie !" : "Il faut au moins 2 joueurs, tous prêts.")
                : "L'hôte lancera la partie quand tout le monde sera prêt.";
        Theme.texteCentre(g, aide, Theme.LARGEUR / 2.0, 545, Theme.texte(16f), Theme.TEXTE_DOUX);
    }
}
