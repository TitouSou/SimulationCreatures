package moteur;

import creature.Node;

public class Camera {
    public static double x, y = 0;
    public static double zoom = 1;

    public static Node convert(double X, double Y) {
        int rx = (int) ((X - x) * zoom + Game.width / 2);
        int ry = (int) ((y - Y) * zoom + Game.height / 2);
        return new Node(rx, ry);
    }

    public static Node invert(double screenX, double screenY) {
        double worldX = (screenX - Game.width / 2) / zoom + x;
        double worldY = y - (screenY - Game.height / 2) / zoom;
        return new Node(worldX, worldY);
    }

    public static void move(double dx, double dy) {
        x += dx;
        y += dy;
    }

    public static void zoom(double factor) {
        zoom *= factor;
        zoom = Math.max(0.1, Math.min(zoom, 10));
    }



}
