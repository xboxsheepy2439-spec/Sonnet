package dev.sonnet.liquidglass.client.anim;

/** Damped harmonic oscillator. Sub-stepped so it stays stable at any frame rate. */
public final class Spring {
    public float value;
    public float velocity;
    public float target;
    private final float stiffness;
    private final float damping;

    public Spring(float initial, float stiffness, float damping) {
        this.value = initial;
        this.target = initial;
        this.stiffness = stiffness;
        this.damping = damping;
    }

    public void snap(float v) {
        value = v;
        target = v;
        velocity = 0f;
    }

    public void update(float dt) {
        int steps = Math.max(1, (int) Math.ceil(dt / 0.008f));
        float h = dt / steps;
        for (int i = 0; i < steps; i++) {
            float accel = stiffness * (target - value) - damping * velocity;
            velocity += accel * h;
            value += velocity * h;
        }
    }

    public boolean settled() {
        return Math.abs(target - value) < 0.002f && Math.abs(velocity) < 0.01f;
    }
}
