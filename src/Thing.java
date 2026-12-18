public class Thing {
    public double x, y, vx, vy, m, fnetx, fnety, drag;

    public Thing(double X, double Y, double VX, double VY, double M, double DRAG) {
        x = X;
        y = Y;
        vx = VX;
        vy = VY;
        m = M;
        fnetx = 0;
        fnety = 0;
        drag = DRAG;
    }

    public void move(double t) {
        x += vx * t + 0.5 * fnetx / m * t * t;
        y += vy * t + 0.5 * fnety / m * t * t;
        vx += fnetx / m * t;
        vy += fnety / m * t;
        fnetx = 0;
        fnety = 0;
    }

    public void changeForce(double FNETX, double FNETY) {
        fnetx += FNETX;
        fnety += FNETY;
    }

    public double getSpeed() {
        return Math.hypot(vx, vy);
    }

    public double getAccel() {
        return Math.hypot(fnetx / m, fnety / m);
    }

    public double getUG() {
        return m * 9.81 * y;
    }

    public double getKE() {
        return 0.5 * m * Math.pow(getSpeed(), 2);
    }
}
