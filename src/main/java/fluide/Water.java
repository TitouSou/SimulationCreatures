package fluide;

/**
 * Le milieu aquatique. Il ne porte qu'une densité : l'eau est immobile, et c'est elle
 * seule qui freine les créatures et leur permet d'avancer.
 */
public class Water {

    public static final double DEFAULT_DENSITY = 1.0;

    private double density = DEFAULT_DENSITY;

    public double getDensity() {
        return density;
    }

    public void setDensity(double density) {
        if (density < 0) {
            throw new IllegalArgumentException("La densite ne peut pas etre negative : " + density);
        }
        this.density = density;
    }
}
