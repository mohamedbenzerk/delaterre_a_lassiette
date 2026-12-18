/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.MultipleGradientPaint;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Le plateau : décor (tile mapping) et parcours unique Ferme → Route → Cuisine.
 * <p>
 * Les cases sont lues dans parcours.txt (zone;index;x;y;type;parametre). Elles sont
 * numérotées de deux façons : dans leur zone (comme dans la base : zone + index_case)
 * et sur tout le parcours (indice global, 0 = Départ).
 * <p>
 * Le décor et les cases ne bougent pas : ils sont dessinés une seule fois dans une image.
 */
public final class Plateau implements Dessinable {

    /** Largeur du plateau (et de la fenêtre de jeu), en pixels. */
    public static final int LARGEUR = 1280;
    /** Hauteur du plateau, en pixels. */
    public static final int HAUTEUR = 720;
    /** Cases du parcours. */
    public static final String FICHIER_PARCOURS = "resources/tilemap/parcours.txt";
    /** Carte du décor (numéros de tuiles). */
    public static final String FICHIER_CARTE = "resources/tilemap/carte_plateau.txt";
    /** Image des tuiles du décor. */
    public static final String FICHIER_TILESET = "resources/tilemap/tileset.png";

    private static final Color LUEUR = new Color(255, 236, 120);

    private final TileMap tileMap;
    private final List<Case> cases = new ArrayList<>();
    private final Map<Zone, Integer> debutZone = new EnumMap<>(Zone.class);
    private final Map<Zone, Integer> tailleZone = new EnumMap<>(Zone.class);
    private final Map<String, Ingredient> ingredients = creerIngredients();
    private final Map<String, Point> reposMonstres = new HashMap<>();
    private final BufferedImage image;

    /**
     * Charge le décor et le parcours, puis prépare l'image du plateau.
     *
     * @throws IllegalStateException si un fichier manque ou est mal écrit
     */
    public Plateau() {
        this.tileMap = new TileMap(FICHIER_CARTE, FICHIER_TILESET);
        chargerParcours();
        this.image = dessinerImage();
    }

    // ----------------------------------------------------------- parcours

    /** @return nombre total de cases */
    public int nbCases() {
        return cases.size();
    }

    /** @return indice global de l'Assiette (dernière case) */
    public int getIndexArrivee() {
        return cases.size() - 1;
    }

    /**
     * @param indexGlobal numéro sur le parcours
     * @return la case (bornée au parcours)
     */
    public Case getCase(int indexGlobal) {
        return cases.get(Math.max(0, Math.min(indexGlobal, cases.size() - 1)));
    }

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @return la case
     */
    public Case getCase(Zone zone, int index) {
        return getCase(indexGlobal(zone, index));
    }

    /** @return toutes les cases dans l'ordre du parcours (liste non modifiable) */
    public List<Case> getCases() {
        return Collections.unmodifiableList(cases);
    }

    /**
     * @param zone zone
     * @return nombre de cases de la zone
     */
    public int nbCases(Zone zone) {
        return tailleZone.getOrDefault(zone, 0);
    }

    /**
     * Convertit une position de la base (zone + index_case) en indice global.
     *
     * @param zone zone
     * @param index numéro dans la zone
     * @return indice global
     */
    public int indexGlobal(Zone zone, int index) {
        int taille = nbCases(zone);
        int borne = Math.max(0, Math.min(index, taille - 1));
        return debutZone.getOrDefault(zone, 0) + borne;
    }

    /**
     * Cherche la case sous la souris.
     *
     * @param x x dans le plateau
     * @param y y dans le plateau
     * @return la case, ou null
     */
    public Case caseSous(double x, double y) {
        for (Case c : cases) {
            if (Math.hypot(x - c.getX(), y - c.getY()) <= c.getRayon()) {
                return c;
            }
        }
        return null;
    }

    // ----------------------------------------------------------- ingrédients et monstres

    /**
     * @param code code de l'ingrédient, par exemple "CAROTTE"
     * @return l'ingrédient, ou null
     */
    public Ingredient getIngredient(String code) {
        return ingredients.get(code);
    }

    /** @return les 9 ingrédients du jeu */
    public Collection<Ingredient> getIngredients() {
        return Collections.unmodifiableCollection(ingredients.values());
    }

    /**
     * @param typeMonstre "SANGLIER", "TEMPETE" ou "RAT"
     * @return position de repos du monstre (centre), ou le centre du plateau
     */
    public Point getReposMonstre(String typeMonstre) {
        Point p = reposMonstres.get(typeMonstre);
        return p == null ? new Point(LARGEUR / 2, HAUTEUR / 2) : new Point(p);
    }

    /** @return le tile mapping du décor */
    public TileMap getTileMap() {
        return tileMap;
    }

    // ----------------------------------------------------------- rendu

    @Override
    public void rendu(Graphics2D contexte) {
        contexte.drawImage(image, 0, 0, null);
    }

    /** @return l'image complète du plateau (décor + cases), pour les écrans de menu */
    public BufferedImage getImage() {
        return image;
    }

    /**
     * Montre le chemin qu'un pion va suivre : petites lueurs sur les cases traversées
     * et un anneau qui pulse sur la case d'arrivée.
     *
     * @param g contexte
     * @param depuis case de départ (non comprise)
     * @param jusqua case d'arrivée
     * @param couleur couleur du joueur
     */
    public void dessinerChemin(Graphics2D g, int depuis, int jusqua, Color couleur) {
        double pulsation = 0.5 + 0.5 * Math.sin(Horloge.maintenant() / 140.0);
        int fin = Math.max(0, Math.min(jusqua, cases.size() - 1));
        int pas = fin >= depuis ? 1 : -1;
        for (int i = depuis + pas; i != fin; i += pas) {
            Case c = cases.get(i);
            g.setColor(new Color(255, 255, 255, 170));
            g.fill(new Ellipse2D.Double(c.getX() - 7, c.getY() - 7, 14, 14));
            g.setColor(couleur);
            g.fill(new Ellipse2D.Double(c.getX() - 4.5, c.getY() - 4.5, 9, 9));
        }
        Case arrivee = cases.get(fin);
        double r = arrivee.getRayon() + 6 + 4 * pulsation;
        g.setStroke(new BasicStroke(5f));
        g.setColor(new Color(LUEUR.getRed(), LUEUR.getGreen(), LUEUR.getBlue(), (int) (150 + 100 * pulsation)));
        g.draw(new Ellipse2D.Double(arrivee.getX() - r, arrivee.getY() - r, 2 * r, 2 * r));
        g.setStroke(new BasicStroke(2.5f));
        g.setColor(couleur);
        g.draw(new Ellipse2D.Double(arrivee.getX() - r + 4, arrivee.getY() - r + 4, 2 * r - 8, 2 * r - 8));
    }

    /**
     * Prépare l'image du plateau : décor, ombrage des bords, puis cases.
     *
     * @return l'image
     */
    private BufferedImage dessinerImage() {
        BufferedImage resultat = new BufferedImage(LARGEUR, HAUTEUR, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = resultat.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        tileMap.rendu(g);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(LARGEUR / 2.0, HAUTEUR / 2.0), LARGEUR * 0.72f,
                new float[]{0.55f, 1f}, new Color[]{new Color(0, 0, 0, 0), new Color(20, 30, 10, 95)},
                MultipleGradientPaint.CycleMethod.NO_CYCLE));
        g.fillRect(0, 0, LARGEUR, HAUTEUR);
        for (Case c : cases) {
            c.rendu(g);
        }
        g.dispose();
        return resultat;
    }

    // ----------------------------------------------------------- chargement

    /**
     * Les 9 ingrédients (mêmes identifiants que la table INGREDIENT).
     *
     * @return les ingrédients rangés par code ("CAROTTE", "POMME_DE_TERRE"…)
     */
    private static Map<String, Ingredient> creerIngredients() {
        Map<String, Ingredient> liste = new LinkedHashMap<>();
        Object[][] donnees = {
            {"Carotte", TypeIngredient.LEGUME}, {"Pomme de terre", TypeIngredient.LEGUME},
            {"Tomate", TypeIngredient.LEGUME}, {"Oignon", TypeIngredient.LEGUME},
            {"Courgette", TypeIngredient.LEGUME}, {"Blé", TypeIngredient.CEREALE},
            {"Bœuf", TypeIngredient.VIANDE}, {"Poulet", TypeIngredient.VIANDE},
            {"Agneau", TypeIngredient.VIANDE}
        };
        for (int i = 0; i < donnees.length; i++) {
            Ingredient ingredient = new Ingredient(i + 1, (String) donnees[i][0], (TypeIngredient) donnees[i][1]);
            liste.put(ingredient.getCode(), ingredient);
        }
        return liste;
    }

    /**
     * Lit parcours.txt : les cases (dans l'ordre du parcours) et la position de repos des monstres.
     */
    private void chargerParcours() {
        InputStream flux = getClass().getClassLoader().getResourceAsStream(FICHIER_PARCOURS);
        if (flux == null) {
            throw new IllegalStateException("Parcours introuvable : src/" + FICHIER_PARCOURS);
        }
        try (BufferedReader lecteur = new BufferedReader(new InputStreamReader(flux, StandardCharsets.UTF_8))) {
            String ligne;
            int numero = 0;
            while ((ligne = lecteur.readLine()) != null) {
                numero++;
                ligne = ligne.trim();
                if (ligne.isEmpty() || ligne.startsWith("#")) {
                    continue;
                }
                String[] champs = ligne.split(";");
                if ("MONSTRE".equals(champs[0])) {
                    reposMonstres.put(champs[1], new Point(Integer.parseInt(champs[3]), Integer.parseInt(champs[4])));
                } else {
                    ajouterCase(champs, numero);
                }
            }
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Lecture impossible de " + FICHIER_PARCOURS + " : " + e.getMessage(), e);
        }
        if (cases.isEmpty() || !(cases.get(cases.size() - 1) instanceof CaseArrivee)) {
            throw new IllegalStateException(FICHIER_PARCOURS + " : la dernière case doit être l'Assiette (ARRIVEE).");
        }
    }

    /**
     * Crée une case à partir d'une ligne zone;index;x;y;type;parametre.
     */
    private void ajouterCase(String[] champs, int numeroLigne) {
        if (champs.length < 6) {
            throw new IllegalArgumentException("ligne " + numeroLigne + " incomplète");
        }
        Zone zone = Zone.valueOf(champs[0]);
        int index = Integer.parseInt(champs[1]);
        int x = Integer.parseInt(champs[2]);
        int y = Integer.parseInt(champs[3]);
        String type = champs[4];
        String parametre = champs[5];
        if (index != nbCases(zone)) {
            throw new IllegalArgumentException("ligne " + numeroLigne + " : les cases de " + zone + " doivent se suivre");
        }
        Case nouvelle;
        switch (type) {
            case "DEPART":
                nouvelle = new CaseDepart(zone, index, x, y);
                break;
            case "INGREDIENT":
                Ingredient ingredient = ingredients.get(parametre);
                if (ingredient == null) {
                    throw new IllegalArgumentException("ligne " + numeroLigne + " : ingrédient inconnu " + parametre);
                }
                nouvelle = new CaseIngredient(zone, index, x, y, ingredient);
                break;
            case "PIOCHE":
                nouvelle = new CasePioche(zone, index, x, y);
                break;
            case "GRANGE":
                nouvelle = new CaseGrange(zone, index, x, y);
                break;
            case "EVENEMENT":
                nouvelle = CaseEvenement.creer(parametre, zone, index, x, y);
                break;
            case "ARRIVEE":
                nouvelle = new CaseArrivee(zone, index, x, y);
                break;
            default:
                nouvelle = new CaseSimple(zone, index, x, y, parametre);
                break;
        }
        if (!debutZone.containsKey(zone)) {
            debutZone.put(zone, cases.size());
        }
        tailleZone.merge(zone, 1, Integer::sum);
        nouvelle.setIndexGlobal(cases.size());
        cases.add(nouvelle);
    }
}
