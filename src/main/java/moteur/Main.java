package moteur;

import creature.Creature;
import creature.Link;
import creature.Node;
import creature.Pose;
import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import math.Vec2;

import java.util.ArrayList;
import java.util.List;

/**
 * Point d'entrée JavaFX : construit le monde, branche les entrées et fait tourner la
 * boucle. Toute la physique vit dans {@link World} et {@link Creature}.
 */
public class Main extends Application {

    private static final double WINDOW_WIDTH = 1280;
    private static final double WINDOW_HEIGHT = 720;

    private double lastMouseX;
    private double lastMouseY;

    /** La créature traverse l'écran en quelques secondes : sans suivi, on la perd aussitôt. */
    private boolean cameraFollows = true;

    @Override
    public void start(Stage stage) {
        World world = new World();
        Creature swimmer = createSwimmer();
        world.add(swimmer);

        // dix mutants du nageur, décalés vers le bas pour qu'on les distingue
        for (int i = 0; i < 10; i++) {
            Creature mutant = swimmer.mutation();
            mutant.translate(0, -150 * (i + 1));
            world.add(mutant);
        }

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
                if (cameraFollows && !world.getCreatures().isEmpty()) {
                    Vec2 center = world.getCreatures().get(0).centerOfMass();
                    camera.lookAt(center.x(), center.y());
                }
                renderer.render(world);
            }
        }.start();

        Scene scene = new Scene(new StackPane(canvas));
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.C) {
                cameraFollows = !cameraFollows;
            }
        });

        stage.setTitle("Simulation de créatures aquatiques — C : suivre la créature, glisser : déplacer la vue");
        stage.setScene(scene);
        stage.show();
        canvas.requestFocus();
    }

    private void installMouseControls(Canvas canvas, Camera camera) {
        canvas.setOnMousePressed(e -> {
            lastMouseX = e.getX();
            lastMouseY = e.getY();
        });

        canvas.setOnMouseDragged(e -> {
            cameraFollows = false; // on reprend la main dès qu'on déplace la vue
            camera.move((lastMouseX - e.getX()) / camera.getZoom(),
                        (e.getY() - lastMouseY) / camera.getZoom());
            lastMouseX = e.getX();
            lastMouseY = e.getY();
        });

        canvas.setOnScroll(e -> camera.zoomBy(e.getDeltaY() > 0 ? 1.1 : 0.9));
    }

    /**
     * Nageur ondulant : une chaîne de segments qui propage une onde de la tête vers la queue.
     *
     * <p>Chaque pose est décrite par les <b>angles</b> de ses segments, pas par les positions
     * de ses nodes. C'est ce qui garantit que tous les segments gardent exactement la même
     * longueur d'une pose à l'autre : sinon les poses tireraient sur les links, les
     * contraintes tireraient en sens inverse, et la créature se recroquevillerait.
     */
    private static Creature createSwimmer() {
        int segmentCount = 6;
        double segmentLength = 40;
        double waveAmplitude = 0.7;  // amplitude angulaire, en radians
        int poseCount = 8;
        double frequency = 3;        // cycles d'ondulation par seconde

        List<Node> nodes = new ArrayList<>();
        for (int i = 0; i <= segmentCount; i++) {
            nodes.add(new Node(i * segmentLength, 0));
        }

        List<Link> links = new ArrayList<>();
        for (int i = 0; i < segmentCount; i++) {
            links.add(new Link(nodes.get(i), nodes.get(i + 1), segmentLength));
        }

        List<Pose> poses = new ArrayList<>();
        for (int p = 0; p < poseCount; p++) {
            double phase = 2 * Math.PI * p / poseCount;
            poses.add(wavePose(segmentCount, segmentLength, waveAmplitude, phase));
        }

        return new Creature(nodes, links, 1.0 / (poseCount * frequency), poses);
    }

    /** Une image de l'onde : on chaîne les segments en faisant tourner leur angle. */
    private static Pose wavePose(int segmentCount, double segmentLength, double amplitude, double phase) {
        double[] coordinates = new double[(segmentCount + 1) * 2];
        double x = 0;
        double y = 0;
        coordinates[0] = x;
        coordinates[1] = y;

        for (int i = 0; i < segmentCount; i++) {
            double angle = amplitude * Math.sin(2 * Math.PI * i / segmentCount - phase);
            x += segmentLength * Math.cos(angle);
            y += segmentLength * Math.sin(angle);
            coordinates[2 * (i + 1)] = x;
            coordinates[2 * (i + 1) + 1] = y;
        }
        return Pose.of(coordinates);
    }

    public static void main(String[] args) {
        launch();
    }
}
