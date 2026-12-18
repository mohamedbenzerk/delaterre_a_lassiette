/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package ig;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.util.List;
import moteur.Images;

/**
 * Les règles du jeu, en six petits blocs illustrés.
 */
public final class EcranRegles extends Ecran {

    private static final String[][] BLOCS = {
        {"arrivee", "Le but",
            "Ramasse les 4 ingrédients de ta recette dans la Ferme, traverse la Route en camion, "
            + "puis sois le premier à servir ton plat sur l'Assiette."},
        {"de", "Ton tour",
            "Tu peux jouer 1 carte. Ensuite lance les 2 dés et choisis celui que tu veux : "
            + "survole un dé pour voir la case d'arrivée. Un double te donne une carte."},
        {"carotte", "Les ingrédients",
            "Tu ramasses les ingrédients de ta recette en passant dessus (pas besoin de s'arrêter). "
            + "Tes ingrédients sont affichés sur ta fiche, en haut."},
        {"raccourci", "Les cases spéciales",
            "Pioche : +1 carte. Raccourci : +3 cases. Station : tu rejoues. "
            + "Bouchon : tu passes ton prochain tour. Boue : tu recules de 2."},
        {"pioche", "Les cartes (3 au plus)",
            "Rouge = attaque (Sécheresse, Panne, Vol, Appât). Bleu = défense (Bouclier, Épouvantail). "
            + "Jaune = bonus (Turbo : +2 à ton dé)."},
        {"sanglier", "Les monstres",
            "Après chaque tour, on lance le dé des monstres. Le Sanglier (Ferme), la Tempête (Route) "
            + "ou le Rat (Cuisine) attaque le plus avancé de sa zone : il recule."}
    };

    /**
     * @param fenetre la fenêtre du jeu
     */
    public EcranRegles(FenetreDeJeu fenetre) {
        super(fenetre);
        ajouter(new Bouton("Retour", null, Theme.VERT, Theme.LARGEUR / 2.0 - 110, 640, 220, 52, fenetre::fermerRegles));
    }

    @Override
    protected void toucheEnfoncee(int code) {
        if (code == KeyEvent.VK_ESCAPE) {
            fenetre.fermerRegles();
        }
    }

    @Override
    protected void dessiner(Graphics2D g) {
        Theme.fondMenu(g);
        Theme.texteContour(g, "Comment jouer ?", Theme.LARGEUR / 2.0, 78, Theme.titre(52f), Color.WHITE, Theme.BOIS_FONCE, 10f);
        Font titre = Theme.titre(22f);
        Font texte = Theme.texte(15.5f);
        for (int i = 0; i < BLOCS.length; i++) {
            double x = 70 + (i % 2) * 580;
            double y = 112 + (i / 2) * 172;
            Theme.panneau(g, x, y, 560, 156, 24, Theme.transparence(Theme.CREME, 245), Theme.CREME_FONCE);
            g.setColor(Theme.eclaircir(Theme.OR, 0.65));
            g.fillOval((int) x + 18, (int) y + 34, 86, 86);
            Images.dessinerIcone(g, BLOCS[i][0], x + 61, y + 77, 62);
            Theme.texte(g, BLOCS[i][1], x + 124, y + 40, titre, Theme.TEXTE);
            List<String> lignes = Theme.couper(g, BLOCS[i][2], texte, 410);
            for (int k = 0; k < lignes.size() && k < 5; k++) {
                Theme.texte(g, lignes.get(k), x + 124, y + 68 + k * 21, texte, Theme.TEXTE_DOUX);
            }
        }
    }
}
