package ascii.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VolumeLevelsTest {
    @Test
    void startsAtFullVolume() {
        VolumeLevels v = new VolumeLevels();
        for (Channel c : Channel.values()) assertEquals(1f, v.get(c));
    }

    @Test
    void setRoundsToStepsAndClamps() {
        VolumeLevels v = new VolumeLevels();
        v.set(Channel.MUSIC, 0.44f);
        assertEquals(4, v.steps(Channel.MUSIC));
        v.set(Channel.MUSIC, 3f);
        assertEquals(1f, v.get(Channel.MUSIC));
        v.set(Channel.MUSIC, -1f);
        assertEquals(0f, v.get(Channel.MUSIC));
    }

    @Test
    void nudgeStopsAtTheEnds() {
        VolumeLevels v = new VolumeLevels();
        v.nudge(Channel.EFFECTS, 1);
        assertEquals(VolumeLevels.STEPS, v.steps(Channel.EFFECTS));
        v.setSteps(Channel.EFFECTS, 1);
        v.nudge(Channel.EFFECTS, -1);
        v.nudge(Channel.EFFECTS, -1);
        assertEquals(0, v.steps(Channel.EFFECTS));
    }

    @Test
    void masterScalesTheOthers() {
        VolumeLevels v = new VolumeLevels();
        v.set(Channel.MASTER, 0.5f);
        v.set(Channel.MUSIC, 0.6f);
        assertEquals(0.3f, v.effective(Channel.MUSIC), 1e-6);
        assertEquals(0.5f, v.effective(Channel.EFFECTS), 1e-6);
        assertEquals(0.5f, v.effective(Channel.MASTER), 1e-6);
    }
}
