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
import moteur.Carte;

/**
 * Accès aux tables CARTE et MAIN.
 */
public class CarteSQL {

    /** Nombre de cartes dans la main d'un joueur (emplacements 1 à 3). */
    private static final int TAILLE_MAIN = 3;

    /**
     * Charge les 36 cartes (une par exemplaire), créées avec Carte.creer(...).
     *
     * @return le catalogue ; liste vide en cas d'erreur
     */
    public List<Carte> catalogue() {
        List<Carte> cartes = new ArrayList<>();
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            return cartes;
        }
        String requete = "SELECT id_carte, nom, famille, valeur, nb_exemplaires FROM CARTE ORDER BY id_carte";
        try (PreparedStatement ps = connexion.prepareStatement(requete);
                ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                for (int i = 0; i < rs.getInt("nb_exemplaires"); i++) {
                    Carte carte = OutilsSQL.lireCarte(rs);
                    if (carte != null) {
                        cartes.add(carte);
                    }
                }
            }
        } catch (SQLException e) {
            OutilsSQL.signaler("CarteSQL.catalogue", e);
            return new ArrayList<>();
        }
        return cartes;
    }

    /**
     * Pose une carte dans la main d'un joueur.
     *
     * @param idPion pion
     * @param emplacement 1 à 3
     * @param idCarte carte posée
     */
    public void poserDansMain(int idPion, int emplacement, int idCarte) {
        if (!estEmplacementValide(emplacement)) {
            return;
        }
        OutilsSQL.executer("CarteSQL.poserDansMain",
                "INSERT INTO MAIN (id_pion, emplacement, id_carte) VALUES (?, ?, ?)",
                idPion, emplacement, idCarte);
    }

    /**
     * Retire la carte d'un emplacement (ne fait rien si l'emplacement est déjà vide).
     *
     * @param idPion pion
     * @param emplacement 1 à 3
     */
    public void retirerDeMain(int idPion, int emplacement) {
        if (!estEmplacementValide(emplacement)) {
            return;
        }
        OutilsSQL.executer("CarteSQL.retirerDeMain",
                "DELETE FROM MAIN WHERE id_pion = ? AND emplacement = ?", idPion, emplacement);
    }

    /**
     * @param emplacement emplacement demandé
     * @return vrai s'il est entre 1 et 3 (sinon message dans la console)
     */
    private static boolean estEmplacementValide(int emplacement) {
        if (emplacement < 1 || emplacement > TAILLE_MAIN) {
            System.err.println("CarteSQL : emplacement " + emplacement + " invalide (1 à " + TAILLE_MAIN + ").");
            return false;
        }
        return true;
    }
}
