package creature;

import math.Vec2;

/**
 * Un point matériel de la créature.
 *
 * <p>Le cycle d'un pas de simulation est toujours le même :
 * <ol>
 *   <li>on accumule les forces via {@link #addForce};</li>
 *   <li>{@link #integrate} transforme ces forces en vitesse puis en déplacement ;</li>
 *   <li>les contraintes ({@link Link#correctLength}, {@link #collide}) corrigent les positions ;</li>
 *   <li>{@link #syncVelocity} recalcule la vitesse à partir du déplacement réellement effectué.</li>
 * </ol>
 * La dernière étape est ce qui empêche un node de « pousser » indéfiniment contre une
 * contrainte : sa vitesse reflète toujours son mouvement réel, pas son mouvement souhaité.
 */
public class Node {

    public static final double DEFAULT_RADIUS = 12.5;

    private double x;
    private double y;
    private double vx;
    private double vy;

    /** Forces accumulées pendant le pas courant, remises à zéro par {@link #integrate}. */
    private double fx;
    private double fy;

    /** Position avant intégration, mémorisée pour recalculer la vitesse après les contraintes. */
    private double prevX;
    private double prevY;

    private final double radius;

    public Node(double x, double y) {
        this(x, y, DEFAULT_RADIUS);
    }

    public Node(double x, double y, double radius) {
        if (radius <= 0) {
            throw new IllegalArgumentException("Le rayon d'un node doit être strictement positif : " + radius);
        }
        this.x = x;
        this.y = y;
        this.prevX = x;
        this.prevY = y;
        this.radius = radius;
    }

    public void addForce(double forceX, double forceY) {
        this.fx += forceX;
        this.fy += forceY;
    }

    /**
     * Intégrateur d'Euler semi-implicite. Tout est exprimé par seconde : la simulation
     * ne dépend donc plus du framerate.
     *
     * @param dt             durée du pas, en secondes
     * @param velocityRetained fraction de la vitesse conservée après une seconde
     *                         (0.05 = il n'en reste que 5 % au bout d'une seconde)
     */
    public void integrate(double dt, double velocityRetained) {
        prevX = x;
        prevY = y;

        // masse implicite de 1 : accélération = force
        vx += fx * dt;
        vy += fy * dt;
        fx = 0;
        fy = 0;

        // amortissement exponentiel : indépendant de la taille du pas
        double damping = Math.pow(velocityRetained, dt);
        vx *= damping;
        vy *= damping;

        x += vx * dt;
        y += vy * dt;
    }

    /** Recale la vitesse sur le déplacement réel, contraintes comprises. */
    public void syncVelocity(double dt) {
        if (dt <= 0) return;
        vx = (x - prevX) / dt;
        vy = (y - prevY) / dt;
    }

    /** Sépare deux nodes qui se chevauchent, en les repoussant à parts égales. */
    public void collide(Node other) {
        double dx = other.x - this.x;
        double dy = other.y - this.y;

        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist == 0) return; // parfaitement superposés : aucune direction de séparation

        double minDist = this.radius + other.radius;
        if (dist >= minDist) return;

        double diff = (minDist - dist) / dist;
        double offsetX = dx * diff * 0.5;
        double offsetY = dy * diff * 0.5;

        this.x -= offsetX;
        this.y -= offsetY;
        other.x += offsetX;
        other.y += offsetY;
    }

    public double distanceTo(Node other) {
        double dx = other.x - this.x;
        double dy = other.y - this.y;
        return Math.sqrt(dx * dx + dy * dy);
    }

    public void translate(double dx, double dy) {
        this.x += dx;
        this.y += dy;
    }

    public Vec2 position() {
        return new Vec2(x, y);
    }

    public Vec2 velocity() {
        return new Vec2(vx, vy);
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getVx() { return vx; }
    public double getVy() { return vy; }
    public double getRadius() { return radius; }

    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setVx(double vx) { this.vx = vx; }
    public void setVy(double vy) { this.vy = vy; }
}
