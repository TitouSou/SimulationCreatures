package moteur;

import creature.Creature;
import creature.Link;
import creature.Node;
import creature.Pose;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

import java.util.ArrayList;
import java.util.List;

/**
 * Point d'entrée JavaFX : construit le monde, branche les entrées souris et fait tourner
 * la boucle. Toute la physique vit dans {@link World} et {@link Creature}.
 */
public class Main extends Application {

    private static final double WINDOW_WIDTH = 1280;
    private static final double WINDOW_HEIGHT = 720;

    private double lastMouseX;
    private double lastMouseY;

    @Override
    public void start(Stage stage) {
        World world = new World();
        world.add(createDemoCreature());

        Canvas canvas = new Canvas(WINDOW_WIDTH, WINDOW_HEIGHT);
        Camera camera = new Camera(WINDOW_WIDTH, WINDOW_HEIGHT);
        Renderer renderer = new Renderer(canvas.getGraphicsContext2D(), camera);

        installMouseControls(canvas, camera);

        new AnimationTimer() {
            private long lastTime = -1;

            @Override
            public void handle(long now) {
                if (lastTime < 0) {
                    lastTime = now; // première frame : aucun temps écoulé à rattraper
                }
                double elapsed = (now - lastTime) / 1_000_000_000.0;
                lastTime = now;

                world.advance(elapsed);
                renderer.render(world);
            }
        }.start();

        stage.setTitle("Simulation de créatures aquatiques");
        stage.setScene(new Scene(new StackPane(canvas)));
        stage.show();
    }

    private void installMouseControls(Canvas canvas, Camera camera) {
        canvas.setOnMousePressed(e -> {
            lastMouseX = e.getX();
            lastMouseY = e.getY();
        });

        canvas.setOnMouseDragged(e -> {
            camera.move((lastMouseX - e.getX()) / camera.getZoom(),
                        (e.getY() - lastMouseY) / camera.getZoom());
            lastMouseX = e.getX();
            lastMouseY = e.getY();
        });

        canvas.setOnScroll(e -> camera.zoomBy(e.getDeltaY() > 0 ? 1.1 : 0.9));
    }

    /** Petite créature de démonstration : un triangle qui replie et déplie ses deux bras. */
    private static Creature createDemoCreature() {
        List<Node> nodes = new ArrayList<>();
        nodes.add(new Node(0, 40));
        nodes.add(new Node(-45, 0));
        nodes.add(new Node(45, 0));

        List<Link> links = new ArrayList<>();
        links.add(new Link(nodes.get(0), nodes.get(1)));
        links.add(new Link(nodes.get(0), nodes.get(2)));

        List<Pose> poses = List.of(
                Pose.fromNodes(nodes),
                Pose.of(0, 40, -30, -30, 30, -30));

        return new Creature(nodes, links, 2.0, poses);
    }

    public static void main(String[] args) {
        launch();
    }
}
