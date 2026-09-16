package moteur;

import creature.Creature;
import creature.Link;
import creature.Node;
import creature.Position;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.animation.AnimationTimer;

import java.util.ArrayList;

public class Main extends Application {

    private double lastX, lastY;

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(Game.width, Game.height);
        GraphicsContext gc = canvas.getGraphicsContext2D();
        final long[] timeStart = {System.currentTimeMillis()};

        // Créature : nodes de base
        ArrayList<Node> creatureNodes = new ArrayList<>();
        creatureNodes.add(new Node(40, 0));    // racine
        creatureNodes.add(new Node(0, -45));
        creatureNodes.add(new Node(0, 45));

        ArrayList<Link> creatureLinks = new ArrayList<>();
        creatureLinks.add(new Link(creatureNodes.get(0), creatureNodes.get(1)));
        creatureLinks.add(new Link(creatureNodes.get(0), creatureNodes.get(2)));

        // Pose 1 : forme actuelle
        Position position1 = new Position(creatureNodes);

        // Pose 2 : autre forme (par ex. bras vers le haut)
        ArrayList<Node> pose2Nodes = new ArrayList<>();
        pose2Nodes.add(new Node(40, 0));    // racine même place
        pose2Nodes.add(new Node(-30, -30));
        pose2Nodes.add(new Node(-30, 30));
        Position position2 = new Position(pose2Nodes);

        ArrayList<Position> positions = new ArrayList<>();
        positions.add(position1);
        positions.add(position2);

        Creature creature = new Creature(creatureNodes, creatureLinks, 2000, positions);
        Game.creatures.add(creature);
        for (int i = 0; i < 10; i++) {
            Game.creatures.add(creature.mutation());
        }

        // Drag caméra
        canvas.setOnMousePressed(e -> {
            lastX = e.getX();
            lastY = e.getY();
        });

        canvas.setOnMouseDragged(e -> {
            double dx = (lastX - e.getX()) / Camera.zoom;
            double dy = (e.getY() - lastY) / Camera.zoom;
            Camera.move(dx, dy);
            lastX = e.getX();
            lastY = e.getY();
        });

        // Zoom
        canvas.setOnScroll(e -> {
            if (e.getDeltaY() > 0) Camera.zoom(1.1);
            else Camera.zoom(0.9);
        });

        // Boucle de rendu
        new AnimationTimer() {
            long lastTime = System.nanoTime();
            @Override
            public void handle(long now) {
                gc.clearRect(0, 0, Game.width, Game.height);
                gc.setFill(Color.RED);

                double dt = (now - lastTime) / 1_000_000_000.0;
                lastTime = now;

                for (Creature creature : Game.creatures) {

                    // Changer de pose quand le timer est écoulé
                    if (System.currentTimeMillis() - timeStart[0] > creature.timer) {
                        creature.nextPosition();
                        timeStart[0] = System.currentTimeMillis();
                    }

                    // muscles vers la pose
                    creature.updateToTarget(dt);

                    // Mise à jour des vitesses
                    for (Node n : creature.nodes) {
                        n.addSpeed();
                    }

                    // Corrige l'erreur des distances des links
                    for (int k = 0; k < 3; k++) {
                        for (Link l : creature.links) {
                            l.correctLength();
                        }
                    }

                    // collisions entre nodes de la créature
                    double worldSize = 25;
                    double radius = worldSize / 2;
                    for (int i = 0; i < creature.nodes.size(); i++) {
                        for (int j = i + 1; j < creature.nodes.size(); j++) {
                            creature.nodes.get(i).collide(creature.nodes.get(j), radius);
                        }
                    }

                    // Affiche les links
                    double LinkWorldSize = 10;
                    double linkSize = LinkWorldSize * Camera.zoom;
                    gc.setLineWidth(linkSize);
                    for (Link l : creature.links) {
                        Node node1 = Camera.convert(l.getNode1().getX(), l.getNode1().getY());
                        Node node2 = Camera.convert(l.getNode2().getX(), l.getNode2().getY());
                        gc.strokeLine(node1.getX(), node1.getY(), node2.getX(), node2.getY());
                    }

                    // Affiche les nodes
                    for (Node n : creature.nodes) {
                        Node screen = Camera.convert(n.getX(), n.getY());
                        double size = worldSize * Camera.zoom; // taille en pixels écran
                        gc.fillOval(screen.getX() - size / 2, screen.getY() - size / 2, size, size);
                    }
                }



            }
        }.start();

        stage.setScene(new Scene(new StackPane(canvas)));
        stage.show();
    }

    public static void main(String[] args) {
        launch();
    }
}
