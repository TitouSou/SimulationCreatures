package creature;

public class Node {
    private double x;
    private double y;
    private double vx;
    private double vy;

    public Node(double x, double y) {
        this.x = x;
        this.y = y;
    }

    public double getX() { return x; }
    public double getY() { return y; }

    public Node(double x, double y, double vx, double vy) {
        this.x = x;
        this.y = y;
        this.vx = vx;
        this.vy = vy;
    }

    public void addSpeed() {
        this.x += this.vx;
        this.y += this.vy;
    }

    public void collide(Node other, double radius) {
        double dx = other.x - this.x;
        double dy = other.y - this.y;

        double dist = Math.sqrt(dx*dx + dy*dy);
        if (dist == 0) return;

        double minDist = radius * 2;

        if (dist < minDist) {
            double diff = (minDist - dist) / dist;

            double offsetX = dx * diff * 0.5;
            double offsetY = dy * diff * 0.5;

            this.x -= offsetX;
            this.y -= offsetY;

            other.x += offsetX;
            other.y += offsetY;
        }
    }

    public void setVx(double vx) { this.vx = vx; }
    public void setVy(double vy) { this.vy = vy; }
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }

    public double getVx() { return vx; }
    public double getVy() { return vy; }

}
