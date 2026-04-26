package universe;

//Need changes?
public class Vector3 {
    public double x, y, z;

    public Vector3(double x, double y, double z) {
        this.x = x; this.y = y; this.z = z;
    }

    // Immutable operations
    public Vector3 add(Vector3 o) { return new Vector3(x + o.x, y + o.y, z + o.z); }
    public Vector3 subtract(Vector3 o) { return new Vector3(x - o.x, y - o.y, z - o.z); }
    public Vector3 multiply(double s) { return new Vector3(x * s, y * s, z * s); }
    
    // Fast distance checking
    public double magnitude() { return Math.sqrt(x*x + y*y + z*z); }
    public double magnitudeSq() { return x*x + y*y + z*z; } 

    // Zero-Allocation for high performance
    public void addLocal(double dx, double dy, double dz) { this.x += dx; this.y += dy; this.z += dz; }
    public void addLocal(Vector3 o) { this.x += o.x; this.y += o.y; this.z += o.z; }
    public void multiplyLocal(double s) { this.x *= s; this.y *= s; this.z *= s; }
    public void set(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    
    // Raycasting
    public double dot(Vector3 o) { return x*o.x + y*o.y + z*o.z; }
    public Vector3 normalize() {
        double mag = magnitude();
        return mag == 0 ? new Vector3(0,0,0) : new Vector3(x/mag, y/mag, z/mag);
    }
}
