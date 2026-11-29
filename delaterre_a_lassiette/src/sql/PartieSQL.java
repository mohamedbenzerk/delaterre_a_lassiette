/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (BDD-1 à BDD-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Accès à la table PARTIE (et création des pions quand on crée ou rejoint une partie).
 */
public class PartieSQL {

    /** Couleur des pions selon leur ordre : 1 = BLEU (hôte), 2 = ROUGE, 3 = VERT, 4 = JAUNE. */
    private static final String[] COULEURS = {"BLEU", "ROUGE", "VERT", "JAUNE"};
    /** Longueur maximum du nom d'une partie (colonne nom VARCHAR(40)). */
    private static final int TAILLE_NOM = 40;

    /**
     * Crée une partie en attente et le pion de l'hôte (ordre 1, BLEU, case Départ).
     * Les deux INSERT sont faits ensemble (transaction) : pas de partie sans hôte.
     *
     * @param nom nom de la partie
     * @param idJoueurHote joueur qui crée la partie
     * @return id_partie, ou -1 en cas d'erreur
     */
    public int creer(String nom, int idJoueurHote) {
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return -1;
        }
        try {
            connexion.setAutoCommit(false);
            int idPartie = OutilsSQL.inserer("PartieSQL.creer",
                    "INSERT INTO PARTIE (nom, etat, ordre_courant, num_tour, date_creation)"
                    + " VALUES (?, 'ATTENTE', 1, 1, NOW())", raccourcir(nom));
            int idPion = idPartie < 0 ? -1 : creerPion(idPartie, idJoueurHote, 1);
            if (idPion < 0) {
                connexion.rollback();
                return -1;
            }
            connexion.commit();
            return idPartie;
        } catch (SQLException e) {
            OutilsSQL.signaler("PartieSQL.creer", e);
            annuler(connexion);
            return -1;
        } finally {
            remettreAutoCommit(connexion);
        }
    }

    /**
     * Liste les parties que l'on peut encore rejoindre (état ATTENTE).
     *
     * @return les parties en attente : {id_partie, nom, nb_joueurs} ; liste vide en cas d'erreur
     */
    public List<String[]> listerEnAttente() {
        List<String[]> parties = new ArrayList<>();
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return parties;
        }
        String requete = "SELECT p.id_partie, p.nom, COUNT(pi.id_pion) AS nb_joueurs"
                + " FROM PARTIE p LEFT JOIN PION pi ON pi.id_partie = p.id_partie"
                + " WHERE p.etat = 'ATTENTE'"
                + " GROUP BY p.id_partie, p.nom"
                + " ORDER BY p.id_partie";
        try (PreparedStatement ps = connexion.prepareStatement(requete);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                parties.add(new String[]{
                    String.valueOf(rs.getInt("id_partie")),
                    rs.getString("nom"),
                    String.valueOf(rs.getInt("nb_joueurs"))});
            }
        } catch (SQLException e) {
            OutilsSQL.signaler("PartieSQL.listerEnAttente", e);
            return new ArrayList<>();
        }
        return parties;
    }

    /**
     * Ajoute un joueur à la partie (ordre libre suivant).
     * Si le joueur est déjà dans la partie, renvoie simplement son pion.
     *
     * @param idPartie partie
     * @param idJoueur joueur
     * @return id_pion, ou -1 si la partie est pleine, déjà lancée, ou en cas d'erreur
     */
    public int rejoindre(int idPartie, int idJoueur) {
        int idPion = getIdPion(idPartie, idJoueur);
        if (idPion >= 0) {
            return idPion;
        }
        if (!"ATTENTE".equals(getEtat(idPartie))) {
            return -1;
        }
        int nbPions = OutilsSQL.lireEntier("PartieSQL.rejoindre",
                "SELECT COUNT(*) FROM PION WHERE id_partie = ?", idPartie);
        if (nbPions < 0 || nbPions >= COULEURS.length) {
            return -1;
        }
        // Si un autre joueur prend la même place au même moment, la contrainte
        // UNIQUE (id_partie, ordre) refuse cet INSERT : on renvoie -1.
        return creerPion(idPartie, idJoueur, nbPions + 1);
    }

    /**
     * @param idPartie partie
     * @param idJoueur joueur
     * @return id_pion du joueur dans cette partie, ou -1 s'il n'y est pas
     */
    public int getIdPion(int idPartie, int idJoueur) {
        return OutilsSQL.lireEntier("PartieSQL.getIdPion",
                "SELECT id_pion FROM PION WHERE id_partie = ? AND id_joueur = ?", idPartie, idJoueur);
    }

    /**
     * @param idPartie partie
     * @return ATTENTE, CHOIX_RECETTE, EN_COURS ou TERMINEE ; null en cas d'erreur
     */
    public String getEtat(int idPartie) {
        return OutilsSQL.lireTexte("PartieSQL.getEtat",
                "SELECT etat FROM PARTIE WHERE id_partie = ?", idPartie);
    }

    /**
     * @param idPartie partie
     * @param etat ATTENTE, CHOIX_RECETTE, EN_COURS ou TERMINEE
     */
    public void setEtat(int idPartie, String etat) {
        OutilsSQL.executer("PartieSQL.setEtat",
                "UPDATE PARTIE SET etat = ? WHERE id_partie = ?", etat, idPartie);
    }

    /**
     * @param idPartie partie
     * @return ordre du joueur dont c'est le tour (1 à 4), 0 pendant le tour du monstre,
     *         -1 en cas d'erreur (jamais 0 : 0 veut dire « tour du monstre »)
     */
    public int getOrdreCourant(int idPartie) {
        return OutilsSQL.lireEntier("PartieSQL.getOrdreCourant",
                "SELECT ordre_courant FROM PARTIE WHERE id_partie = ?", idPartie);
    }

    /**
     * @param idPartie partie
     * @return numéro du tour en cours, ou -1 en cas d'erreur
     */
    public int getNumTour(int idPartie) {
        return OutilsSQL.lireEntier("PartieSQL.getNumTour",
                "SELECT num_tour FROM PARTIE WHERE id_partie = ?", idPartie);
    }

    /**
     * Donne la main au joueur suivant (0 = tour du monstre).
     *
     * @param idPartie partie
     * @param ordreSuivant ordre du joueur suivant
     * @param numTour numéro du tour
     */
    public void passerTour(int idPartie, int ordreSuivant, int numTour) {
        OutilsSQL.executer("PartieSQL.passerTour",
                "UPDATE PARTIE SET ordre_courant = ?, num_tour = ? WHERE id_partie = ?",
                ordreSuivant, numTour, idPartie);
    }

    /**
     * Crée un pion sur la case Départ (zone FERME, case 0 : valeurs par défaut de la table).
     *
     * @param idPartie partie
     * @param idJoueur joueur
     * @param ordre ordre de jeu (1 à 4), qui donne aussi la couleur
     * @return id_pion, ou -1 en cas d'erreur
     */
    private int creerPion(int idPartie, int idJoueur, int ordre) {
        return OutilsSQL.inserer("PartieSQL.creerPion",
                "INSERT INTO PION (id_joueur, id_partie, couleur, ordre, zone, index_case)"
                + " VALUES (?, ?, ?, ?, 'FERME', 0)",
                idJoueur, idPartie, COULEURS[ordre - 1], ordre);
    }

    /**
     * @param nom nom saisi
     * @return le nom sans espaces autour, coupé à 40 caractères ("Partie" s'il est vide)
     */
    private static String raccourcir(String nom) {
        String texte = nom == null || nom.isBlank() ? "Partie" : nom.trim();
        return OutilsSQL.couper(texte, TAILLE_NOM);
    }

    /**
     * Annule la transaction en cours (après une erreur).
     *
     * @param connexion connexion utilisée
     */
    private static void annuler(Connection connexion) {
        try {
            connexion.rollback();
        } catch (SQLException e) {
            OutilsSQL.signaler("PartieSQL.annuler", e);
        }
    }

    /**
     * Revient au mode normal : chaque requête est enregistrée tout de suite.
     *
     * @param connexion connexion utilisée
     */
    private static void remettreAutoCommit(Connection connexion) {
        try {
            connexion.setAutoCommit(true);
        } catch (SQLException e) {
            OutilsSQL.signaler("PartieSQL.remettreAutoCommit", e);
        }
    }
}
