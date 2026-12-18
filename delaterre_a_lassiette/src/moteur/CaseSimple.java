/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

/**
 * Case sans effet. Dans la Cuisine, certaines montrent une étape de la recette
 * (laver, couper, cuire, dresser) : c'est seulement un décor.
 */
public class CaseSimple extends Case {

    private final String etape;

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     * @param etape "LAVER", "COUPER", "CUIRE", "DRESSER", "ENTREE" ou "-" (aucune)
     */
    public CaseSimple(Zone zone, int index, int x, int y, String etape) {
        super(zone, index, x, y);
        this.etape = etape == null ? "-" : etape;
    }

    @Override
    public String getNomIcone() {
        switch (etape) {
            case "LAVER":
                return "laver";
            case "COUPER":
                return "couper";
            case "CUIRE":
                return "cuire";
            case "DRESSER":
                return "dresser";
            default:
                return null;
        }
    }

    @Override
    public String getEtiquette() {
        switch (etape) {
            case "LAVER":
                return "Laver";
            case "COUPER":
                return "Couper";
            case "CUIRE":
                return "Cuire";
            case "DRESSER":
                return "Dresser";
            case "ENTREE":
                return "Entrée de la cuisine";
            default:
                return "Case";
        }
    }

    @Override
    public String getDescription() {
        return getNomIcone() == null ? "Case sans effet." : getEtiquette() + " : une étape de ta recette (sans effet).";
    }
}
