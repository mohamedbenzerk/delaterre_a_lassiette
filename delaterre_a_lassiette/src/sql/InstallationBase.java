/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevBDD (V2-14).
 */
package sql;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Installe (ou remet à zéro) la base du jeu en exécutant les deux scripts du dépôt :
 * docs/sql/creation_base.sql puis docs/sql/donnees_base.sql.
 * <p>
 * À lancer une fois sur le serveur de l'école (réseau de l'école, bd.properties rempli) :
 * clic droit sur ce fichier, puis « Run File ». Le programme demande de taper OUI,
 * car toutes les tables sont effacées puis recréées.
 */
public final class InstallationBase {

    private static final String[] SCRIPTS = {"creation_base.sql", "donnees_base.sql"};
    private static final String[] DOSSIERS = {"../docs/sql", "docs/sql"};

    private InstallationBase() {
        // Programme seul : pas d'objet.
    }

    /**
     * Exécute les deux scripts après confirmation.
     *
     * @param args "--oui" pour ne pas poser la question (tests)
     */
    public static void main(String[] args) {
        Path dossier = trouverDossier();
        if (dossier == null) {
            System.err.println("Scripts introuvables : lancer depuis le dossier du projet NetBeans (docs/sql à côté).");
            return;
        }
        System.out.println("Cette opération EFFACE toutes les tables du jeu puis les recrée avec les données de la version 2.");
        System.out.println("Scripts : " + dossier.toAbsolutePath().normalize());
        if (!(args.length > 0 && "--oui".equals(args[0]))) {
            System.out.print("Tape OUI puis Entrée pour continuer : ");
            Scanner clavier = new Scanner(System.in, StandardCharsets.UTF_8.name());
            if (!clavier.hasNextLine() || !"OUI".equals(clavier.nextLine().trim())) {
                System.out.println("Annulé : rien n'a été modifié.");
                return;
            }
        }
        Connection connexion = ConnexionBD.get();
        if (connexion == null) {
            System.err.println("Pas de connexion : vérifier bd.properties et le réseau de l'école.");
            return;
        }
        try {
            for (String script : SCRIPTS) {
                int n = executer(connexion, dossier.resolve(script));
                System.out.println("[OK] " + script + " : " + n + " instructions exécutées.");
            }
            System.out.println("Base prête. Lancer ensuite sql.TestSQL pour vérifier (40 tests).");
        } catch (IOException | SQLException e) {
            System.err.println("[ÉCHEC] " + e.getMessage());
        } finally {
            ConnexionBD.fermer();
        }
    }

    private static Path trouverDossier() {
        for (String nom : DOSSIERS) {
            Path p = Paths.get(nom);
            if (Files.isRegularFile(p.resolve(SCRIPTS[0])) && Files.isRegularFile(p.resolve(SCRIPTS[1]))) {
                return p;
            }
        }
        return null;
    }

    /**
     * Exécute un script : une instruction se termine par un point-virgule en fin de ligne ;
     * ce qui suit « -- » sur une ligne est un commentaire.
     *
     * @return nombre d'instructions exécutées
     */
    private static int executer(Connection connexion, Path script) throws IOException, SQLException {
        int n = 0;
        try (Statement requete = connexion.createStatement()) {
            for (String instruction : decouper(Files.readAllLines(script, StandardCharsets.UTF_8))) {
                if (requete.execute(instruction)) {
                    try (ResultSet resultat = requete.getResultSet()) {
                        while (resultat.next()) {
                            System.out.println("       " + resultat.getMetaData().getColumnLabel(1) + " = " + resultat.getString(1));
                        }
                    }
                }
                n++;
            }
        }
        return n;
    }

    /**
     * Enlève un commentaire « -- … » en fin de ligne (sauf à l'intérieur d'un texte entre apostrophes).
     */
    private static String sansCommentaire(String ligne) {
        boolean dansTexte = false;
        for (int i = 0; i < ligne.length(); i++) {
            char c = ligne.charAt(i);
            if (c == '\'') {
                dansTexte = !dansTexte;
            } else if (!dansTexte && c == '-' && i + 1 < ligne.length() && ligne.charAt(i + 1) == '-') {
                return ligne.substring(0, i);
            }
        }
        return ligne;
    }

    private static List<String> decouper(List<String> lignes) {
        List<String> instructions = new ArrayList<>();
        StringBuilder courante = new StringBuilder();
        for (String ligne : lignes) {
            String propre = sansCommentaire(ligne).trim();
            if (propre.isEmpty()) {
                continue;
            }
            courante.append(propre).append('\n');
            if (propre.endsWith(";")) {
                String texte = courante.toString().trim();
                instructions.add(texte.substring(0, texte.length() - 1));
                courante.setLength(0);
            }
        }
        String reste = courante.toString().trim();
        if (!reste.isEmpty()) {
            instructions.add(reste);
        }
        return instructions;
    }
}
