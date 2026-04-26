package universe;

public class Body {
    public double mass;
    public double radius;
    public Vector3 position;
    public Vector3 velocity;
    public Vector3 acceleration; 

    // Trail System
    public static final int MAX_TRAIL = 200; // Length of the trail
    public Vector3[] trail;
    public int trailHead = 0;
    public int trailCount = 0;

    public Body(double mass, double radius, Vector3 position, Vector3 velocity) {
        this.mass = mass;
        this.radius = radius;
        this.position = position;
        this.velocity = velocity;
        this.acceleration = new Vector3(0, 0, 0);

        // Pre-allocate the memory
        this.trail = new Vector3[MAX_TRAIL];
        for (int i = 0; i < MAX_TRAIL; i++) {
            this.trail[i] = new Vector3(0, 0, 0);
        }
    }

    // Records the current position into the circular buffer
    public void recordTrail() {
        trail[trailHead].set(position.x, position.y, position.z);
        trailHead = (trailHead + 1) % MAX_TRAIL; // Wrap around to the start if full
        if (trailCount < MAX_TRAIL) trailCount++;
    }
}
