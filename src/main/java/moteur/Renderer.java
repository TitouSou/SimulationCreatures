package moteur;

import creature.Creature;
import creature.Link;
import creature.Node;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import math.Vec2;

/** Dessine un {@link World} vu par une {@link Camera}. Ne modifie jamais la simulation. */
public class Renderer {

    private static final double LINK_WORLD_WIDTH = 10;
    private static final Color LINK_COLOR = Color.BLACK;
    private static final Color NODE_COLOR = Color.RED;


    private final GraphicsContext gc;
    private final Camera camera;

    public Renderer(GraphicsContext gc, Camera camera) {
        this.gc = gc;
        this.camera = camera;
    }

    public void render(World world) {
        double width = camera.getViewportWidth();
        double height = camera.getViewportHeight();

        gc.clearRect(0, 0, width, height);

        gc.setStroke(LINK_COLOR);
        gc.setLineWidth(LINK_WORLD_WIDTH * camera.getZoom());
        for (Creature creature : world.getCreatures()) {
            for (Link l : creature.getLinks()) {
                Vec2 a = camera.worldToScreen(l.getNode1().getX(), l.getNode1().getY());
                Vec2 b = camera.worldToScreen(l.getNode2().getX(), l.getNode2().getY());
                gc.strokeLine(a.x(), a.y(), b.x(), b.y());
            }
        }

        gc.setFill(NODE_COLOR);
        for (Creature creature : world.getCreatures()) {
            for (Node n : creature.getNodes()) {
                Vec2 screen = camera.worldToScreen(n.getX(), n.getY());
                double size = n.getRadius() * 2 * camera.getZoom();
                gc.fillOval(screen.x() - size / 2, screen.y() - size / 2, size, size);
            }
        }
    }
}
