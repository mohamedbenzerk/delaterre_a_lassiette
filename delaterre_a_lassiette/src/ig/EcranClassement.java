/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import moteur.Easing;
import moteur.Effets;
import moteur.Images;
import moteur.Jeu;
import moteur.Pion;
import moteur.Son;
import sql.JoueurSQL;

/**
 * Fin de partie : podium, scores et confettis. En réseau, le résultat du joueur est
 * enregistré une seule fois dans la table JOUEUR (parties jouées, victoires).
 */
public final class EcranClassement extends Ecran {

    private static final Color[] MEDAILLES = {new Color(242, 182, 50), new Color(176, 186, 196), new Color(205, 127, 70)};
    private static final double[] HAUTEURS = {190, 140, 105};
    private static final double[] PLACES_X = {640, 430, 850};

    private Jeu jeu;
    private Jeu dernierEnregistre;
    private List<Pion> classement = new ArrayList<>();
    private final Effets confettis = new Effets();
    private long debut;
    private final Bouton boutonRejouer;
    private final Bouton boutonAccueil;
    private final Bouton boutonQuitter;

    /**
     * @param fenetre la fenêtre du jeu
     */
    public EcranClassement(FenetreDeJeu fenetre) {
        super(fenetre);
        boutonRejouer = ajouter(new Bouton("Rejouer", "de", Theme.OR, 330, 630, 200, 54, this::rejouer));
        boutonAccueil = ajouter(new Bouton("Accueil", null, Theme.VERT, 545, 630, 190, 54, fenetre::retourAccueil));
        boutonQuitter = ajouter(new Bouton("Quitter", "croix", Theme.BOIS, 750, 630, 190, 54, fenetre::quitter));
    }

    @Override
    public void entrer() {
        super.entrer();
        jeu = fenetre.getJeu();
        classement = jeu == null ? new ArrayList<>() : jeu.getClassement();
        debut = System.currentTimeMillis();
        boolean local = jeu != null && !jeu.estEnReseau();
        boutonRejouer.setVisible(local);
        boutonAccueil.placer(local ? 545 : 440, 630);
        boutonQuitter.placer(local ? 750 : 650, 630);
        if (jeu != null && jeu.estEnReseau() && fenetre.getIdJoueur() > 0 && jeu != dernierEnregistre) {
            new JoueurSQL().enregistrerResultat(fenetre.getIdJoueur(), jeu.getPionLocal().getRang());
            dernierEnregistre = jeu;
        }
        boolean gagne = jeu != null && (!jeu.estEnReseau() || jeu.getPionLocal().getRang() == 1);
        if (gagne) {
            confettis.confettis(200);
            Son.jouer(Son.Effet.VICTOIRE);
        }
    }

    private void rejouer() {
        fenetre.demarrerPartieLocale(jeu == null ? 4 : jeu.getPions().size());
    }

    @Override
    public void miseAJour() {
        super.miseAJour();
        confettis.miseAJour();
    }

    private String titre() {
        if (jeu == null || classement.isEmpty()) {
            return "Partie terminée";
        }
        if (!jeu.estEnReseau()) {
            return classement.get(0).getPseudo() + " gagne !";
        }
        int rang = jeu.getPionLocal().getRang();
        return rang == 1 ? "Victoire !" : "Tu termines " + Theme.texteRang(rang);
    }

    @Override
    protected void dessiner(Graphics2D g) {
        Theme.fondMenu(g);
        double t = (System.currentTimeMillis() - debut) / 1000.0;
        Theme.texteContour(g, titre(), Theme.LARGEUR / 2.0, 86, Theme.titre(56f), Theme.OR, Theme.BOIS_FONCE, 11f);
        Theme.texteContour(g, "Bravo à tous les cuisiniers !", Theme.LARGEUR / 2.0, 126, Theme.gras(20f), Color.WHITE,
                new Color(60, 40, 20), 5f);
        for (int i = 0; i < classement.size() && i < 3; i++) {
            double apparition = Easing.sortieRetour(Math.max(0, Math.min(1, (t - 0.2 * (2 - i)) * 2.5)));
            dessinerMarche(g, classement.get(i), i, apparition);
        }
        if (classement.size() > 3) {
            Pion quatrieme = classement.get(3);
            Theme.panneau(g, 440, 560, 400, 48, 20, Theme.transparence(Theme.CREME, 240), null);
            Theme.texte(g, "4e", 462, 592, Theme.titre(22f), Theme.TEXTE_DOUX);
            g.setColor(quatrieme.getCouleurAffichage());
            g.fill(new Ellipse2D.Double(505, 568, 32, 32));
            Theme.texte(g, quatrieme.getPseudo(), 548, 592, Theme.gras(18f), Theme.TEXTE);
            Theme.texte(g, quatrieme.getScore() + " pts", 760, 592, Theme.gras(16f), Theme.TEXTE_DOUX);
        }
        confettis.rendu(g);
    }

    private void dessinerMarche(Graphics2D g, Pion p, int rang, double apparition) {
        double cx = PLACES_X[rang];
        double h = HAUTEURS[rang] * apparition;
        double l = 200;
        double bas = 545;
        double haut = bas - h;
        g.setPaint(new GradientPaint(0, (float) haut, Theme.eclaircir(MEDAILLES[rang], 0.3), 0, (float) bas, MEDAILLES[rang]));
        Theme.ombre(g, cx - l / 2, haut, l, h, 18, 1);
        g.setPaint(new GradientPaint(0, (float) haut, Theme.eclaircir(MEDAILLES[rang], 0.3), 0, (float) bas, MEDAILLES[rang]));
        g.fill(new RoundRectangle2D.Double(cx - l / 2, haut, l, h + 10, 18, 18));
        if (apparition < 0.3) {
            return;
        }
        Theme.texteContour(g, Theme.texteRang(rang + 1), cx, haut + 56, Theme.titre(40f), Color.WHITE, Theme.assombrir(MEDAILLES[rang], 0.4), 6f);
        Theme.texteCentre(g, p.getScore() + " pts", cx, haut + 84, Theme.gras(17f), Color.WHITE);
        // pion sur la marche
        double ay = haut - 46;
        g.setColor(Theme.assombrir(p.getCouleurAffichage(), 0.3));
        g.fill(new Ellipse2D.Double(cx - 36, ay - 32, 72, 72));
        g.setColor(p.getCouleurAffichage());
        g.fill(new Ellipse2D.Double(cx - 36, ay - 36, 72, 72));
        g.setColor(Color.WHITE);
        g.setStroke(new BasicStroke(3f));
        g.draw(new Ellipse2D.Double(cx - 31, ay - 31, 62, 62));
        Images.dessinerIcone(g, "chef", cx, ay - 2, 52);
        if (rang == 0) {
            Images.dessinerIcone(g, "couronne", cx, ay - 50, 40);
        }
        Theme.panneau(g, cx - 95, haut - 150, 190, 40, 18, Theme.transparence(Theme.CREME, 245), null);
        String nom = p.getPseudo() + (jeu != null && jeu.estEnReseau() && p == jeu.getPionLocal() ? " (toi)" : "");
        Theme.texteCentre(g, nom, cx, haut - 123, Theme.gras(17f), Theme.TEXTE);
        if (p.getRecette() != null) {
            Images.dessinerIcone(g, p.getRecette().getNomIcone(), cx + 82, haut - 150, 34);
        }
    }
}
