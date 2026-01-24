package moteur;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.paint.Paint;
import javafx.stage.Stage;
import javafx.animation.AnimationTimer;

public class Main extends Application {

    private double lastX, lastY;

    @Override
    public void start(Stage stage) {
        Canvas canvas = new Canvas(Game.width, Game.height);
        GraphicsContext gc = canvas.getGraphicsContext2D();

        // Exemple : ajouter quelques nodes
        Game.nodes.add(new Node(150, 150));
        Game.nodes.add(new Node(100, 50, 0.5, 0.2));
        Game.nodes.add(new Node(50, 0));
        Game.nodes.add(new Node(0, 0, 0.3, 1.2));
        Game.nodes.add(new Node(0, 100));

        Game.links.add(new Link(Game.nodes.get(0), Game.nodes.get(1), 60));
        Game.links.add(new Link(Game.nodes.get(0), Game.nodes.get(3), 50));
        Game.links.add(new Link(Game.nodes.get(2), Game.nodes.get(4), 100));
        Game.links.add(new Link(Game.nodes.get(2), Game.nodes.get(1), 80));
        Game.links.add(new Link(Game.nodes.get(3), Game.nodes.get(4), 50));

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
            @Override
            public void handle(long now) {
                gc.clearRect(0, 0, Game.width, Game.height);
                gc.setFill(Color.RED);

                for (Link l : Game.links) {
                    double worldSize = 10;
                    double size = worldSize * Camera.zoom;
                    gc.setLineWidth(size);
                    l.correctLength();
                    Node node1 = Camera.convert(l.getNode1().getX(), l.getNode1().getY());
                    Node node2 = Camera.convert(l.getNode2().getX(), l.getNode2().getY());
                    gc.strokeLine(node1.getX(),  node1.getY(), node2.getX(), node2.getY());
                }

                for (Node n : Game.nodes) {
                    n.addSpeed();
                    Node screen = Camera.convert(n.getX(), n.getY());

                    double worldSize = 25;
                    double radius = worldSize / 2;

                    // collisions entre tous les nodes
                    for (int i = 0; i < Game.nodes.size(); i++) {
                        for (int j = i + 1; j < Game.nodes.size(); j++) {
                            Game.nodes.get(i).collide(Game.nodes.get(j), radius);
                        }
                    }

                    double size = worldSize * Camera.zoom; // taille en pixels écran

                    gc.fillOval(screen.getX() - size / 2, screen.getY() - size / 2, size, size);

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
