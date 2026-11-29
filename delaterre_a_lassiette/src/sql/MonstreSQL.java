/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (BDD-1 à BDD-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package sql;

/**
 * Accès à la table MONSTRE.
 * <p>
 * Le moteur enregistre le monstre sous le nom de la zone où il attaque :
 * SANGLIER (Ferme), TEMPETE (Route) ou RAT (Cuisine). Il y a donc un monstre
 * de chaque type par partie.
 */
public class MonstreSQL {

    /** Les monstres d'une partie et leur zone de départ : {type, zone}. */
    private static final String[][] MONSTRES = {
        {"SANGLIER", "FERME"}, {"TEMPETE", "ROUTE"}, {"RAT", "CUISINE"}
    };

    /**
     * Crée les monstres de la partie (Sanglier, Tempête, Rat), case 0 de leur zone,
     * seulement s'ils n'existent pas déjà (on peut appeler la méthode deux fois).
     *
     * @param idPartie partie
     */
    public void initialiser(int idPartie) {
        for (String[] monstre : MONSTRES) {
            // Grâce à UNIQUE (id_partie, type), un monstre déjà créé n'est pas recréé.
            OutilsSQL.executer("MonstreSQL.initialiser",
                    "INSERT INTO MONSTRE (id_partie, type, zone, index_case) VALUES (?, ?, ?, 0)"
                    + " ON DUPLICATE KEY UPDATE id_monstre = id_monstre",
                    idPartie, monstre[0], monstre[1]);
        }
    }

    /**
     * Enregistre la position du monstre de ce type (il est créé s'il n'existait pas).
     *
     * @param idPartie partie
     * @param type SANGLIER, TEMPETE ou RAT
     * @param zone FERME, ROUTE ou CUISINE
     * @param indexCase position du monstre
     */
    public void sauvegarder(int idPartie, String type, String zone, int indexCase) {
        OutilsSQL.executer("MonstreSQL.sauvegarder",
                "INSERT INTO MONSTRE (id_partie, type, zone, index_case) VALUES (?, ?, ?, ?)"
                + " ON DUPLICATE KEY UPDATE zone = ?, index_case = ?",
                idPartie, type, zone, indexCase, zone, indexCase);
    }
}
