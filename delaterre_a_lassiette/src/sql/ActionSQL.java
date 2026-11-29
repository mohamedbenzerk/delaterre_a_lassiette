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
 * Accès à la table ACTION : journal de la partie et synchronisation des postes.
 * <p>
 * Un PC écrit une action avec ajouter ; les autres la retrouvent avec lireDepuis
 * en donnant le numéro de la dernière action qu'ils ont déjà lue.
 */
public class ActionSQL {

    /** Longueur maximum du texte (colonne texte VARCHAR(255)). */
    private static final int TAILLE_TEXTE = 255;

    /**
     * Écrit une action dans le journal (date = maintenant).
     *
     * @param idPartie partie
     * @param numTour numéro du tour
     * @param idPionAuteur pion qui joue (null pour le monstre)
     * @param type CARTE, MONSTRE, PASSE, INFO ou FIN
     * @param idCarte carte jouée (ou null)
     * @param idPionCible pion visé (ou null)
     * @param texte message du journal
     */
    public void ajouter(int idPartie, int numTour, Integer idPionAuteur, String type,
            Integer idCarte, Integer idPionCible, String texte) {
        // Les Integer null deviennent NULL en base (setNull(..., Types.INTEGER) dans OutilsSQL.remplir).
        OutilsSQL.executer("ActionSQL.ajouter",
                "INSERT INTO ACTION (id_partie, num_tour, id_pion_auteur, type, id_carte, id_pion_cible,"
                + " texte, date_action) VALUES (?, ?, ?, ?, ?, ?, ?, NOW())",
                idPartie, numTour, idPionAuteur, type, idCarte, idPionCible, OutilsSQL.couper(texte, TAILLE_TEXTE));
    }

    /**
     * Lit les actions plus récentes que la dernière déjà vue (appelée toutes les 0,5 s).
     *
     * @param idPartie partie
     * @param idDerniereAction dernière action déjà lue (0 pour tout lire)
     * @return les nouvelles actions, de la plus ancienne à la plus récente ; liste vide en cas d'erreur
     */
    public List<LigneAction> lireDepuis(int idPartie, int idDerniereAction) {
        List<LigneAction> actions = new ArrayList<>();
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return actions;
        }
        String requete = "SELECT id_action, num_tour, type, id_pion_auteur, id_carte, id_pion_cible, texte"
                + " FROM ACTION WHERE id_partie = ? AND id_action > ? ORDER BY id_action";
        try (PreparedStatement ps = connexion.prepareStatement(requete)) {
            ps.setInt(1, idPartie);
            ps.setInt(2, idDerniereAction);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    actions.add(new LigneAction(
                            rs.getInt("id_action"),
                            rs.getInt("num_tour"),
                            rs.getString("type"),
                            lireEntierOuNull(rs, "id_pion_auteur"),
                            lireEntierOuNull(rs, "id_carte"),
                            lireEntierOuNull(rs, "id_pion_cible"),
                            rs.getString("texte")));
                }
            }
        } catch (SQLException e) {
            OutilsSQL.signaler("ActionSQL.lireDepuis", e);
            return new ArrayList<>();
        }
        return actions;
    }

    /**
     * Lit une colonne qui peut être NULL : getInt renverrait 0, on veut null.
     *
     * @param rs résultat placé sur une ligne
     * @param colonne nom de la colonne
     * @return la valeur, ou null si la case est NULL
     * @throws SQLException si la colonne n'existe pas
     */
    private static Integer lireEntierOuNull(ResultSet rs, String colonne) throws SQLException {
        int valeur = rs.getInt(colonne);
        return rs.wasNull() ? null : valeur;
    }
}
