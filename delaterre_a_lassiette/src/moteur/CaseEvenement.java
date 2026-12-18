/*
 * De la terre à l'assiette — projet INFO2 (SUPMICROTECH-ENSMM)
 * Version 2 : jeu de dés.
 */
package moteur;

import java.awt.Color;

/**
 * Case spéciale avec un effet quand on s'y arrête (Bouchon, Raccourci, Station, Boue).
 * Chaque sous-classe donne son icône, ses couleurs et son effet.
 * <p>
 * Règle : les effets ne s'enchaînent pas (une case atteinte grâce à un effet n'a pas d'effet).
 */
public abstract class CaseEvenement extends Case {

    private final Color anneau;
    private final Color fond;

    /**
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     * @param anneau couleur de l'anneau
     * @param fond couleur de l'intérieur
     */
    protected CaseEvenement(Zone zone, int index, int x, int y, Color anneau, Color fond) {
        super(zone, index, x, y);
        this.anneau = anneau;
        this.fond = fond;
    }

    /**
     * Crée la bonne case d'après le paramètre du fichier parcours.txt.
     *
     * @param type "BOUCHON", "RACCOURCI", "STATION" ou "BOUE"
     * @param zone zone
     * @param index numéro dans la zone
     * @param x centre x
     * @param y centre y
     * @return la case
     * @throws IllegalArgumentException si le type est inconnu
     */
    public static CaseEvenement creer(String type, Zone zone, int index, int x, int y) {
        switch (type) {
            case "BOUCHON":
                return new CaseBouchon(zone, index, x, y);
            case "RACCOURCI":
                return new CaseRaccourci(zone, index, x, y);
            case "STATION":
                return new CaseStation(zone, index, x, y);
            case "BOUE":
                return new CaseBoue(zone, index, x, y);
            default:
                throw new IllegalArgumentException("Événement inconnu : " + type);
        }
    }

    @Override
    public Color getCouleur() {
        return fond;
    }

    @Override
    public Color getCouleurAnneau() {
        return anneau;
    }
}
