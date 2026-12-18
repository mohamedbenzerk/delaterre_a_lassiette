/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * La pioche : on tire une carte au hasard parmi tous les exemplaires du catalogue
 * (table CARTE en réseau, fichier liste_cartes.txt en partie locale).
 */
public class Pioche {

    /** Liste des cartes pour la partie locale (même contenu que la table CARTE). */
    public static final String FICHIER_CARTES = "resources/cartes/liste_cartes.txt";

    private final List<Carte> catalogue;
    private final Random hasard;

    /**
     * @param catalogue toutes les cartes, avec leurs exemplaires (fourni par CarteSQL)
     */
    public Pioche(List<Carte> catalogue) {
        this(catalogue, new Random());
    }

    /**
     * @param catalogue toutes les cartes, avec leurs exemplaires
     * @param hasard générateur de hasard (fixé dans les tests)
     */
    public Pioche(List<Carte> catalogue, Random hasard) {
        this.catalogue = new ArrayList<>(catalogue);
        this.hasard = hasard;
    }

    /**
     * Crée la pioche de la partie locale à partir de liste_cartes.txt
     * (nom;famille;valeur;nb_exemplaires;effet). Les cartes sont numérotées
     * dans l'ordre du fichier, comme dans la table CARTE.
     *
     * @param hasard générateur de hasard
     * @return la pioche
     * @throws IllegalStateException si le fichier est absent ou mal écrit
     */
    public static Pioche creerPiocheLocale(Random hasard) {
        InputStream flux = Pioche.class.getClassLoader().getResourceAsStream(FICHIER_CARTES);
        if (flux == null) {
            throw new IllegalStateException("Fichier introuvable : src/" + FICHIER_CARTES);
        }
        List<Carte> cartes = new ArrayList<>();
        try (BufferedReader lecteur = new BufferedReader(new InputStreamReader(flux, StandardCharsets.UTF_8))) {
            String ligne;
            int id = 0;
            while ((ligne = lecteur.readLine()) != null) {
                ligne = ligne.trim();
                if (ligne.isEmpty() || ligne.startsWith("#")) {
                    continue;
                }
                String[] champs = ligne.split(";");
                id++;
                int valeur = Integer.parseInt(champs[2].trim());
                int exemplaires = Integer.parseInt(champs[3].trim());
                for (int i = 0; i < exemplaires; i++) {
                    cartes.add(Carte.creer(id, champs[0].trim(), champs[1].trim(), valeur));
                }
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Lecture impossible de " + FICHIER_CARTES + " : " + e.getMessage(), e);
        }
        return new Pioche(cartes, hasard);
    }

    /** @return nombre de cartes du catalogue (24) */
    public int taille() {
        return catalogue.size();
    }

    /**
     * Recrée une carte d'après son identifiant (pour rejouer une ligne de la table ACTION).
     *
     * @param id identifiant de la carte
     * @return une carte de cette sorte, ou null si l'identifiant est inconnu
     */
    public Carte creerCarte(int id) {
        for (Carte modele : catalogue) {
            if (modele.getId() == id) {
                return Carte.creer(modele.getId(), modele.getNom(), modele.getFamille(), modele.getValeur());
            }
        }
        return null;
    }

    /**
     * Tire une carte au hasard (une nouvelle carte, de la même sorte qu'un exemplaire du catalogue).
     *
     * @return la carte tirée, ou null si le catalogue est vide
     */
    public Carte tirer() {
        if (catalogue.isEmpty()) {
            return null;
        }
        Carte modele = catalogue.get(hasard.nextInt(catalogue.size()));
        return Carte.creer(modele.getId(), modele.getNom(), modele.getFamille(), modele.getValeur());
    }
}
