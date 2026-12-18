/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import moteur.Carte;
import moteur.Case;
import moteur.Easing;
import moteur.Horloge;
import moteur.Images;
import moteur.Jeu;
import moteur.Pion;
import moteur.Son;

/**
 * Écran de la partie : le plateau (dessiné par le moteur) et tout ce qui sert à jouer
 * par-dessus : fiches des joueurs, main de cartes, plateau des dés, journal, bannières.
 */
public final class EcranJeu extends Ecran {

    private static final int BADGE_L = 300;
    private static final int BADGE_H = 64;
    private static final int[][] PLACES_BADGES = {{10, 10}, {10, 82}, {970, 10}, {970, 82}};
    private static final double Y_MAIN = 684;
    private static final double Y_MAIN_LEVEE = 616;
    private static final long PAUSE_AVANT_CLASSEMENT = 2600;

    private Jeu jeu;
    private double sourisX;
    private double sourisY;
    private Carte carteSurvolee;
    private Carte carteChoisie;
    private final List<Double> levees = new ArrayList<>();
    private Case caseSurvolee;
    private Pion cibleSurvolee;
    private boolean surPlateauDes;
    private boolean confirmation;
    private long finDetectee = -1;

    private final Bouton boutonSon;
    private final Bouton boutonQuitter;
    private final Bouton boutonOui;
    private final Bouton boutonNon;

    /**
     * @param fenetre la fenêtre du jeu
     */
    public EcranJeu(FenetreDeJeu fenetre) {
        super(fenetre);
        boutonSon = ajouter(new Bouton("", "son", Theme.BOIS, 646, 10, 44, 40, this::basculerSon));
        ajouter(new Bouton("?", null, Theme.BOIS, 696, 10, 44, 40, fenetre::ouvrirRegles));
        boutonQuitter = ajouter(new Bouton("", "croix", Theme.BOIS, 746, 10, 44, 40, () -> confirmation = true));
        boutonOui = ajouter(new Bouton("Oui, quitter", null, Theme.ROUGE, 440, 380, 190, 50, fenetre::retourAccueil));
        boutonNon = ajouter(new Bouton("Non, continuer", null, Theme.VERT, 650, 380, 190, 50, () -> confirmation = false));
    }

    /**
     * @param nouveau la partie à afficher
     */
    public void setJeu(Jeu nouveau) {
        jeu = nouveau;
        carteChoisie = null;
        carteSurvolee = null;
        confirmation = false;
        finDetectee = -1;
    }

    @Override
    public void entrer() {
        super.entrer();
        boutonSon.setIcone(Son.estMuet() ? "muet" : "son");
    }

    private void basculerSon() {
        Son.setMuet(!Son.estMuet());
        boutonSon.setIcone(Son.estMuet() ? "muet" : "son");
    }

    // ================================================================= mise à jour

    @Override
    public void miseAJour() {
        boutonOui.setVisible(confirmation);
        boutonNon.setVisible(confirmation);
        super.miseAJour();
        if (jeu == null) {
            return;
        }
        jeu.miseAJour();
        if (carteChoisie != null && (!peutJouerCarte() || !mainLocale().contains(carteChoisie))) {
            carteChoisie = null;
        }
        List<Carte> main = mainLocale();
        while (levees.size() < main.size()) {
            levees.add(0.0);
        }
        for (int i = 0; i < main.size(); i++) {
            Carte c = main.get(i);
            double vise = c == carteChoisie ? 1.15 : c == carteSurvolee ? 1 : 0;
            levees.set(i, levees.get(i) + (vise - levees.get(i)) * 0.3);
        }
        if (jeu.estTermine()) {
            if (finDetectee < 0) {
                finDetectee = System.currentTimeMillis();
            } else if (System.currentTimeMillis() - finDetectee > PAUSE_AVANT_CLASSEMENT) {
                fenetre.afficherClassement();
            }
        }
    }

    /** @return la main affichée : celle du joueur de ce PC (en local : du joueur courant) */
    private List<Carte> mainLocale() {
        Pion moi = jeu.getPionLocal();
        return moi == null ? new ArrayList<>() : moi.getMain();
    }

    private boolean peutJouerCarte() {
        return jeu.estMonTour() && !jeu.carteDejaJouee() && jeu.getPionLocal() == jeu.getPionCourant();
    }

    // ================================================================= souris et clavier

    @Override
    public void sourisBougee(double x, double y) {
        super.sourisBougee(x, y);
        sourisX = x;
        sourisY = y;
        if (jeu == null || confirmation) {
            return;
        }
        carteSurvolee = carteSous(x, y);
        jeu.setDeSurvole(jeu.estEnChoix() ? jeu.deSous(x, y) : -1);
        surPlateauDes = dansPlateauDes(x, y);
        cibleSurvolee = carteChoisie != null ? cibleSous(x, y) : null;
        caseSurvolee = carteSurvolee == null && !surPlateauDes && badgeSous(x, y) == null && y < 600
                ? jeu.getPlateau().caseSous(x, y) : null;
    }

    @Override
    protected void clicAilleurs(double x, double y, boolean droit) {
        if (jeu == null || confirmation) {
            return;
        }
        if (droit) {
            carteChoisie = null;
            return;
        }
        if (carteChoisie != null) {
            Pion cible = cibleSous(x, y);
            if (cible != null) {
                jouer(carteChoisie, cible);
            } else if (carteSous(x, y) == carteChoisie) {
                carteChoisie = null;
            }
            return;
        }
        Carte carte = carteSous(x, y);
        if (carte != null) {
            choisirCarte(carte);
            return;
        }
        int de = jeu.deSous(x, y);
        if (de >= 0 && jeu.estEnChoix()) {
            jeu.choisirDe(de);
            return;
        }
        if (dansPlateauDes(x, y) && jeu.estMonTour()) {
            jeu.lancerDes();
        }
    }

    private void choisirCarte(Carte carte) {
        if (!peutJouerCarte()) {
            Son.jouer(Son.Effet.RATE);
            String raison = jeu.carteDejaJouee() ? "Une seule carte par tour." : "Tu ne peux jouer une carte qu'à ton tour, avant de lancer les dés.";
            afficherMessage(raison, Theme.BOIS);
            return;
        }
        if (carte.necessiteCible()) {
            if (jeu.getCiblesPossibles().isEmpty()) {
                afficherMessage("Aucun adversaire à viser.", Theme.BOIS);
                return;
            }
            carteChoisie = carte;
            Son.jouer(Son.Effet.CLIC);
        } else {
            jouer(carte, null);
        }
    }

    private void jouer(Carte carte, Pion cible) {
        if (jeu.jouerCarte(carte, cible)) {
            carteChoisie = null;
            carteSurvolee = null;
        }
    }

    @Override
    protected void toucheEnfoncee(int code) {
        if (jeu == null) {
            return;
        }
        if (code == KeyEvent.VK_ESCAPE) {
            if (carteChoisie != null) {
                carteChoisie = null;
            } else {
                confirmation = !confirmation;
            }
        } else if (confirmation) {
            return;
        } else if (code == KeyEvent.VK_SPACE || code == KeyEvent.VK_ENTER) {
            jeu.lancerDes();
        } else if (code == KeyEvent.VK_1 || code == KeyEvent.VK_NUMPAD1 || code == KeyEvent.VK_LEFT) {
            jeu.choisirDe(0);
        } else if (code == KeyEvent.VK_2 || code == KeyEvent.VK_NUMPAD2 || code == KeyEvent.VK_RIGHT) {
            jeu.choisirDe(1);
        }
    }

    // ================================================================= repérage sous la souris

    private Carte carteSous(double x, double y) {
        List<Carte> main = mainLocale();
        for (int i = main.size() - 1; i >= 0; i--) {
            double[] p = positionCarte(i, main.size());
            if (Math.abs(x - p[0]) < DessinCarte.LARGEUR * p[2] / 2 && Math.abs(y - p[1]) < DessinCarte.HAUTEUR * p[2] / 2) {
                return main.get(i);
            }
        }
        return null;
    }

    /** @return x, y du centre, échelle et angle de la carte numéro i */
    private double[] positionCarte(int i, int n) {
        double milieu = (n - 1) / 2.0;
        double decalage = i - milieu;
        double levee = i < levees.size() ? levees.get(i) : 0;
        double x = Theme.LARGEUR / 2.0 + decalage * 112;
        double y = Easing.lerp(Y_MAIN + Math.abs(decalage) * 8, Y_MAIN_LEVEE, Math.min(1, levee));
        double echelle = 1 + 0.1 * levee;
        double angle = decalage * 0.09 * (1 - Math.min(1, levee));
        return new double[]{x, y, echelle, angle};
    }

    private boolean dansPlateauDes(double x, double y) {
        int[] p = Jeu.PLATEAU_DES;
        return x >= p[0] && x <= p[0] + p[2] && y >= p[1] && y <= p[1] + p[3];
    }

    private Pion badgeSous(double x, double y) {
        List<Pion> pions = jeu.getPions();
        for (int i = 0; i < pions.size(); i++) {
            int[] p = PLACES_BADGES[i];
            if (x >= p[0] && x <= p[0] + BADGE_L && y >= p[1] && y <= p[1] + BADGE_H) {
                return pions.get(i);
            }
        }
        return null;
    }

    private Pion cibleSous(double x, double y) {
        Pion badge = badgeSous(x, y);
        if (badge != null && jeu.getCiblesPossibles().contains(badge)) {
            return badge;
        }
        for (Pion p : jeu.getCiblesPossibles()) {
            if (Math.hypot(x - p.getXAffiche(), y - p.getYAffiche()) < 24) {
                return p;
            }
        }
        return null;
    }

    // ================================================================= dessin

    @Override
    protected void dessiner(Graphics2D g) {
        if (jeu == null) {
            Theme.fondMenu(g);
            return;
        }
        jeu.rendu(g);
        Theme.lisser(g);
        if (carteChoisie != null) {
            dessinerCiblesSurPlateau(g);
        }
        List<Pion> pions = jeu.getPions();
        for (int i = 0; i < pions.size() && i < PLACES_BADGES.length; i++) {
            dessinerBadge(g, pions.get(i), PLACES_BADGES[i][0], PLACES_BADGES[i][1]);
        }
        dessinerTour(g);
        dessinerJournal(g);
        dessinerPlateauDes(g);
        jeu.renduDes(g);
        dessinerMain(g);
        dessinerCarteEnJeu(g);
    }

    @Override
    protected void dessinerDevant(Graphics2D g) {
        if (jeu == null) {
            return;
        }
        dessinerAnnonces(g);
        dessinerBanniere(g);
        dessinerAideChoixDe(g);
        if (carteChoisie != null) {
            dessinerBulle(g, "Choisis un adversaire pour « " + carteChoisie.getNom() + " »  (clic droit : annuler)",
                    Theme.LARGEUR / 2.0, 560, Theme.ROUGE);
        } else if (caseSurvolee != null && !confirmation) {
            dessinerInfoCase(g, caseSurvolee);
        }
        if (confirmation) {
            dessinerConfirmation(g);
            boutonOui.rendu(g);
            boutonNon.rendu(g);
        }
    }

    // ---------------------------------------------------------------- fiches des joueurs

    private void dessinerBadge(Graphics2D g, Pion p, double x, double y) {
        long t = Horloge.maintenant();
        boolean courant = p == jeu.getPionCourant() && jeu.getPhase() != Jeu.Phase.MONSTRES && jeu.getPhase() != Jeu.Phase.FIN;
        boolean cible = carteChoisie != null && jeu.getCiblesPossibles().contains(p);
        Color couleur = p.getCouleurAffichage();
        if (courant || cible) {
            double pulse = 0.5 + 0.5 * Math.sin(t / 180.0);
            Color lueur = cible ? Theme.ROUGE : Theme.OR;
            int force = cible && p == cibleSurvolee ? 255 : (int) (120 + 110 * pulse);
            g.setColor(Theme.transparence(lueur, force));
            g.fill(new RoundRectangle2D.Double(x - 4, y - 4, BADGE_L + 8, BADGE_H + 8, 24, 24));
        }
        Theme.panneau(g, x, y, BADGE_L, BADGE_H, 18, Theme.transparence(Theme.CREME, 245), Theme.CREME_FONCE);
        g.setColor(couleur);
        g.fill(new RoundRectangle2D.Double(x, y, 12, BADGE_H, 12, 12));
        g.fillRect((int) x + 6, (int) y, 6, BADGE_H);
        // avatar
        double ax = x + 44;
        double ay = y + BADGE_H / 2.0;
        g.setColor(Theme.assombrir(couleur, 0.3));
        g.fill(new Ellipse2D.Double(ax - 24, ay - 22, 48, 48));
        g.setColor(couleur);
        g.fill(new Ellipse2D.Double(ax - 24, ay - 24, 48, 48));
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(Color.WHITE);
        g.draw(new Ellipse2D.Double(ax - 21, ay - 21, 42, 42));
        Images.dessinerIcone(g, p.getZone().getIconePion(), ax, ay - 1, 34);
        if (p.getRang() == 1) {
            Images.dessinerIcone(g, "couronne", ax, ay - 28, 22);
        }
        // nom
        boolean moi = jeu.estEnReseau() && p == jeu.getPionLocal();
        String nom = raccourcir(g, p.getPseudo(), Theme.gras(16f), BADGE_L - (moi ? 190 : 150));
        Theme.texte(g, nom, x + 76, y + 25, Theme.gras(16f), Theme.TEXTE);
        if (moi) {
            int l = g.getFontMetrics(Theme.gras(16f)).stringWidth(nom);
            Theme.texte(g, "(toi)", x + 80 + l, y + 25, Theme.texte(13f), Theme.TEXTE_DOUX);
        }
        // recette et ingrédients
        double ix = x + 76;
        if (p.getRecette() != null) {
            Images.dessinerIcone(g, p.getRecette().getNomIcone(), ix + 10, y + 44, 22);
            ix += 28;
            for (moteur.Ingredient ing : p.getRecette().getIngredients()) {
                boolean a = p.getInventaire().contains(ing);
                Composite ancien = Theme.opacite(g, a ? 1 : 0.25);
                Images.dessinerIcone(g, ing.getNomIcone(), ix + 10, y + 44, 21);
                g.setComposite(ancien);
                if (a) {
                    g.setColor(Theme.VERT);
                    g.fill(new Ellipse2D.Double(ix + 14, y + 47, 8, 8));
                }
                ix += 25;
            }
        }
        // cartes en main
        int n = p.getMain().size();
        for (int i = 0; i < n; i++) {
            DessinCarte.dos(g, x + BADGE_L - 56 + i * 12, y + 22, 0.17, 0.12 * (i - 1));
        }
        // protections et malus
        double sx = x + BADGE_L - 20;
        sx = icone(g, p.getToursBloques() > 0, "bouchon", sx, y + 46);
        sx = icone(g, p.getToursEpouvantail() > 0, "epouvantail", sx, y + 46);
        sx = icone(g, p.isProtegeCarte(), "bouclier", sx, y + 46);
        icone(g, p.isCibleAppat(), "appat", sx, y + 46);
        // avance sur le parcours
        double avance = p.getPosition() / (double) jeu.getPlateau().getIndexArrivee();
        g.setColor(new Color(0, 0, 0, 25));
        g.fill(new RoundRectangle2D.Double(x + 16, y + BADGE_H - 7, BADGE_L - 28, 4, 4, 4));
        g.setColor(couleur);
        g.fill(new RoundRectangle2D.Double(x + 16, y + BADGE_H - 7, Math.max(4, (BADGE_L - 28) * avance), 4, 4, 4));
        if (cible) {
            Theme.texte(g, "CIBLE", x + BADGE_L - 58, y + 16, Theme.gras(11f), Theme.ROUGE);
        }
    }

    private double icone(Graphics2D g, boolean visible, String nom, double x, double y) {
        if (!visible) {
            return x;
        }
        Images.dessinerIcone(g, nom, x, y, 18);
        return x - 20;
    }

    private void dessinerTour(Graphics2D g) {
        Theme.panneau(g, 800, 12, 96, 36, 16, Theme.transparence(Theme.BOIS, 235), null);
        Theme.texteCentre(g, "Tour " + jeu.getNumTour(), 848, 37, Theme.titre(18f), Color.WHITE);
    }

    // ---------------------------------------------------------------- journal

    private void dessinerJournal(Graphics2D g) {
        double x = 10;
        double y = 622;
        double l = 380;
        double h = 90;
        Theme.panneau(g, x, y, l, h, 16, Theme.transparence(Theme.CREME, 225), null);
        Font police = Theme.texte(12.5f);
        List<String> journal = jeu.getJournal();
        int n = Math.min(4, journal.size());
        for (int i = 0; i < n; i++) {
            String ligne = raccourcir(g, journal.get(journal.size() - n + i), police, l - 24);
            double alpha = 0.45 + 0.55 * (i + 1) / n;
            Theme.texte(g, ligne, x + 12, y + 22 + i * 19, police, Theme.transparence(Theme.TEXTE, (int) (255 * alpha)));
        }
    }

    private static String raccourcir(Graphics2D g, String texte, Font police, double largeur) {
        if (g.getFontMetrics(police).stringWidth(texte) <= largeur) {
            return texte;
        }
        String t = texte;
        while (t.length() > 3 && g.getFontMetrics(police).stringWidth(t + "…") > largeur) {
            t = t.substring(0, t.length() - 1);
        }
        return t + "…";
    }

    // ---------------------------------------------------------------- plateau des dés

    private void dessinerPlateauDes(Graphics2D g) {
        int[] p = Jeu.PLATEAU_DES;
        double x = p[0];
        double y = p[1];
        double l = p[2];
        double h = p[3];
        Theme.ombre(g, x, y, l, h, 22, 1);
        g.setPaint(new GradientPaint(0, (float) y, new Color(150, 100, 64), 0, (float) (y + h), new Color(112, 72, 42)));
        g.fill(new RoundRectangle2D.Double(x, y, l, h, 22, 22));
        g.setPaint(new GradientPaint(0, (float) y, new Color(46, 120, 64), 0, (float) (y + h), new Color(34, 92, 50)));
        g.fill(new RoundRectangle2D.Double(x + 8, y + 8, l - 16, h - 16, 16, 16));
        Pion courant = jeu.getPionCourant();
        if (jeu.estMonTour()) {
            double pulse = 0.5 + 0.5 * Math.sin(Horloge.maintenant() / 220.0);
            double survol = surPlateauDes ? 1 : 0;
            g.setColor(Theme.transparence(Theme.OR, (int) (70 + 60 * pulse + 80 * survol)));
            g.setStroke(new BasicStroke(4f));
            g.draw(new RoundRectangle2D.Double(x + 6, y + 6, l - 12, h - 12, 18, 18));
            Images.dessinerIcone(g, "de", x + 44, y + h / 2, (int) (46 + 4 * pulse));
            Theme.texte(g, "Lancer", x + 80, y + 50, Theme.titre(26f), Color.WHITE);
            Theme.texte(g, "les dés  (Espace)", x + 81, y + 74, Theme.texte(14f), new Color(220, 240, 220));
            if (jeu.getBonusDe() > 0) {
                dessinerPastille(g, "Turbo +" + jeu.getBonusDe(), x + l - 46, y + 4, Theme.OR);
            }
        } else if (jeu.estEnChoix()) {
            Theme.texteCentre(g, "Choisis un dé", x + l / 2, y + 22, Theme.gras(13f), new Color(220, 240, 220));
            if (jeu.getBonusDe() > 0) {
                dessinerPastille(g, "+" + jeu.getBonusDe(), x + l - 26, y + 4, Theme.OR);
            }
        } else if (jeu.getPhase() == Jeu.Phase.MONSTRES) {
            Images.dessinerIcone(g, "sanglier", x + 40, y + h / 2, 40);
            Theme.texte(g, "Tour des", x + 72, y + 50, Theme.titre(20f), Color.WHITE);
            Theme.texte(g, "monstres…", x + 72, y + 74, Theme.titre(20f), Color.WHITE);
        } else if (jeu.getPhase() == Jeu.Phase.FIN) {
            Images.dessinerIcone(g, "arrivee", x + 40, y + h / 2, 40);
            Theme.texte(g, "Partie", x + 72, y + 50, Theme.titre(20f), Color.WHITE);
            Theme.texte(g, "terminée !", x + 72, y + 74, Theme.titre(20f), Color.WHITE);
        } else if (!jeu.getDes()[0].estVisible()) {
            g.setColor(courant.getCouleurAffichage());
            g.fill(new Ellipse2D.Double(x + 18, y + h / 2 - 22, 44, 44));
            Images.dessinerIcone(g, courant.getZone().getIconePion(), x + 40, y + h / 2, 32);
            Theme.texte(g, "Au tour de", x + 72, y + 48, Theme.texte(15f), new Color(220, 240, 220));
            Theme.texte(g, raccourcir(g, courant.getPseudo(), Theme.titre(21f), l - 84), x + 72, y + 74,
                    Theme.titre(21f), Color.WHITE);
        }
    }

    private void dessinerPastille(Graphics2D g, String texte, double cx, double y, Color couleur) {
        Font police = Theme.gras(12f);
        int l = g.getFontMetrics(police).stringWidth(texte) + 16;
        Theme.panneau(g, cx - l / 2.0, y - 12, l, 22, 12, couleur, null);
        Theme.texteCentre(g, texte, cx, y + 3, police, Color.WHITE);
    }

    /** Pendant le choix : où mène le dé survolé. */
    private void dessinerAideChoixDe(Graphics2D g) {
        if (!jeu.estEnChoix()) {
            return;
        }
        int de = -1;
        for (int i = 0; i < 2; i++) {
            if (jeu.getDes()[i].contient(sourisX, sourisY)) {
                de = i;
            }
        }
        if (de < 0) {
            dessinerBulle(g, "Survole un dé pour voir où il t'emmène", 1155, 586, Theme.VERT_FONCE);
            return;
        }
        Case arrivee = jeu.getPlateau().getCase(jeu.arriveeAvecDe(de));
        String texte = "Arrivée : " + arrivee.getEtiquette();
        dessinerBulle(g, texte, 1155, 586, Theme.VERT_FONCE);
    }

    // ---------------------------------------------------------------- main de cartes

    private void dessinerMain(Graphics2D g) {
        List<Carte> main = mainLocale();
        if (main.isEmpty()) {
            return;
        }
        boolean jouable = peutJouerCarte();
        Pion moi = jeu.getPionLocal();
        if (!jeu.estEnReseau() && moi != null) {
            Theme.texteCentre(g, "Cartes de " + moi.getPseudo(), Theme.LARGEUR / 2.0, 596, Theme.gras(13f),
                    Theme.transparence(Color.WHITE, 220));
        }
        int choisie = -1;
        for (int i = 0; i < main.size(); i++) {
            if (main.get(i) == carteChoisie || main.get(i) == carteSurvolee) {
                choisie = i;
                continue;
            }
            dessinerCarteDeLaMain(g, main.get(i), i, main.size(), jouable);
        }
        if (choisie >= 0) {
            dessinerCarteDeLaMain(g, main.get(choisie), choisie, main.size(), jouable);
        }
    }

    private void dessinerCarteDeLaMain(Graphics2D g, Carte c, int i, int n, boolean jouable) {
        double[] p = positionCarte(i, n);
        Color lueur = c == carteChoisie ? Theme.ROUGE : jouable && c == carteSurvolee ? Theme.OR : null;
        DessinCarte.face(g, c, p[0], p[1], p[2], p[3], lueur, jouable || c == carteSurvolee ? 1 : 0.82);
    }

    /** Animation de la carte jouée : elle grandit au centre puis vole vers sa cible. */
    private void dessinerCarteEnJeu(Graphics2D g) {
        Jeu.CarteEnJeu cej = jeu.getCarteEnJeu();
        if (cej == null) {
            return;
        }
        double t = cej.avancement();
        double[] depart = cej.getAuteur() == jeu.getPionLocal()
                ? new double[]{Theme.LARGEUR / 2.0, 640} : centreBadge(cej.getAuteur());
        double[] centre = {Theme.LARGEUR / 2.0, 330};
        Pion vise = cej.getCible() != null ? cej.getCible() : cej.getAuteur();
        double[] arrivee = {vise.getXAffiche(), vise.getYAffiche() - 10};
        double x;
        double y;
        double echelle;
        double alpha = 1;
        if (t < 0.32) {
            double u = Easing.sortieRetour(t / 0.32);
            x = Easing.lerp(depart[0], centre[0], u);
            y = Easing.lerp(depart[1], centre[1], u);
            echelle = Easing.lerp(0.6, 1.6, u);
        } else if (t < 0.6) {
            x = centre[0];
            y = centre[1] + Math.sin((t - 0.32) * 20) * 3;
            echelle = 1.6;
        } else {
            double u = Easing.sortieCubique(Math.min(1, (t - 0.6) / 0.2));
            x = Easing.lerp(centre[0], arrivee[0], u);
            y = Easing.lerp(centre[1], arrivee[1], u);
            echelle = Easing.lerp(1.6, 0.3, u);
            alpha = t > 0.8 ? Math.max(0, 1 - (t - 0.8) / 0.2) : 1;
        }
        if (t < 0.6) {
            String texte = cej.getAuteur().getPseudo() + (cej.getCible() != null ? " vise " + cej.getCible().getPseudo() : " joue");
            Composite ancien = Theme.opacite(g, Math.min(1, t * 5));
            Theme.texteContour(g, texte, centre[0], centre[1] - 130, Theme.titre(24f), Color.WHITE, Theme.TEXTE, 5f);
            g.setComposite(ancien);
        }
        DessinCarte.face(g, cej.getCarte(), x, y, echelle, 0, cej.getCarte().getCouleur(), alpha);
    }

    private double[] centreBadge(Pion p) {
        int i = jeu.getPions().indexOf(p);
        if (i < 0 || i >= PLACES_BADGES.length) {
            return new double[]{Theme.LARGEUR / 2.0, 60};
        }
        return new double[]{PLACES_BADGES[i][0] + BADGE_L / 2.0, PLACES_BADGES[i][1] + BADGE_H / 2.0};
    }

    // ---------------------------------------------------------------- annonces et bannières

    private void dessinerAnnonces(Graphics2D g) {
        List<Jeu.Annonce> annonces = jeu.getAnnonces();
        Font police = Theme.gras(14f);
        int rang = 0;
        for (int i = annonces.size() - 1; i >= 0 && rang < 3; i--, rang++) {
            Jeu.Annonce a = annonces.get(i);
            double t = a.avancement();
            double entree = Easing.sortieRetour(Math.min(1, t * 10));
            double alpha = t > 0.85 ? (1 - t) / 0.15 : 1;
            String texte = raccourcir(g, a.getTexte(), police, 560);
            int l = g.getFontMetrics(police).stringWidth(texte) + (a.getIcone() != null ? 52 : 28);
            double x = Theme.LARGEUR / 2.0 - l / 2.0;
            double y = 58 + rang * 40 - (1 - entree) * 20;
            Composite ancien = Theme.opacite(g, alpha * (rang == 0 ? 1 : 0.85));
            Theme.panneau(g, x, y, l, 32, 16, Theme.transparence(Theme.CREME, 245), Theme.CREME_FONCE);
            double tx = x + 14;
            if (a.getIcone() != null) {
                Images.dessinerIcone(g, a.getIcone(), x + 22, y + 16, 22);
                tx += 24;
            }
            Theme.texte(g, texte, tx, y + 21, police, Theme.TEXTE);
            g.setComposite(ancien);
        }
    }

    private void dessinerBanniere(Graphics2D g) {
        Jeu.Banniere b = jeu.getBanniere();
        if (b == null) {
            return;
        }
        double t = b.avancement();
        double entree = Easing.sortieRetour(Math.min(1, t * 6));
        double alpha = t > 0.82 ? (1 - t) / 0.18 : Math.min(1, t * 8);
        Font policeTitre = Theme.titre(34f);
        Font policeDetail = Theme.texte(17f);
        int lt = g.getFontMetrics(policeTitre).stringWidth(b.getTitre());
        int ld = b.getDetail() == null ? 0 : g.getFontMetrics(policeDetail).stringWidth(b.getDetail());
        double l = Math.max(lt, ld) + (b.getIcone() != null ? 130 : 70);
        double h = b.getDetail() == null ? 74 : 98;
        double cx = Theme.LARGEUR / 2.0;
        double cy = 236;
        java.awt.geom.AffineTransform ancienT = g.getTransform();
        Composite ancien = Theme.opacite(g, alpha);
        g.translate(cx, cy);
        g.scale(entree, entree);
        Theme.panneau(g, -l / 2, -h / 2, l, h, 28, Theme.transparence(Theme.CREME, 250), b.getCouleur());
        g.setColor(b.getCouleur());
        g.fill(new RoundRectangle2D.Double(-l / 2, -h / 2, 14, h, 14, 14));
        double tx = -l / 2 + 35;
        if (b.getIcone() != null) {
            Images.dessinerIcone(g, b.getIcone(), -l / 2 + 60, 0, 56);
            tx += 64;
        }
        double ty = b.getDetail() == null ? 12 : 0;
        Theme.texte(g, b.getTitre(), tx, ty, policeTitre, Theme.TEXTE);
        if (b.getDetail() != null) {
            Theme.texte(g, b.getDetail(), tx + 2, 30, policeDetail, Theme.TEXTE_DOUX);
        }
        g.setTransform(ancienT);
        g.setComposite(ancien);
    }

    // ---------------------------------------------------------------- aides

    private void dessinerCiblesSurPlateau(Graphics2D g) {
        double pulse = 0.5 + 0.5 * Math.sin(Horloge.maintenant() / 150.0);
        for (Pion p : jeu.getCiblesPossibles()) {
            double r = 28 + 4 * pulse + (p == cibleSurvolee ? 4 : 0);
            g.setStroke(new BasicStroke(4f));
            g.setColor(Theme.transparence(Theme.ROUGE, (int) (150 + 100 * pulse)));
            g.draw(new Ellipse2D.Double(p.getXAffiche() - r, p.getYAffiche() - r, 2 * r, 2 * r));
        }
    }

    private void dessinerInfoCase(Graphics2D g, Case c) {
        Font titre = Theme.gras(14f);
        Font texte = Theme.texte(13f);
        List<String> lignes = Theme.couper(g, c.getDescription(), texte, 240);
        double l = 264;
        double h = 34 + lignes.size() * 17;
        double x = Math.min(c.getX() + 30, Theme.LARGEUR - l - 10);
        double y = Math.max(10, Math.min(c.getY() - h / 2, 600 - h));
        if (x < c.getX() + 30) {
            x = c.getX() - 30 - l;
        }
        Theme.panneau(g, x, y, l, h, 14, Theme.transparence(Theme.CREME, 248), Theme.CREME_FONCE);
        Theme.texte(g, c.getEtiquette(), x + 12, y + 22, titre, Theme.TEXTE);
        for (int i = 0; i < lignes.size(); i++) {
            Theme.texte(g, lignes.get(i), x + 12, y + 40 + i * 17, texte, Theme.TEXTE_DOUX);
        }
    }

    private void dessinerBulle(Graphics2D g, String texte, double cx, double y, Color couleur) {
        Font police = Theme.gras(14f);
        int l = g.getFontMetrics(police).stringWidth(texte) + 28;
        double x = Math.max(8, Math.min(cx - l / 2.0, Theme.LARGEUR - l - 8));
        Theme.panneau(g, x, y - 16, l, 30, 15, couleur, null);
        Theme.texte(g, texte, x + 14, y + 4, police, Color.WHITE);
    }

    private void dessinerConfirmation(Graphics2D g) {
        g.setColor(new Color(20, 15, 10, 150));
        g.fillRect(0, 0, Theme.LARGEUR, Theme.HAUTEUR);
        Theme.panneau(g, 400, 250, 480, 210, 28, Theme.CREME, Theme.CREME_FONCE);
        Theme.texteCentre(g, "Quitter la partie ?", Theme.LARGEUR / 2.0, 310, Theme.titre(32f), Theme.TEXTE);
        String detail = jeu.estEnReseau() ? "Les autres joueurs ne pourront plus finir sans toi." : "La partie en cours sera perdue.";
        Theme.texteCentre(g, detail, Theme.LARGEUR / 2.0, 346, Theme.texte(16f), Theme.TEXTE_DOUX);
    }

    @Override
    public void sourisRelachee(double x, double y, boolean droit) {
        if (confirmation && !boutonOui.contient(x, y) && !boutonNon.contient(x, y)) {
            for (Composant c : composants) {
                c.setAppuye(false);
            }
            return;
        }
        if (!confirmation && (boutonOui.estAppuye() || boutonNon.estAppuye())) {
            return;
        }
        super.sourisRelachee(x, y, droit);
    }
}
