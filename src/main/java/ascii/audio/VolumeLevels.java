package ascii.audio;

import java.util.EnumMap;
import java.util.Map;

public final class VolumeLevels {
    public static final int STEPS = 10;

    private final Map<Channel, Integer> steps = new EnumMap<>(Channel.class);

    public VolumeLevels() {
        for (Channel c : Channel.values()) steps.put(c, STEPS);
    }

    public float get(Channel c) {
        return steps.get(c) / (float) STEPS;
    }

    public int steps(Channel c) {
        return steps.get(c);
    }

    public void set(Channel c, float level) {
        setSteps(c, Math.round(level * STEPS));
    }

    public void setSteps(Channel c, int n) {
        steps.put(c, Math.max(0, Math.min(STEPS, n)));
    }

    public void nudge(Channel c, int delta) {
        setSteps(c, steps(c) + delta);
    }

    public float effective(Channel c) {
        return c == Channel.MASTER ? get(c) : get(c) * get(Channel.MASTER);
    }
}
