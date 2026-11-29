/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (BDD-1 à BDD-4).
 * Classe interne au package sql (pas publique) : elle ne fait pas partie du contrat.
 */
package sql;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import moteur.Carte;

/**
 * Petites méthodes communes à toutes les classes du package sql, pour ne pas
 * réécrire dix fois le même code : exécuter une requête avec des « ? »,
 * lire un nombre ou un texte, afficher une erreur.
 * <p>
 * Toutes les requêtes passent par des PreparedStatement fermés automatiquement
 * (try-with-resources). Aucune erreur SQL ne remonte : elle est affichée dans la
 * console et la méthode renvoie -1 ou null.
 */
final class OutilsSQL {

    private OutilsSQL() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * Exécute un INSERT, UPDATE ou DELETE.
     *
     * @param quoi nom de la méthode appelante, pour le message d'erreur
     * @param requete requête avec des « ? »
     * @param valeurs valeurs des « ? », dans l'ordre (null = valeur NULL)
     * @return nombre de lignes touchées, ou -1 en cas d'erreur
     */
    static int executer(String quoi, String requete, Object... valeurs) {
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return -1;
        }
        try (PreparedStatement ps = connexion.prepareStatement(requete)) {
            remplir(ps, valeurs);
            return ps.executeUpdate();
        } catch (SQLException e) {
            signaler(quoi, e);
            return -1;
        }
    }

    /**
     * Exécute un INSERT et renvoie la clé créée par AUTO_INCREMENT.
     *
     * @param quoi nom de la méthode appelante, pour le message d'erreur
     * @param requete requête INSERT avec des « ? »
     * @param valeurs valeurs des « ? », dans l'ordre
     * @return la clé générée, ou -1 en cas d'erreur
     */
    static int inserer(String quoi, String requete, Object... valeurs) {
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return -1;
        }
        try (PreparedStatement ps = connexion.prepareStatement(requete, Statement.RETURN_GENERATED_KEYS)) {
            remplir(ps, valeurs);
            ps.executeUpdate();
            try (ResultSet cles = ps.getGeneratedKeys()) {
                return cles.next() ? cles.getInt(1) : -1;
            }
        } catch (SQLException e) {
            signaler(quoi, e);
            return -1;
        }
    }

    /**
     * Lit un nombre : la première colonne de la première ligne du résultat.
     *
     * @param quoi nom de la méthode appelante, pour le message d'erreur
     * @param requete requête SELECT avec des « ? »
     * @param valeurs valeurs des « ? », dans l'ordre
     * @return le nombre lu, ou -1 si aucune ligne ou en cas d'erreur
     */
    static int lireEntier(String quoi, String requete, Object... valeurs) {
        String texte = lireTexte(quoi, requete, valeurs);
        if (texte == null) {
            return -1;
        }
        try {
            return Integer.parseInt(texte);
        } catch (NumberFormatException e) {
            System.err.println("Erreur SQL (" + quoi + ") : nombre attendu, lu « " + texte + " »");
            return -1;
        }
    }

    /**
     * Lit un texte : la première colonne de la première ligne du résultat.
     *
     * @param quoi nom de la méthode appelante, pour le message d'erreur
     * @param requete requête SELECT avec des « ? »
     * @param valeurs valeurs des « ? », dans l'ordre
     * @return le texte lu, ou null si aucune ligne ou en cas d'erreur
     */
    static String lireTexte(String quoi, String requete, Object... valeurs) {
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return null;
        }
        try (PreparedStatement ps = connexion.prepareStatement(requete)) {
            remplir(ps, valeurs);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        } catch (SQLException e) {
            signaler(quoi, e);
            return null;
        }
    }

    /**
     * Remplace les « ? » d'une requête par les valeurs, dans l'ordre.
     * Les seules valeurs null du jeu sont des identifiants (Integer) : setNull(..., INTEGER).
     *
     * @param ps requête préparée
     * @param valeurs valeurs des « ? »
     * @throws SQLException si une valeur ne peut pas être placée
     */
    static void remplir(PreparedStatement ps, Object... valeurs) throws SQLException {
        for (int i = 0; i < valeurs.length; i++) {
            if (valeurs[i] == null) {
                ps.setNull(i + 1, Types.INTEGER);
            } else {
                ps.setObject(i + 1, valeurs[i]);
            }
        }
    }

    /**
     * Crée une carte du moteur à partir de la ligne courante d'un résultat
     * qui contient les colonnes id_carte, nom, famille et valeur.
     *
     * @param rs résultat placé sur une ligne
     * @return la carte, ou null si son nom est inconnu du moteur
     * @throws SQLException si une colonne manque
     */
    static Carte lireCarte(ResultSet rs) throws SQLException {
        String nom = rs.getString("nom");
        try {
            return Carte.creer(rs.getInt("id_carte"), nom, rs.getString("famille"), rs.getInt("valeur"));
        } catch (IllegalArgumentException e) {
            System.err.println("Carte ignorée : « " + nom + " » est inconnue du moteur (" + e.getMessage() + ")");
            return null;
        }
    }

    /**
     * Coupe un texte trop long pour sa colonne (la base refuserait de l'enregistrer).
     *
     * @param texte texte à enregistrer (peut être null)
     * @param taille nombre maximum de caractères de la colonne
     * @return le texte, coupé à « taille » caractères si besoin
     */
    static String couper(String texte, int taille) {
        if (texte == null || texte.length() <= taille) {
            return texte;
        }
        return texte.substring(0, taille);
    }

    /**
     * Affiche une erreur SQL dans la console, sans arrêter le jeu.
     *
     * @param quoi nom de la méthode où l'erreur est arrivée
     * @param e erreur
     */
    static void signaler(String quoi, SQLException e) {
        System.err.println("Erreur SQL (" + quoi + ") : " + e.getMessage());
    }
}
