/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import moteur.Ingredient;
import moteur.Images;
import moteur.Pion;
import moteur.Recette;
import sql.PartieSQL;
import sql.PionSQL;
import sql.RecetteSQL;

/**
 * Choix de la recette (partie en réseau) : 4 fiches cliquables. Quand tout le monde a choisi,
 * l'hôte passe la partie EN_COURS et tous les postes lancent le jeu.
 */
public final class EcranChoixRecette extends Ecran {

    private static final long PERIODE_MS = 500;
    private static final double FICHE_L = 230;
    private static final double FICHE_H = 290;
    private static final double FICHE_Y = 150;
    private static final double ECART = 28;

    private final PartieSQL partieSQL = new PartieSQL();
    private final PionSQL pionSQL = new PionSQL();
    private List<Recette> recettes = new ArrayList<>();
    private List<Pion> joueurs = new ArrayList<>();
    private final List<Double> levees = new ArrayList<>();
    private int survolee = -1;
    private int choisie = -1;
    private boolean valide;
    private long derniereLecture;
    private final Bouton boutonValider;

    /**
     * @param fenetre la fenêtre du jeu
     */
    public EcranChoixRecette(FenetreDeJeu fenetre) {
        super(fenetre);
        boutonValider = ajouter(new Bouton("Valider ma recette", "check", Theme.VERT, Theme.LARGEUR / 2.0 - 160,
                FICHE_Y + FICHE_H + 32, 320, 56, this::valider));
    }

    @Override
    public void entrer() {
        super.entrer();
        valide = false;
        choisie = -1;
        recettes = new RecetteSQL().listerRecettes();
        levees.clear();
        for (int i = 0; i < recettes.size(); i++) {
            levees.add(0.0);
        }
        if (recettes.isEmpty()) {
            afficherMessage("Les recettes n'ont pas pu être lues dans la base.", Theme.ROUGE);
        }
        rafraichir();
    }

    @Override
    public void miseAJour() {
        super.miseAJour();
        for (int i = 0; i < levees.size(); i++) {
            double vise = i == choisie ? 1 : i == survolee && !valide ? 0.6 : 0;
            levees.set(i, levees.get(i) + (vise - levees.get(i)) * 0.3);
        }
        boutonValider.setActif(!valide && choisie >= 0);
        boutonValider.setTexte(valide ? "On attend les autres…" : "Valider ma recette");
        if (System.currentTimeMillis() - derniereLecture >= PERIODE_MS) {
            rafraichir();
        }
    }

    private void valider() {
        if (choisie < 0 || valide) {
            return;
        }
        pionSQL.setRecette(fenetre.getIdPion(), recettes.get(choisie).getId());
        valide = true;
        rafraichir();
    }

    private void rafraichir() {
        derniereLecture = System.currentTimeMillis();
        int idPartie = fenetre.getIdPartie();
        if ("EN_COURS".equals(partieSQL.getEtat(idPartie))) {
            fenetre.demarrerPartie(idPartie, fenetre.getIdPion());
            return;
        }
        joueurs = new ArrayList<>(pionSQL.listerPions(idPartie));
        joueurs.sort(Comparator.comparingInt(Pion::getOrdre));
        if (estHote() && valide && tousOntChoisi()) {
            partieSQL.setEtat(idPartie, "EN_COURS");
        }
    }

    private boolean estHote() {
        for (Pion joueur : joueurs) {
            if (joueur.getId() == fenetre.getIdPion()) {
                return joueur.getOrdre() == 1;
            }
        }
        return false;
    }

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

    // ================================================================= souris

    private double xFiche(int i) {
        double total = recettes.size() * FICHE_L + Math.max(0, recettes.size() - 1) * ECART;
        return (Theme.LARGEUR - total) / 2 + i * (FICHE_L + ECART);
    }

    private int ficheSous(double x, double y) {
        for (int i = 0; i < recettes.size(); i++) {
            if (x >= xFiche(i) && x <= xFiche(i) + FICHE_L && y >= FICHE_Y - 20 && y <= FICHE_Y + FICHE_H) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void sourisBougee(double x, double y) {
        super.sourisBougee(x, y);
        survolee = ficheSous(x, y);
    }

    @Override
    protected void clicAilleurs(double x, double y, boolean droit) {
        int i = ficheSous(x, y);
        if (i >= 0 && !valide) {
            choisie = i;
            moteur.Son.jouer(moteur.Son.Effet.CLIC);
        }
    }

    // ================================================================= dessin

    @Override
    protected void dessiner(Graphics2D g) {
        Theme.fondMenu(g);
        Theme.texteContour(g, "Choisis ta recette", Theme.LARGEUR / 2.0, 76, Theme.titre(50f), Color.WHITE, Theme.BOIS_FONCE, 10f);
        Theme.texteContour(g, "Tu ramasseras ses 4 ingrédients dans la Ferme.", Theme.LARGEUR / 2.0, 116,
                Theme.gras(19f), Color.WHITE, new Color(60, 40, 20), 5f);
        for (int i = 0; i < recettes.size(); i++) {
            dessinerFiche(g, recettes.get(i), xFiche(i), FICHE_Y - levees.get(i) * 14, i == choisie);
        }
        dessinerJoueurs(g);
    }

    private void dessinerFiche(Graphics2D g, Recette r, double x, double y, boolean choisi) {
        if (choisi) {
            g.setColor(Theme.transparence(Theme.OR, 160));
            g.fill(new RoundRectangle2D.Double(x - 7, y - 7, FICHE_L + 14, FICHE_H + 14, 34, 34));
        }
        Theme.panneau(g, x, y, FICHE_L, FICHE_H, 28, Theme.CREME, choisi ? Theme.OR : Theme.CREME_FONCE);
        g.setColor(Theme.eclaircir(Theme.OR, 0.7));
        g.fill(new Ellipse2D.Double(x + FICHE_L / 2 - 62, y + 18, 124, 124));
        Images.dessinerIcone(g, r.getNomIcone(), x + FICHE_L / 2, y + 80, 100);
        Theme.texteCentre(g, r.getNom(), x + FICHE_L / 2, y + 176, Theme.titre(r.getNom().length() > 12 ? 21f : 26f), Theme.TEXTE);
        List<Ingredient> ingredients = r.getIngredients();
        for (int k = 0; k < ingredients.size(); k++) {
            double ix = x + 36 + k * 53;
            Images.dessinerIcone(g, ingredients.get(k).getNomIcone(), ix, y + 214, 38);
            String nom = ingredients.get(k).getNom().replace("Pomme de terre", "P. de terre");
            Theme.texteCentre(g, nom, ix, y + 250, Theme.texte(11.5f), Theme.TEXTE_DOUX);
        }
        if (choisi) {
            Images.dessinerIcone(g, "check", x + FICHE_L - 22, y + 22, 34);
        }
    }

    private void dessinerJoueurs(Graphics2D g) {
        double l = 230;
        double total = joueurs.size() * l + Math.max(0, joueurs.size() - 1) * 16;
        double x = (Theme.LARGEUR - total) / 2;
        for (Pion joueur : joueurs) {
            Theme.panneau(g, x, 600, l, 62, 20, Theme.transparence(Theme.CREME, 240), null);
            g.setColor(Pion.couleurDe(joueur.getCouleur()));
            g.fill(new Ellipse2D.Double(x + 12, 611, 40, 40));
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(2f));
            g.draw(new Ellipse2D.Double(x + 15, 614, 34, 34));
            boolean pret = joueur.getRecette() != null;
            Images.dessinerIcone(g, pret ? joueur.getRecette().getNomIcone() : "sablier", x + 32, 631, 26);
            Theme.texte(g, joueur.getPseudo(), x + 62, 628, Theme.gras(16f), Theme.TEXTE);
            Theme.texte(g, pret ? "a choisi" : "réfléchit…", x + 62, 650, Theme.texte(13f), pret ? Theme.VERT_FONCE : Theme.TEXTE_DOUX);
            x += l + 16;
        }
    }
}
