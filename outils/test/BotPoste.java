import moteur.*;
import sql.*;
import java.nio.file.*;
import java.util.*;

/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Outil de test (pas dans le jeu) : voir outils/LISEZMOI.md.
 */

/**
 * Un « PC » joué par un robot, pour tester une partie en réseau sans 4 personnes.
 * Arguments : role (hote ou invite), pseudo, dossier d'échange, graine du hasard, [nombre de joueurs].
 * L'hôte crée la partie et écrit son numéro dans dossier/partie.txt ; les invités le lisent et rejoignent.
 * À la fin, chaque robot affiche le classement et écrit son journal : il doit être le même sur tous les postes.
 */
public class BotPoste {
    public static void main(String[] a) throws Exception {
        String role = a[0], pseudo = a[1]; Path dossier = Paths.get(a[2]); long graine = Long.parseLong(a[3]);
        Random bot = new Random(graine);
        Son.setMuet(true);
        Horloge.modeTest(true);
        int idJoueur = new JoueurSQL().connecter(pseudo);
        PartieSQL partieSQL = new PartieSQL(); PionSQL pionSQL = new PionSQL();
        int idPartie, idPion;
        Path fichier = dossier.resolve("partie.txt");
        if (role.equals("hote")) {
            idPartie = partieSQL.creer("Partie test", idJoueur);
            idPion = partieSQL.getIdPion(idPartie, idJoueur);
            Files.writeString(fichier, String.valueOf(idPartie));
        } else {
            while (!Files.exists(fichier)) Thread.sleep(100);
            Thread.sleep(200);
            idPartie = Integer.parseInt(Files.readString(fichier).trim());
            idPion = partieSQL.rejoindre(idPartie, idJoueur);
        }
        pionSQL.setPret(idPion, true);
        if (role.equals("hote")) {
            while (true) {
                List<Pion> ps = pionSQL.listerPions(idPartie);
                if (ps.size() == Integer.parseInt(a.length > 4 ? a[4] : "4") && ps.stream().allMatch(Pion::isPret)) break;
                Thread.sleep(200);
            }
            new MonstreSQL().initialiser(idPartie);
            partieSQL.setEtat(idPartie, "CHOIX_RECETTE");
        }
        while (!"CHOIX_RECETTE".equals(partieSQL.getEtat(idPartie)) && !"EN_COURS".equals(partieSQL.getEtat(idPartie))) Thread.sleep(200);
        int ordre = 0;
        for (Pion p : pionSQL.listerPions(idPartie)) if (p.getId() == idPion) ordre = p.getOrdre();
        pionSQL.setRecette(idPion, 1 + (ordre - 1) % 4);
        if (role.equals("hote")) {
            while (true) {
                List<Pion> ps = pionSQL.listerPions(idPartie);
                if (ps.stream().allMatch(p -> p.getRecette() != null)) break;
                Thread.sleep(200);
            }
            partieSQL.setEtat(idPartie, "EN_COURS");
        }
        while (!"EN_COURS".equals(partieSQL.getEtat(idPartie))) Thread.sleep(200);
        Jeu jeu = new Jeu(idPartie, idPion);
        long debut = System.currentTimeMillis(), dernierChangement = debut;
        String dernierEtat = "";
        int cartesJouees = 0, lancers = 0;
        while (!jeu.estTermine()) {
            if (jeu.estMonTour()) {
                Pion moi = jeu.getPionCourant();
                boolean joue = false;
                if (!jeu.carteDejaJouee() && !moi.getMain().isEmpty() && bot.nextInt(3) == 0) {
                    Carte c = moi.getMain().get(bot.nextInt(moi.getMain().size()));
                    List<Pion> cibles = jeu.getCiblesPossibles();
                    joue = jeu.jouerCarte(c, c.necessiteCible() ? cibles.get(bot.nextInt(cibles.size())) : null);
                    if (joue) cartesJouees++;
                }
                if (!joue && jeu.lancerDes()) lancers++;
            } else if (jeu.estEnChoix()) {
                jeu.choisirDe(jeu.arriveeAvecDe(0) >= jeu.arriveeAvecDe(1) ? 0 : 1);
            }
            Horloge.avancer(40);
            jeu.miseAJour();
            Thread.sleep(8);
            StringBuilder etat = new StringBuilder(jeu.getPhase() + "/" + jeu.getPionCourant().getOrdre() + "/" + jeu.getNumTour());
            for (Pion p : jeu.getPions()) etat.append(" ").append(p.getPosition());
            if (!etat.toString().equals(dernierEtat)) { dernierEtat = etat.toString(); dernierChangement = System.currentTimeMillis(); }
            if (System.currentTimeMillis() - dernierChangement > 45000) {
                System.out.println(pseudo + " BLOQUE etat=" + dernierEtat + " monTour=" + jeu.estMonTour() + " choix=" + jeu.estEnChoix() + " anim=" + jeu.animationEnCours());
                List<String> j = jeu.getJournal();
                for (String l : j.subList(Math.max(0, j.size() - 8), j.size())) System.out.println("   | " + l);
                System.exit(2);
            }
            if (System.currentTimeMillis() - debut > 600000) { System.out.println(pseudo + " TROP LONG"); System.exit(3); }
        }
        StringBuilder res = new StringBuilder();
        for (Pion p : jeu.getClassement()) res.append(p.getRang()).append(":").append(p.getPseudo()).append("@").append(p.getPosition()).append("(").append(p.getScore()).append(") ");
        List<String> j = jeu.getJournal();
        System.out.println(pseudo + " FIN tour=" + jeu.getNumTour() + " classement=" + res + " cartes=" + cartesJouees + " lancers=" + lancers
            + " journal=" + j.size() + " derniere=" + j.get(j.size() - 1).hashCode() + " duree=" + (System.currentTimeMillis() - debut) / 1000 + "s");
        Files.writeString(dossier.resolve("journal_" + pseudo + ".txt"), String.join("\n", j));
        System.exit(0);
    }
}
