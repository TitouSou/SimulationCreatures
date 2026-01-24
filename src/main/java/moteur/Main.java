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
        Game.nodes.add(new Node(0, 0));
        Game.nodes.add(new Node(100, 50, 0.5, 0.2));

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
                for (Node n : Game.nodes) {
                    n.addSpeed();
                    Node screen = Camera.convert(n.getX(), n.getY());

                    double worldSize = 25;              // taille "réelle" dans le monde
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
