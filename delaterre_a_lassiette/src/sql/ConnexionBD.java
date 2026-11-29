/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (BDD-1 à BDD-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package sql;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Une seule connexion à la base pour tout le jeu (conseil du prof).
 * <p>
 * L'adresse, l'utilisateur et le mot de passe sont lus dans le fichier bd.properties,
 * à la racine du projet. Ce fichier n'est JAMAIS envoyé sur GitHub (dépôt public) :
 * copier bd.properties.exemple et le remplir.
 */
public final class ConnexionBD {

    /** Fichier des identifiants, à côté de build.xml (NetBeans lance le jeu depuis ce dossier). */
    private static final String FICHIER = "bd.properties";
    /** Temps maximum pour joindre le serveur, en secondes : le jeu ne reste pas bloqué. */
    private static final int DELAI_CONNEXION = 5;

    private static Connection connexion;

    private ConnexionBD() {
        // Classe utilitaire : pas d'objet.
    }

    /**
     * Ouvre la connexion au premier appel, puis renvoie toujours la même.
     * Si la connexion a été fermée, elle est rouverte.
     *
     * @return la connexion, ou null si la base n'est pas joignable
     */
    public static Connection get() {
        try {
            if (connexion == null || connexion.isClosed()) {
                connexion = ouvrir();
            }
        } catch (SQLException e) {
            System.err.println("Base de données injoignable : " + e.getMessage());
            connexion = null;
        }
        return connexion;
    }

    /**
     * Ferme la connexion (à la fermeture du jeu).
     */
    public static void fermer() {
        try {
            if (connexion != null) {
                connexion.close();
                connexion = null;
            }
        } catch (SQLException e) {
            System.err.println("Erreur à la fermeture de la base : " + e.getMessage());
        }
    }

    /**
     * Lit bd.properties puis ouvre une nouvelle connexion.
     *
     * @return la connexion, ou null si le fichier est absent ou incomplet
     * @throws SQLException si le serveur refuse la connexion ou ne répond pas
     */
    private static Connection ouvrir() throws SQLException {
        Properties config = lireConfiguration();
        if (config == null) {
            return null;
        }
        String url = config.getProperty("url");
        if (url == null || url.isBlank()) {
            System.err.println("Fichier " + FICHIER + " : la ligne url= est vide.");
            return null;
        }
        DriverManager.setLoginTimeout(DELAI_CONNEXION);
        return DriverManager.getConnection(url.trim(),
                config.getProperty("utilisateur", "").trim(),
                config.getProperty("motdepasse", ""));
    }

    /**
     * @return le contenu de bd.properties, ou null si le fichier ne peut pas être lu
     */
    private static Properties lireConfiguration() {
        Properties config = new Properties();
        // Lecture en UTF-8 : un mot de passe avec accent reste correct.
        try (Reader entree = new InputStreamReader(new FileInputStream(FICHIER), StandardCharsets.UTF_8)) {
            config.load(entree);
            return config;
        } catch (IOException e) {
            System.err.println("Fichier " + FICHIER + " introuvable à la racine du projet"
                    + " (copier bd.properties.exemple et le remplir) : " + e.getMessage());
            return null;
        }
    }
}
