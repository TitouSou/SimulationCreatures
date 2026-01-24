package moteur;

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

    public void setVx(double vx) { this.vx = vx; }
    public void setVy(double vy) { this.vy = vy; }
    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }

}
