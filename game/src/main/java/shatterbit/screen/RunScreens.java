package shatterbit.screen;

import bitgrid.screen.Screen;
import bitgrid.screen.ScreenHost;
import shatterbit.game.Autopilot;
import shatterbit.game.Run;
import lombok.experimental.UtilityClass;

@UtilityClass
public class RunScreens {
    public static Screen newRun(ScreenHost host) {
        return new RunPathScreen(host, Run.start(FightScreen.newSeed()));
    }

    public static Screen after(ScreenHost host, Run run) {
        return switch (run.getPhase()) {
            case FIGHT -> new RunPathScreen(host, run);
            case REWARD -> new RewardScreen(host, run);
            case WON, LOST -> new RunSummaryScreen(host, run);
        };
    }

    public static Screen devRun(ScreenHost host, int fights) {
        Run run = Run.start(FightScreen.newSeed());
        Autopilot.playFights(run, fights);
        if (Boolean.getBoolean("ascii.runpick") && run.getPhase() == Run.Phase.REWARD) run.pickReward(0);
        return after(host, run);
    }
}
