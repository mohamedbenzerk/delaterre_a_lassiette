/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Propriétaire de ce fichier : DevIG_MONSTER (IG-1 à IG-4).
 * Signatures publiques fixées par docs/CONTRAT_CODE.md : ne pas les changer sans DevMO.
 */
package moteur;

/**
 * Le Sanglier, monstre de la Ferme (Version 1) : il fait reculer la cible de 2 cases.
 * <p>
 * Règle choisie le 23/11 (à valider par le PO) : le Sanglier ne vole plus d'ingrédient.
 * Avec le vol, le dernier joueur resté dans la Ferme perdait ses ingrédients presque
 * à chaque tour et la partie ne finissait pas (simulations : des centaines de tours).
 */
public class Sanglier extends Monstre {

    /** Nombre de cases de recul. */
    public static final int RECUL = 2;

    /**
     * Crée le Sanglier à sa place de repos.
     *
     * @param xRepos abscisse de repos en pixels
     * @param yRepos ordonnée de repos en pixels
     */
    public Sanglier(int xRepos, int yRepos) {
        super(Zone.FERME, xRepos, yRepos, "resources/sprites/sanglier.png");
    }

    @Override
    public String getType() {
        return "SANGLIER";
    }

    /**
     * La cible recule de 2 cases, sauf si un Épouvantail la protège.
     * Le message du journal est écrit par Jeu, qui compare la cible avant et après.
     *
     * @param cible pion visé
     * @param jeu la partie en cours
     */
    @Override
    public void agir(Pion cible, Jeu jeu) {
        if (cible.getToursEpouvantail() == 0) {
            cible.reculer(RECUL);
        }
    }
}
