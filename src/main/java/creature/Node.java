package creature;

import math.Vec2;

/**
 * Un point matériel de la créature.
 *
 * <p>Le cycle d'un pas de simulation est toujours le même :
 * <ol>
 *   <li>on accumule les forces musculaires via {@link #addForce} et la traînée via
 *       {@link #addDrag};</li>
 *   <li>{@link #integrate} transforme ces forces en vitesse puis en déplacement ;</li>
 *   <li>les contraintes ({@link Link#correctLength}, {@link #collide}) corrigent les positions ;</li>
 *   <li>{@link #syncVelocity} recalcule la vitesse à partir du déplacement réellement effectué.</li>
 * </ol>
 * La dernière étape est ce qui empêche un node de « pousser » indéfiniment contre une
 * contrainte : sa vitesse reflète toujours son mouvement réel, pas son mouvement souhaité.
 */
public class Node {

    public static final double DEFAULT_RADIUS = 12.5;

    /**
     * Coefficient de traînée d'un node. Volontairement faible : un node est une
     * articulation noyée dans le corps, pas une palette. Sa traînée ne fait que freiner,
     * elle ne propulse jamais — à 1.0 elle divisait la vitesse de nage par deux et demi.
     */
    public static final double DEFAULT_DRAG_COEFFICIENT = 0.2;

    /**
     * Masse par unité de surface. La masse d'un node en découle : un node deux fois plus
     * gros est quatre fois plus lourd, comme un vrai disque.
     *
     * <p>Sans masse cohérente avec la taille, la traînée (qui dépend du rayon) écrase les
     * muscles et la créature reste figée.
     */
    public static final double DEFAULT_AREA_DENSITY = 1.0;

    private double x;
    private double y;
    private double vx;
    private double vy;

    /** Forces musculaires accumulées pendant le pas courant, remises à zéro par {@link #integrate}. */
    private double fx;
    private double fy;

    /**
     * Traînée accumulée pendant le pas courant, tenue à part des forces musculaires :
     * elle est plafonnée au moment de l'intégration, ce que les autres forces ne sont pas.
     */
    private double dragFx;
    private double dragFy;

    /** Position avant intégration, mémorisée pour recalculer la vitesse après les contraintes. */
    private double prevX;
    private double prevY;

    private final double radius;
    private final double mass;
    private final double inverseMass;
    private double dragCoefficient = DEFAULT_DRAG_COEFFICIENT;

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
        this.mass = DEFAULT_AREA_DENSITY * Math.PI * radius * radius;
        this.inverseMass = 1.0 / this.mass;
    }

    public void addForce(double forceX, double forceY) {
        this.fx += forceX;
        this.fy += forceY;
    }

    public void addDragForce(double forceX, double forceY) {
        this.dragFx += forceX;
        this.dragFy += forceY;
    }

    /**
     * Traînée quadratique isotrope du node, vu comme un disque.
     *
     * <p>Elle ne produit aucune poussée : elle ne fait que freiner. C'est la résistance
     * parasite des articulations, à garder faible devant celle des links, qui eux
     * propulsent.
     *
     * @param density densité du milieu
     */
    public void addDrag(double density) {
        double speed = Math.sqrt(vx * vx + vy * vy);
        if (speed == 0) return;

        // en 2D, la « surface » exposée d'un disque est son diamètre
        double coefficient = 0.5 * density * dragCoefficient * (2 * radius);
        addDragForce(-coefficient * speed * vx, -coefficient * speed * vy);
    }

    /**
     * Intégrateur d'Euler semi-implicite. Tout est exprimé par seconde : la simulation
     * ne dépend donc pas du framerate.
     *
     * <p>La traînée est appliquée séparément des autres forces, et son impulsion est
     * plafonnée : au pire elle annule la vitesse, jamais elle ne l'inverse. Sans ce
     * plafond, une traînée quadratique forte fait diverger un intégrateur explicite —
     * ce qui arriverait tôt ou tard avec des créatures générées aléatoirement.
     *
     * @param dt durée du pas, en secondes
     */
    public void integrate(double dt) {
        prevX = x;
        prevY = y;

        vx += fx * inverseMass * dt;
        vy += fy * inverseMass * dt;
        fx = 0;
        fy = 0;

        double impulseX = dragFx * inverseMass * dt;
        double impulseY = dragFy * inverseMass * dt;
        dragFx = 0;
        dragFy = 0;

        double impulse = Math.sqrt(impulseX * impulseX + impulseY * impulseY);
        if (impulse > 0) {
            double speed = Math.sqrt(vx * vx + vy * vy);
            if (impulse > speed) {
                double scale = speed / impulse;
                impulseX *= scale;
                impulseY *= scale;
            }
        }
        vx += impulseX;
        vy += impulseY;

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

        // répartition selon l'inverse des masses : un node lourd bouge moins.
        // C'est aussi ce qui garantit que la correction ne déplace pas le centre de masse.
        double weightSum = this.inverseMass + other.inverseMass;
        if (weightSum == 0) return;

        double diff = (minDist - dist) / dist;
        double offsetX = dx * diff;
        double offsetY = dy * diff;

        double thisShare = this.inverseMass / weightSum;
        double otherShare = other.inverseMass / weightSum;

        this.x -= offsetX * thisShare;
        this.y -= offsetY * thisShare;
        other.x += offsetX * otherShare;
        other.y += offsetY * otherShare;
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
    public double getMass() { return mass; }
    public double getInverseMass() { return inverseMass; }
    public double getDragCoefficient() { return dragCoefficient; }

    public void setDragCoefficient(double dragCoefficient) {
        if (dragCoefficient < 0) {
            throw new IllegalArgumentException("Le coefficient de traînée ne peut pas être négatif : " + dragCoefficient);
        }
        this.dragCoefficient = dragCoefficient;
    }

    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setVx(double vx) { this.vx = vx; }
    public void setVy(double vy) { this.vy = vy; }
}
