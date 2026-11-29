/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (BDD-1 à BDD-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package sql;

/**
 * Accès à la table JOUEUR.
 */
public class JoueurSQL {

    /** Longueur maximum d'un pseudo (colonne pseudo VARCHAR(30)). */
    private static final int TAILLE_PSEUDO = 30;

    /**
     * Connecte un joueur : le crée s'il n'existe pas.
     *
     * @param pseudo pseudo saisi
     * @return id_joueur, ou -1 si le pseudo est vide ou en cas d'erreur
     */
    public int connecter(String pseudo) {
        if (pseudo == null || pseudo.isBlank() || pseudo.trim().length() > TAILLE_PSEUDO) {
            System.err.println("JoueurSQL.connecter : pseudo vide ou de plus de " + TAILLE_PSEUDO + " caractères.");
            return -1;
        }
        String nom = pseudo.trim();
        int id = chercher(nom);
        if (id < 0) {
            id = OutilsSQL.inserer("JoueurSQL.connecter", "INSERT INTO JOUEUR (pseudo) VALUES (?)", nom);
        }
        if (id < 0) {
            // Un autre PC a peut-être créé le même pseudo au même moment : on relit.
            id = chercher(nom);
        }
        return id;
    }

    /**
     * Met à jour les statistiques du joueur à la fin d'une partie :
     * une partie de plus, et une victoire de plus s'il est premier.
     *
     * @param idJoueur joueur
     * @param rang rang obtenu (1 à 4)
     */
    public void enregistrerResultat(int idJoueur, int rang) {
        int victoire = rang == 1 ? 1 : 0;
        OutilsSQL.executer("JoueurSQL.enregistrerResultat",
                "UPDATE JOUEUR SET nb_parties = nb_parties + 1, nb_victoires = nb_victoires + ? WHERE id_joueur = ?",
                victoire, idJoueur);
    }

    /**
     * @param pseudo pseudo exact
     * @return id_joueur, ou -1 s'il n'existe pas
     */
    private int chercher(String pseudo) {
        return OutilsSQL.lireEntier("JoueurSQL.connecter",
                "SELECT id_joueur FROM JOUEUR WHERE pseudo = ?", pseudo);
    }
}
