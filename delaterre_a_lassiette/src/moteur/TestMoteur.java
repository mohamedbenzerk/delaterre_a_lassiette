/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Tests du moteur en console, sans fenêtre ni base de données.
 * <p>
 * Lancer avec un clic droit sur le fichier, puis « Run File » (Maj+F6).
 * Le temps des animations est simulé (Horloge en mode test) : une partie complète
 * se joue en quelques millisecondes. Chaque test affiche [OK] ou [ÉCHEC].
 */
public class TestMoteur {

    private static final int PARTIES_SIMULEES = 300;
    private static final int IMAGES_MAX = 400_000;

    private static int reussis;
    private static int echecs;

    /**
     * Lance tous les tests du moteur.
     *
     * @param args non utilisés
     */
    public static void main(String[] args) {
        Horloge.modeTest(true);
        Son.setMuet(true);
        System.out.println("=== Tests du moteur : De la terre à l'assiette (version 2) ===");
        testerPlateau();
        testerCartesEtPioche();
        testerDes();
        testerDeplacementEtRecolte();
        testerCasesSpeciales();
        testerCartesAttaqueDefense();
        testerMonstres();
        testerPartiesCompletes();
        System.out.println();
        System.out.println("Bilan : " + reussis + " tests réussis, " + echecs + " en échec.");
        if (echecs > 0) {
            System.exit(1);
        }
    }

    // ================================================================= plateau

    private static void testerPlateau() {
        titre("Plateau (parcours.txt + tile mapping)");
        Plateau plateau = new Plateau();
        verifier("42 cases en tout", plateau.nbCases() == 42);
        verifier("17 cases dans la Ferme", plateau.nbCases(Zone.FERME) == 17);
        verifier("13 cases sur la Route", plateau.nbCases(Zone.ROUTE) == 13);
        verifier("12 cases dans la Cuisine", plateau.nbCases(Zone.CUISINE) == 12);
        verifier("case 0 = Départ", plateau.getCase(0) instanceof CaseDepart);
        verifier("dernière case = Assiette", plateau.getCase(plateau.getIndexArrivee()) instanceof CaseArrivee);
        verifier("Grange = dernière case de la Ferme", plateau.getCase(Zone.FERME, 16) instanceof CaseGrange);
        verifier("ROUTE 0 = case 17", plateau.indexGlobal(Zone.ROUTE, 0) == 17);
        verifier("CUISINE 11 = case 41", plateau.indexGlobal(Zone.CUISINE, 11) == 41);
        verifier("décor de 1280 x 720", plateau.getTileMap().getLargeur() == 1280
                && plateau.getTileMap().getHauteur() == 720);
        Set<String> ingredients = new HashSet<>();
        for (Case c : plateau.getCases()) {
            if (c instanceof CaseIngredient) {
                ingredients.add(((CaseIngredient) c).getIngredient().getCode());
                verifier("ingrédient " + c.getEtiquette() + " dans la Ferme", c.getZone() == Zone.FERME);
            }
        }
        verifier("les 9 ingrédients sont sur le parcours", ingredients.size() == 9);
        boolean espaces = true;
        for (int i = 1; i < plateau.nbCases(); i++) {
            Case a = plateau.getCase(i - 1);
            Case b = plateau.getCase(i);
            double d = Math.hypot(a.getX() - b.getX(), a.getY() - b.getY());
            espaces &= d > 50 && d < 100;
        }
        verifier("cases voisines ni collées ni trop loin", espaces);
        verifier("repaire du Rat lu", plateau.getReposMonstre("RAT").x == 1128);
    }

    // ================================================================= cartes

    private static void testerCartesEtPioche() {
        titre("Cartes et pioche");
        Pioche pioche = Pioche.creerPiocheLocale(new Random(1));
        verifier("pioche locale de 24 cartes", pioche.taille() == 24);
        verifier("« Épouvantail » et « EPOUVANTAIL » donnent la même carte",
                Carte.creer(6, "EPOUVANTAIL", "DEFENSE", 0) instanceof CarteEpouvantail
                && Carte.creer(6, "Épouvantail", "DEFENSE", 0) instanceof CarteEpouvantail);
        verifier("Turbo vaut +2", Carte.creer(7, "Turbo", "MOUVEMENT", 2).getValeur() == 2);
        verifier("une attaque demande une cible", Carte.creer(1, "Sécheresse", "ATTAQUE", 0).necessiteCible());
        verifier("une défense ne demande pas de cible", !Carte.creer(5, "Bouclier", "DEFENSE", 0).necessiteCible());
        boolean inconnue = false;
        try {
            Carte.creer(99, "Avance 2", "MOUVEMENT", 2);
        } catch (IllegalArgumentException e) {
            inconnue = true;
        }
        verifier("les anciennes cartes Avance n'existent plus", inconnue);
        verifier("creerCarte(5) = Bouclier", pioche.creerCarte(5) instanceof CarteBouclier);
    }

    // ================================================================= dés

    private static void testerDes() {
        titre("Dés");
        Random hasard = new Random(3);
        DeJoueur de = new DeJoueur(hasard, 60);
        de.lancer(5, 0, 0, 100, 100, 80);
        verifier("le dé roule après le lancer", de.estEnMouvement());
        Horloge.avancer(De.DUREE_LANCER + 10);
        de.miseAJour();
        verifier("le dé s'arrête après " + De.DUREE_LANCER + " ms", !de.estEnMouvement());
        verifier("il montre la valeur tirée", de.getValeur() == 5);
        verifier("il est à sa place d'arrivée", Math.abs(de.getX() - 100) < 0.01 && Math.abs(de.getY() - 100) < 0.01);
        verifier("face 1 et 2 du dé des monstres : calme",
                FaceMonstre.deValeur(1) == FaceMonstre.CALME && FaceMonstre.deValeur(2) == FaceMonstre.CALME);
        verifier("face 3 = Sanglier, 4 = Tempête, 5 = Rat, 6 = cible",
                FaceMonstre.deValeur(3) == FaceMonstre.SANGLIER && FaceMonstre.deValeur(4) == FaceMonstre.TEMPETE
                && FaceMonstre.deValeur(5) == FaceMonstre.RAT && FaceMonstre.deValeur(6) == FaceMonstre.CIBLE);
        Jeu jeu = new Jeu(4, new Random(5));
        int[] compte = new int[7];
        for (int i = 0; i < 600; i++) {
            Jeu j = new Jeu(2, new Random(i));
            j.lancerDes();
            DeJoueur[] d = j.getDes();
            compte[d[0].getValeur()]++;
            compte[d[1].getValeur()]++;
        }
        boolean equilibre = true;
        for (int f = 1; f <= 6; f++) {
            equilibre &= compte[f] > 150 && compte[f] < 250;
        }
        verifier("les 6 faces sortent à peu près autant (1200 lancers)", equilibre);
        verifier("on ne peut pas choisir un dé avant de lancer", !jeu.choisirDe(0));
    }

    // ================================================================= déplacement

    private static void testerDeplacementEtRecolte() {
        titre("Déplacement et récolte en passant");
        Jeu jeu = new Jeu(2, new Random(11));
        Pion p = jeu.getPionCourant();
        verifier("le joueur 1 commence", p.getOrdre() == 1);
        verifier("2 cartes au départ", p.getMain().size() == Jeu.CARTES_DEPART);
        verifier("c'est son tour", jeu.estMonTour());
        verifier("lancer accepté", jeu.lancerDes());
        verifier("phase LANCER", jeu.getPhase() == Jeu.Phase.LANCER);
        attendreFin(jeu, () -> jeu.estEnChoix());
        verifier("puis phase CHOIX", jeu.getPhase() == Jeu.Phase.CHOIX);
        int arrivee = jeu.arriveeAvecDe(1);
        int depart = p.getPosition();
        verifier("choix accepté", jeu.choisirDe(1));
        attendreFin(jeu, () -> !p.estEnMouvement() && jeu.getPhase() != Jeu.Phase.DEPLACEMENT);
        boolean caseEffet = jeu.getPlateau().getCase(arrivee) instanceof CaseEvenement;
        verifier("le pion avance du dé choisi", p.getPosition() == arrivee || caseEffet);
        // ingrédients de la recette ramassés sur les cases traversées
        boolean recolte = true;
        for (int i = depart + 1; i <= Math.min(arrivee, p.getPosition()); i++) {
            Case c = jeu.getPlateau().getCase(i);
            if (c instanceof CaseIngredient && p.getRecette().trouver(((CaseIngredient) c).getIngredient()) != null) {
                recolte &= p.getInventaire().contains(((CaseIngredient) c).getIngredient());
            }
        }
        verifier("ingrédients de la recette ramassés en passant", recolte);
        verifier("au joueur 2 ensuite (ou rejoue)", jeu.getPionCourant().getOrdre() == 2
                || jeu.getPhase() == Jeu.Phase.ATTENTE && jeu.getPionCourant() == p);
    }

    // ================================================================= cases spéciales

    private static void testerCasesSpeciales() {
        titre("Cases spéciales");
        Jeu jeu = new Jeu(2, new Random(2));
        Plateau plateau = jeu.getPlateau();
        Pion p = jeu.getPions().get(0);
        int boue = premiere(plateau, CaseBoue.class, Zone.FERME);
        p.placer(boue);
        plateau.getCase(boue).appliquer(p, jeu);
        attendreFin(jeu, () -> !p.estEnMouvement());
        verifier("Boue : recule de 2", p.getPosition() == boue - CaseBoue.RECUL);

        int raccourci = premiere(plateau, CaseRaccourci.class, Zone.ROUTE);
        p.placer(raccourci);
        plateau.getCase(raccourci).appliquer(p, jeu);
        attendreFin(jeu, () -> !p.estEnMouvement());
        verifier("Raccourci : +3 cases", p.getPosition() == raccourci + CaseRaccourci.BONUS);

        int bouchon = premiere(plateau, CaseBouchon.class, Zone.ROUTE);
        plateau.getCase(bouchon).appliquer(p, jeu);
        verifier("Bouchon : 1 tour bloqué", p.getToursBloques() == 1);
        p.setToursBloques(0);

        int pioche = premiere(plateau, CasePioche.class, Zone.FERME);
        int avant = p.getMain().size();
        plateau.getCase(pioche).appliquer(p, jeu);
        verifier("Pioche : une carte de plus", p.getMain().size() == Math.min(Jeu.TAILLE_MAIN, avant + 1));
        while (p.getMain().size() < Jeu.TAILLE_MAIN) {
            plateau.getCase(pioche).appliquer(p, jeu);
        }
        plateau.getCase(pioche).appliquer(p, jeu);
        verifier("main limitée à " + Jeu.TAILLE_MAIN + " cartes", p.getMain().size() == Jeu.TAILLE_MAIN);

        Pion q = jeu.getPions().get(1);
        q.placer(plateau.getIndexArrivee() - 1);
        jeu.arriver(q);
        verifier("Assiette : rang 1 et 100 points", q.getRang() == 1 && q.getScore() == 100);
    }

    // ================================================================= cartes en jeu

    private static void testerCartesAttaqueDefense() {
        titre("Cartes attaque et défense");
        Jeu jeu = new Jeu(3, new Random(4));
        Pion j1 = jeu.getPions().get(0);
        Pion j2 = jeu.getPions().get(1);
        j2.placer(10);
        // Sécheresse
        Carte secheresse = Carte.creer(1, "Sécheresse", "ATTAQUE", 0);
        j1.getMain().clear();
        j1.getMain().add(secheresse);
        verifier("une attaque sans cible est refusée", !jeu.jouerCarte(secheresse, null));
        verifier("Sécheresse jouée contre le joueur 2", jeu.jouerCarte(secheresse, j2));
        verifier("une seule carte par tour", !jeu.jouerCarte(Carte.creer(5, "Bouclier", "DEFENSE", 0), null));
        attendreFin(jeu, () -> !jeu.animationEnCours());
        verifier("le joueur 2 recule de 3", j2.getPosition() == 10 - CarteSecheresse.RECUL);
        verifier("la carte a quitté la main", j1.getMain().isEmpty());
        // Bouclier arrête l'attaque suivante
        j2.setProtegeCarte(true);
        Carte panne = Carte.creer(2, "Panne", "ATTAQUE", 0);
        panne.appliquer(j1, j2, jeu);
        verifier("Bouclier : la Panne ne fait rien", j2.getToursBloques() == 0 && !j2.isProtegeCarte());
        panne.appliquer(j1, j2, jeu);
        verifier("sans Bouclier : la Panne bloque 1 tour", j2.getToursBloques() == 1);
        // Vol
        j2.getMain().clear();
        j2.getMain().add(Carte.creer(7, "Turbo", "MOUVEMENT", 2));
        Carte.creer(3, "Vol", "ATTAQUE", 0).appliquer(j1, j2, jeu);
        verifier("Vol : la carte change de main", j2.getMain().isEmpty() && j1.getMain().size() == 1);
        // Turbo
        int bonusAvant = jeu.getBonusDe();
        Carte.creer(7, "Turbo", "MOUVEMENT", 2).appliquer(j1, null, jeu);
        verifier("Turbo : +2 au dé", jeu.getBonusDe() == bonusAvant + 2);
        // Épouvantail et Appât
        Carte.creer(6, "Épouvantail", "DEFENSE", 0).appliquer(j2, null, jeu);
        verifier("Épouvantail : 2 tours de protection", j2.getToursEpouvantail() == CarteEpouvantail.DUREE);
        Carte.creer(4, "Appât", "ATTAQUE", 0).appliquer(j1, j2, jeu);
        verifier("Appât posé sur la cible", j2.isCibleAppat());
    }

    // ================================================================= monstres

    private static void testerMonstres() {
        titre("Monstres");
        Jeu jeu = new Jeu(3, new Random(8));
        GestionMonstres g = new GestionMonstres(jeu.getPlateau());
        List<Pion> pions = new ArrayList<>(jeu.getPions());
        pions.get(0).placer(5);
        pions.get(1).placer(12);
        pions.get(2).placer(25);
        verifier("Sanglier : le plus avancé de la Ferme", g.choisirCible(FaceMonstre.SANGLIER, pions) == pions.get(1));
        verifier("Tempête : le joueur sur la Route", g.choisirCible(FaceMonstre.TEMPETE, pions) == pions.get(2));
        verifier("Rat : personne dans la Cuisine", g.choisirCible(FaceMonstre.RAT, pions) == null);
        verifier("cible : le premier de la course", g.choisirCible(FaceMonstre.CIBLE, pions) == pions.get(2));
        verifier("calme : personne", g.choisirCible(FaceMonstre.CALME, pions) == null);
        pions.get(1).setToursEpouvantail(1);
        verifier("Épouvantail : le Sanglier prend un autre joueur", g.choisirCible(FaceMonstre.SANGLIER, pions) == pions.get(0));
        pions.get(0).setCibleAppat(true);
        verifier("Appât : cible désignée", g.cibleAppat(pions) == pions.get(0));
        Monstre sanglier = g.getMonstre(Zone.FERME);
        final boolean[] touche = {false};
        sanglier.attaquer(300, 300, () -> touche[0] = true);
        for (int i = 0; i < 200 && sanglier.estEnMouvement(); i++) {
            Horloge.avancer(40);
            sanglier.miseAJour();
        }
        verifier("le Sanglier frappe puis rentre à son repaire", touche[0] && !sanglier.estEnMouvement());
    }

    // ================================================================= parties complètes

    private static void testerPartiesCompletes() {
        titre("Parties complètes avec des joueurs automatiques (" + PARTIES_SIMULEES + " parties)");
        List<Integer> tours = new ArrayList<>();
        int bloquees = 0;
        boolean classementsOk = true;
        boolean recettesOk = true;
        for (int n = 0; n < PARTIES_SIMULEES; n++) {
            int nbJoueurs = 2 + n % 3;
            Jeu jeu = new Jeu(nbJoueurs, new Random(1000 + n));
            Random bot = new Random(n);
            int images = 0;
            while (!jeu.estTermine() && images < IMAGES_MAX) {
                jouerUnCoup(jeu, bot);
                jeu.miseAJour();
                Horloge.avancer(40);
                images++;
            }
            if (!jeu.estTermine()) {
                bloquees++;
                continue;
            }
            tours.add(jeu.getNumTour());
            Set<Integer> rangs = new HashSet<>();
            for (Pion p : jeu.getPions()) {
                rangs.add(p.getRang());
            }
            classementsOk &= rangs.size() == nbJoueurs && rangs.contains(1);
            Pion gagnant = jeu.getClassement().get(0);
            recettesOk &= gagnant.aTousLesIngredients() && gagnant.getPosition() == jeu.getPlateau().getIndexArrivee();
        }
        verifier("toutes les parties se terminent", bloquees == 0);
        verifier("classement complet (rangs 1 à n)", classementsOk);
        verifier("le gagnant a toute sa recette et il est à l'Assiette", recettesOk);
        Collections.sort(tours);
        if (!tours.isEmpty()) {
            double moyenne = tours.stream().mapToInt(Integer::intValue).average().orElse(0);
            int mediane = tours.get(tours.size() / 2);
            int max = tours.get(tours.size() - 1);
            System.out.printf("       durée : %.1f tours en moyenne, médiane %d, maximum %d%n", moyenne, mediane, max);
            verifier("parties courtes (médiane entre 6 et 14 tours)", mediane >= 6 && mediane <= 14);
        }
    }

    /** Joueur automatique : parfois une carte, puis les dés, puis le meilleur dé. */
    private static void jouerUnCoup(Jeu jeu, Random bot) {
        if (jeu.estMonTour()) {
            Pion moi = jeu.getPionCourant();
            if (!jeu.carteDejaJouee() && !moi.getMain().isEmpty() && bot.nextInt(3) == 0) {
                Carte carte = moi.getMain().get(bot.nextInt(moi.getMain().size()));
                List<Pion> cibles = jeu.getCiblesPossibles();
                Pion cible = carte.necessiteCible() && !cibles.isEmpty() ? cibles.get(bot.nextInt(cibles.size())) : null;
                if (jeu.jouerCarte(carte, cible)) {
                    return;
                }
            }
            jeu.lancerDes();
        } else if (jeu.estEnChoix()) {
            int a = jeu.arriveeAvecDe(0);
            int b = jeu.arriveeAvecDe(1);
            jeu.choisirDe(a >= b ? 0 : 1);
        }
    }

    // ================================================================= outils

    private static int premiere(Plateau plateau, Class<?> sorte, Zone zone) {
        for (Case c : plateau.getCases()) {
            if (sorte.isInstance(c) && c.getZone() == zone) {
                return c.getIndexGlobal();
            }
        }
        throw new IllegalStateException("aucune case " + sorte.getSimpleName() + " dans " + zone);
    }

    private static void attendreFin(Jeu jeu, java.util.function.BooleanSupplier condition) {
        for (int i = 0; i < 2000 && !condition.getAsBoolean(); i++) {
            Horloge.avancer(40);
            jeu.miseAJour();
        }
    }

    private static void titre(String texte) {
        System.out.println();
        System.out.println("--- " + texte);
    }

    private static void verifier(String description, boolean ok) {
        if (ok) {
            reussis++;
            System.out.println("[OK]     " + description);
        } else {
            echecs++;
            System.out.println("[ÉCHEC]  " + description);
        }
    }
}
