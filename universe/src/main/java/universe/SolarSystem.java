package universe;

import java.util.*;

public class SolarSystem {

    private List<Body> bodies = new ArrayList<>();
    public static final double G = 0.05;

    public void addBody(Body b) { bodies.add(b); }
    public List<Body> getBodies() { return bodies; }

    public void update(double dt) {
        for (Body b : bodies) b.acceleration.set(0, 0, 0);

        applyGravity();
        updatePositions(dt);
        handleCollisions();
    }

    private void applyGravity() {
        for (int i = 0; i < bodies.size(); i++) {
            Body a = bodies.get(i);
            for (int j = i + 1; j < bodies.size(); j++) {
                Body b = bodies.get(j);
                
                double dx = b.position.x - a.position.x;
                double dy = b.position.y - a.position.y;
                double dz = b.position.z - a.position.z;

                double distSq = dx*dx + dy*dy + dz*dz + 1e-6; 
                double dist = Math.sqrt(distSq);

                double forceScalar = G / distSq;
                
                double nx = dx / dist;
                double ny = dy / dist;
                double nz = dz / dist;

                a.acceleration.addLocal(nx * forceScalar * b.mass, ny * forceScalar * b.mass, nz * forceScalar * b.mass);
                b.acceleration.addLocal(-nx * forceScalar * a.mass, -ny * forceScalar * a.mass, -nz * forceScalar * a.mass);
            }
        }
    }

    private void updatePositions(double dt) {
        for (Body b : bodies) {
            b.velocity.addLocal(b.acceleration.x * dt, b.acceleration.y * dt, b.acceleration.z * dt);
            b.position.addLocal(b.velocity.x * dt, b.velocity.y * dt, b.velocity.z * dt);
        }
    }

    private void handleCollisions() {
        // OPTIMIZED: In-place merging. Modifies existing objects instead of creating new ones.
        for (int i = 0; i < bodies.size(); i++) {
            Body a = bodies.get(i);

            for (int j = i + 1; j < bodies.size(); j++) {
                Body b = bodies.get(j);
                
                double dx = a.position.x - b.position.x;
                double dy = a.position.y - b.position.y;
                double dz = a.position.z - b.position.z;
                double distSq = dx*dx + dy*dy + dz*dz;
                
                double minDistance = a.radius + b.radius;

                // Fast distance check without Math.sqrt
                if (distSq < minDistance * minDistance) {
                    double m = a.mass + b.mass;
                    
                    // Conservation of momentum applied directly to Body A
                    a.velocity.multiplyLocal(a.mass);
                    a.velocity.addLocal(b.velocity.x * b.mass, b.velocity.y * b.mass, b.velocity.z * b.mass);
                    a.velocity.multiplyLocal(1.0 / m);

                    // Center of mass applied directly to Body A
                    a.position.multiplyLocal(a.mass);
                    a.position.addLocal(b.position.x * b.mass, b.position.y * b.mass, b.position.z * b.mass);
                    a.position.multiplyLocal(1.0 / m);

                    // Combine volume
                    a.radius = Math.cbrt(Math.pow(a.radius, 3) + Math.pow(b.radius, 3));
                    a.mass = m;

                    // Remove Body B from the simulation
                    bodies.remove(j);
                    j--; // Adjust index removed an element
                }
            }
        }
    }
}