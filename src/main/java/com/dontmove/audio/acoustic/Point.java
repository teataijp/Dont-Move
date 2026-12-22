package com.dontmove.audio.acoustic;

public record Point(double x, double y, double z) {
    public double distance(Point o) { double a = x - o.x, b = y - o.y, c = z - o.z; return Math.sqrt(a * a + b * b + c * c); }
    public Point plus(double a, double b, double c) { return new Point(x + a, y + b, z + c); }
    public Point lerp(Point o, double t) { return new Point(x + (o.x - x) * t, y + (o.y - y) * t, z + (o.z - z) * t); }
}
