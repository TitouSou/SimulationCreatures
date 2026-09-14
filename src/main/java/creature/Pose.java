package creature;

import math.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Une forme cible que la créature cherche à prendre : la liste des offsets de chaque node
 * <b>par rapport au centre de masse de la pose</b>.
 *
 * <p>Le choix du centre de masse (et non d'un node « racine ») est ce qui garantit que la
 * somme des offsets vaut zéro, donc que les forces musculaires qui en découlent s'annulent.
 * Une créature ne peut alors pas se propulser toute seule : son déplacement ne pourra venir
 * que de son interaction avec l'eau, ce qui est exactement le comportement recherché.
 *
 * <p>Anciennement {@code Position} — renommé pour ne pas confondre « la pose de la créature »
 * et « la position d'un node ».
 */
public class Pose {

    private final List<Vec2> offsets;

    public Pose(List<Vec2> points) {
        if (points.isEmpty()) {
            throw new IllegalArgumentException("Une pose doit contenir au moins un point");
        }
        double centerX = 0;
        double centerY = 0;
        for (Vec2 p : points) {
            centerX += p.x();
            centerY += p.y();
        }
        centerX /= points.size();
        centerY /= points.size();

        List<Vec2> computed = new ArrayList<>(points.size());
        for (Vec2 p : points) {
            computed.add(new Vec2(p.x() - centerX, p.y() - centerY));
        }
        this.offsets = List.copyOf(computed);
    }

    /** Construit une pose à partir de la forme actuelle d'un ensemble de nodes. */
    public static Pose fromNodes(List<Node> nodes) {
        List<Vec2> points = new ArrayList<>(nodes.size());
        for (Node n : nodes) {
            points.add(n.position());
        }
        return new Pose(points);
    }

    /** Construit une pose depuis une suite de coordonnées x0, y0, x1, y1, ... */
    public static Pose of(double... coordinates) {
        if (coordinates.length % 2 != 0) {
            throw new IllegalArgumentException("Il faut un nombre pair de coordonnées");
        }
        List<Vec2> points = new ArrayList<>(coordinates.length / 2);
        for (int i = 0; i < coordinates.length; i += 2) {
            points.add(new Vec2(coordinates[i], coordinates[i + 1]));
        }
        return new Pose(points);
    }

    public Vec2 offset(int index) {
        return offsets.get(index);
    }

    public int size() {
        return offsets.size();
    }
}
