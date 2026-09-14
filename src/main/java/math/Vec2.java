package math;

/**
 * Vecteur 2D immuable. Sert partout où on a besoin d'un simple couple (x, y) :
 * offsets de pose, coordonnées écran, forces... sans détourner {@link creature.Node},
 * qui est un corps physique (il a une vitesse, un rayon, des forces accumulées).
 */
public record Vec2(double x, double y) {

    public static final Vec2 ZERO = new Vec2(0, 0);

    public Vec2 plus(Vec2 other) {
        return new Vec2(x + other.x, y + other.y);
    }

    public Vec2 minus(Vec2 other) {
        return new Vec2(x - other.x, y - other.y);
    }

    public Vec2 scale(double factor) {
        return new Vec2(x * factor, y * factor);
    }

    public double length() {
        return Math.sqrt(x * x + y * y);
    }
}
