package moteur;

import math.Vec2;

/**
 * Conversion monde <-> écran, avec pan et zoom.
 *
 * <p>Le repère monde a son axe Y vers le haut ; le repère écran l'a vers le bas, d'où
 * l'inversion dans les conversions.
 *
 * <p>Instance et non classe statique : plusieurs vues (ou plusieurs simulations sans vue
 * du tout) doivent pouvoir coexister.
 */
public class Camera {

    private static final double MIN_ZOOM = 0.1;
    private static final double MAX_ZOOM = 10;

    private double x;
    private double y;
    private double zoom = 1;

    private double viewportWidth;
    private double viewportHeight;

    public Camera(double viewportWidth, double viewportHeight) {
        setViewport(viewportWidth, viewportHeight);
    }

    public Vec2 worldToScreen(double worldX, double worldY) {
        return new Vec2(
                (worldX - x) * zoom + viewportWidth / 2,
                (y - worldY) * zoom + viewportHeight / 2);
    }

    public Vec2 screenToWorld(double screenX, double screenY) {
        return new Vec2(
                (screenX - viewportWidth / 2) / zoom + x,
                y - (screenY - viewportHeight / 2) / zoom);
    }

    public void move(double dx, double dy) {
        x += dx;
        y += dy;
    }

    public void lookAt(double worldX, double worldY) {
        x = worldX;
        y = worldY;
    }

    public void zoomBy(double factor) {
        zoom = Math.clamp(zoom * factor, MIN_ZOOM, MAX_ZOOM);
    }

    public void setViewport(double width, double height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Le viewport doit avoir des dimensions positives");
        }
        this.viewportWidth = width;
        this.viewportHeight = height;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getZoom() { return zoom; }
    public double getViewportWidth() { return viewportWidth; }
    public double getViewportHeight() { return viewportHeight; }
}
