/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (BDD-1 à BDD-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package sql;

import java.util.List;
import moteur.Carte;
import moteur.Ingredient;
import moteur.Pion;
import moteur.Recette;
import moteur.Zone;

/**
 * Tests de la base en console (demandé par le cours à la première séance).
 * <p>
 * Trois façons de le lancer :
 * <ul>
 * <li>sans argument : tous les tests BDD-1 à BDD-4, puis les données de test sont effacées ;</li>
 * <li>{@code ecrire} : crée une partie « Test réseau » et y écrit une action toutes les 2 s ;</li>
 * <li>{@code ecouter N} : sur un autre PC, affiche les actions de la partie N dès qu'elles arrivent.</li>
 * </ul>
 */
public class TestSQL {

    /** Préfixe des pseudos de test (effacés à la fin). */
    private static final String PREFIXE = "test_";
    /** Durée des modes ecrire / ecouter, en millisecondes. */
    private static final long DUREE_RESEAU = 60_000;

    private static int nbReussis;
    private static int nbRates;

    /**
     * Lance les tests de la base.
     *
     * @param args aucun, "ecrire", ou "ecouter" suivi du numéro de partie
     */
    public static void main(String[] args) {
        if (ConnexionBD.get() == null) {
            System.out.println("ÉCHEC : connexion impossible (vérifier bd.properties et le pilote dans lib/).");
            return;
        }
        try {
            if (args.length >= 1 && "ecrire".equals(args[0])) {
                ecrire();
            } else if (args.length >= 2 && "ecouter".equals(args[0])) {
                ecouter(Integer.parseInt(args[1]));
            } else {
                lancerTousLesTests();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            ConnexionBD.fermer();
        }
    }

    // ----------------------------------------------------------- tests automatiques

    /**
     * Enchaîne les tests BDD-1 à BDD-4 sur une partie de test, puis l'efface.
     */
    private static void lancerTousLesTests() {
        System.out.println("=== BDD-1 : données de base");
        testerDonneesDeBase();
        String pseudo = PREFIXE + (System.currentTimeMillis() % 1_000_000);
        System.out.println("=== BDD-2 : joueur, partie, pion");
        int idHote = new JoueurSQL().connecter(pseudo);
        verifier("connecter crée le joueur", idHote > 0);
        verifier("connecter retrouve le même joueur", new JoueurSQL().connecter(pseudo) == idHote);
        int idPartie = new PartieSQL().creer("Partie de test", idHote);
        verifier("creer renvoie un id_partie", idPartie > 0);
        int idPion = new PartieSQL().getIdPion(idPartie, idHote);
        try {
            testerPartie(idPartie, idHote, idPion, pseudo);
            testerPosition(idPartie, idPion);
            System.out.println("=== BDD-3 : tour, actions, main");
            testerTour(idPartie);
            testerActions(idPartie, idPion);
            testerMain(idPartie, idPion);
            System.out.println("=== BDD-4 : recette, inventaire, monstres, fin");
            testerRecetteEtInventaire(idPartie, idPion);
            testerMonstres(idPartie);
            testerFin(idPartie, idHote, pseudo);
        } finally {
            nettoyer(idPartie, pseudo);
        }
        System.out.println("=== Bilan : " + nbReussis + " réussis, " + nbRates + " ratés");
    }

    /**
     * BDD-1 : les recettes et les cartes sont bien dans la base.
     */
    private static void testerDonneesDeBase() {
        List<Recette> recettes = new RecetteSQL().listerRecettes();
        verifier("4 recettes", recettes.size() == 4);
        boolean quatreIngredients = !recettes.isEmpty();
        for (Recette recette : recettes) {
            quatreIngredients &= recette.getIngredients().size() == 4;
        }
        verifier("4 ingrédients par recette", quatreIngredients);
        verifier("36 cartes dans le catalogue", new CarteSQL().catalogue().size() == 36);
    }

    /**
     * BDD-2 et BDD-4 : liste des parties, rejoindre (ordre, couleur, partie pleine).
     */
    private static void testerPartie(int idPartie, int idHote, int idPion, String pseudo) {
        PartieSQL partieSQL = new PartieSQL();
        verifier("le pion de l'hôte existe", idPion > 0);
        verifier("la partie est en ATTENTE", "ATTENTE".equals(partieSQL.getEtat(idPartie)));
        verifier("la partie est listée avec 1 joueur", nbJoueursListes(idPartie).equals("1"));
        verifier("l'hôte qui rejoint retrouve son pion", partieSQL.rejoindre(idPartie, idHote) == idPion);
        for (int numero = 2; numero <= 4; numero++) {
            int idJoueur = new JoueurSQL().connecter(pseudo + "_" + numero);
            verifier("le joueur " + numero + " rejoint", partieSQL.rejoindre(idPartie, idJoueur) > 0);
        }
        int idCinquieme = new JoueurSQL().connecter(pseudo + "_5");
        verifier("5e joueur refusé (partie pleine)", partieSQL.rejoindre(idPartie, idCinquieme) == -1);
        List<Pion> pions = new PionSQL().listerPions(idPartie);
        verifier("4 pions", pions.size() == 4);
        verifier("couleurs BLEU, ROUGE, VERT, JAUNE", pions.size() == 4
                && "BLEU".equals(pions.get(0).getCouleur()) && "JAUNE".equals(pions.get(3).getCouleur()));
    }

    /**
     * BDD-2 : changer la case d'un pion puis relire la valeur dans la base.
     */
    private static void testerPosition(int idPartie, int idPion) {
        Pion pion = chercherPion(idPartie, idPion);
        pion.setPosition(Zone.ROUTE, 3);
        pion.setScore(42);
        pion.setProtegeCarte(true);
        new PionSQL().sauvegarder(pion);
        Pion relu = chercherPion(idPartie, idPion);
        verifier("case relue : ROUTE 3", relu.getZone() == Zone.ROUTE && relu.getIndexCase() == 3);
        verifier("score et bouclier relus", relu.getScore() == 42 && relu.isProtegeCarte());
    }

    /**
     * BDD-3 : ordre_courant (0 = monstre) et num_tour ; -1 en cas d'erreur.
     */
    private static void testerTour(int idPartie) {
        PartieSQL partieSQL = new PartieSQL();
        verifier("au début : ordre 1, tour 1",
                partieSQL.getOrdreCourant(idPartie) == 1 && partieSQL.getNumTour(idPartie) == 1);
        partieSQL.passerTour(idPartie, 0, 2);
        verifier("ordre_courant 0 accepté (monstre)", partieSQL.getOrdreCourant(idPartie) == 0);
        verifier("num_tour = 2", partieSQL.getNumTour(idPartie) == 2);
        verifier("partie inconnue : -1 et pas 0", partieSQL.getOrdreCourant(-1) == -1);
    }

    /**
     * BDD-3 : une action écrite est relue, avec les colonnes NULL lues comme null.
     */
    private static void testerActions(int idPartie, int idPion) {
        ActionSQL actionSQL = new ActionSQL();
        actionSQL.ajouter(idPartie, 2, idPion, "CARTE", 1, null, "Test : Avance 1 — Bœuf récolté");
        actionSQL.ajouter(idPartie, 2, null, "MONSTRE", null, idPion, "x".repeat(300));
        List<LigneAction> lues = actionSQL.lireDepuis(idPartie, 0);
        verifier("2 actions relues", lues.size() == 2);
        if (lues.size() == 2) {
            verifier("accents conservés", lues.get(0).texte.contains("Bœuf"));
            verifier("auteur NULL relu comme null", lues.get(1).idPionAuteur == null);
            verifier("texte trop long coupé à 255", lues.get(1).texte.length() == 255);
            verifier("lireDepuis ne renvoie que les nouvelles",
                    actionSQL.lireDepuis(idPartie, lues.get(1).idAction).isEmpty());
        }
    }

    /**
     * BDD-3 : réécrire la main comme le moteur (retirer 1 à 3 puis poser) et la relire.
     */
    private static void testerMain(int idPartie, int idPion) {
        CarteSQL carteSQL = new CarteSQL();
        int[] cartes = {2, 2, 10};
        for (int fois = 0; fois < 2; fois++) {
            for (int emplacement = 1; emplacement <= 3; emplacement++) {
                carteSQL.retirerDeMain(idPion, emplacement);
            }
            for (int i = 0; i < cartes.length; i++) {
                carteSQL.poserDansMain(idPion, i + 1, cartes[i]);
            }
        }
        List<Carte> main = chercherPion(idPartie, idPion).getMain();
        verifier("main relue : 3 cartes", main.size() == 3);
        verifier("deux fois Avance 2 puis Épouvantail", main.size() == 3
                && main.get(0).getId() == 2 && main.get(1).getId() == 2 && main.get(2).getId() == 10);
    }

    /**
     * BDD-4 : recette choisie et ingrédient récolté, qui doit être l'objet de la recette.
     */
    private static void testerRecetteEtInventaire(int idPartie, int idPion) {
        PionSQL pionSQL = new PionSQL();
        pionSQL.setRecette(idPion, 1);
        pionSQL.setPret(idPion, true);
        pionSQL.ajouterIngredient(idPion, 9);
        Pion pion = chercherPion(idPartie, idPion);
        verifier("recette relue : Tajine", pion.getRecette() != null && "Tajine".equals(pion.getRecette().getNom()));
        verifier("prêt relu", pion.isPret());
        verifier("inventaire relu : Agneau", pion.getInventaire().size() == 1
                && "Agneau".equals(pion.getInventaire().get(0).getNom()));
        if (pion.getRecette() != null && !pion.getInventaire().isEmpty()) {
            Ingredient deLaRecette = pion.getRecette().trouver(pion.getInventaire().get(0));
            verifier("même objet que l'ingrédient de la recette", deLaRecette == pion.getInventaire().get(0));
        }
        pionSQL.retirerIngredient(idPion, 9);
        verifier("ingrédient retiré", chercherPion(idPartie, idPion).getInventaire().isEmpty());
    }

    /**
     * BDD-4 : les 3 monstres créés une seule fois, puis position enregistrée.
     */
    private static void testerMonstres(int idPartie) {
        MonstreSQL monstreSQL = new MonstreSQL();
        monstreSQL.initialiser(idPartie);
        monstreSQL.initialiser(idPartie);
        verifier("3 monstres (pas de doublon)", OutilsSQL.lireEntier("TestSQL",
                "SELECT COUNT(*) FROM MONSTRE WHERE id_partie = ?", idPartie) == 3);
        monstreSQL.sauvegarder(idPartie, "TEMPETE", "ROUTE", 5);
        verifier("Tempête relue en ROUTE 5", OutilsSQL.lireEntier("TestSQL",
                "SELECT index_case FROM MONSTRE WHERE id_partie = ? AND type = 'TEMPETE' AND zone = 'ROUTE'",
                idPartie) == 5);
    }

    /**
     * BDD-4 : partie lancée (plus personne ne rejoint) puis statistiques du gagnant.
     */
    private static void testerFin(int idPartie, int idHote, String pseudo) {
        PartieSQL partieSQL = new PartieSQL();
        partieSQL.setEtat(idPartie, "EN_COURS");
        verifier("état EN_COURS", "EN_COURS".equals(partieSQL.getEtat(idPartie)));
        verifier("partie lancée absente de la liste", nbJoueursListes(idPartie).isEmpty());
        int idRetard = new JoueurSQL().connecter(pseudo + "_6");
        verifier("rejoindre une partie lancée : -1", partieSQL.rejoindre(idPartie, idRetard) == -1);
        new JoueurSQL().enregistrerResultat(idHote, 1);
        verifier("1 partie et 1 victoire", OutilsSQL.lireTexte("TestSQL",
                "SELECT CONCAT(nb_parties, '/', nb_victoires) FROM JOUEUR WHERE id_joueur = ?", idHote)
                .equals("1/1"));
    }

    // ----------------------------------------------------------- test entre deux PC

    /**
     * Mode « ecrire » : crée une partie et y écrit une action toutes les 2 secondes.
     *
     * @throws InterruptedException si le programme est arrêté
     */
    private static void ecrire() throws InterruptedException {
        String pseudo = PREFIXE + "reseau";
        int idJoueur = new JoueurSQL().connecter(pseudo);
        int idPartie = new PartieSQL().creer("Test réseau", idJoueur);
        System.out.println("Partie " + idPartie + " créée. Sur l'autre PC : TestSQL ecouter " + idPartie);
        try {
            long fin = System.currentTimeMillis() + DUREE_RESEAU;
            for (int numero = 1; System.currentTimeMillis() < fin; numero++) {
                new ActionSQL().ajouter(idPartie, numero, null, "INFO", null, null, "Message n°" + numero);
                System.out.println("Écrit : Message n°" + numero);
                Thread.sleep(2000);
            }
        } finally {
            nettoyer(idPartie, pseudo);
        }
    }

    /**
     * Mode « ecouter » : relit la base toutes les 0,5 s, comme le jeu.
     *
     * @param idPartie partie à écouter
     * @throws InterruptedException si le programme est arrêté
     */
    private static void ecouter(int idPartie) throws InterruptedException {
        System.out.println("J'écoute la partie " + idPartie + " pendant " + DUREE_RESEAU / 1000 + " s...");
        int derniere = 0;
        long fin = System.currentTimeMillis() + DUREE_RESEAU;
        while (System.currentTimeMillis() < fin) {
            for (LigneAction action : new ActionSQL().lireDepuis(idPartie, derniere)) {
                System.out.println("Reçu (action " + action.idAction + ") : " + action.texte);
                derniere = action.idAction;
            }
            Thread.sleep(500);
        }
    }

    // ----------------------------------------------------------- outils du test

    /**
     * Affiche OK ou ÉCHEC pour une vérification et compte le résultat.
     */
    private static void verifier(String nom, boolean reussi) {
        System.out.println((reussi ? "  OK     " : "  ÉCHEC  ") + nom);
        if (reussi) {
            nbReussis++;
        } else {
            nbRates++;
        }
    }

    /**
     * @return le nombre de joueurs affiché pour cette partie dans la salle d'attente, ou "" si absente
     */
    private static String nbJoueursListes(int idPartie) {
        for (String[] ligne : new PartieSQL().listerEnAttente()) {
            if (ligne[0].equals(String.valueOf(idPartie))) {
                return ligne[2];
            }
        }
        return "";
    }

    /**
     * @return le pion relu dans la base (arrête le test s'il n'existe pas)
     */
    private static Pion chercherPion(int idPartie, int idPion) {
        for (Pion pion : new PionSQL().listerPions(idPartie)) {
            if (pion.getId() == idPion) {
                return pion;
            }
        }
        throw new IllegalStateException("Pion " + idPion + " introuvable dans la partie " + idPartie);
    }

    /**
     * Efface la partie de test (pions, monstres et actions partent avec, ON DELETE CASCADE)
     * et les joueurs créés par ce test (leur pseudo commence par « pseudo »).
     */
    private static void nettoyer(int idPartie, String pseudo) {
        OutilsSQL.executer("TestSQL.nettoyer", "DELETE FROM PARTIE WHERE id_partie = ?", idPartie);
        OutilsSQL.executer("TestSQL.nettoyer", "DELETE FROM JOUEUR WHERE pseudo LIKE ?", pseudo + "%");
        System.out.println("Données de test effacées.");
    }
}
