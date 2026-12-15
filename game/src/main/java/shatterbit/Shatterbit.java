package shatterbit;

import bitgrid.app.BitgridGame;
import bitgrid.screen.Screen;
import bitgrid.screen.ScreenHost;
import shatterbit.game.EnemyDef;
import shatterbit.screen.FightScreen;
import shatterbit.screen.MenuScreen;
import shatterbit.screen.RunScreens;
import shatterbit.screen.SettingsScreen;
import shatterbit.ui.AppIcon;

public final class Shatterbit implements BitgridGame {
    @Override
    public String title() {
        return "Shatterbit";
    }

    // The old working title, kept so saved settings survive the rename to Shatterbit.
    @Override
    public String prefsName() {
        return "bit-armory";
    }

    @Override
    public int[] iconSizes() {
        return AppIcon.SIZES.clone();
    }

    @Override
    public int[] icon(int size) {
        return AppIcon.pixels(size);
    }

    @Override
    public Screen firstScreen(ScreenHost host) {
        int select = Integer.getInteger("ascii.select", 0);
        return switch (System.getProperty("ascii.screen", "title")) {
            case "fight" -> new FightScreen(host, FightScreen.newSeed(), switch (System.getProperty("ascii.enemy", "sentinel")) {
                case "wisp" -> EnemyDef.WISP;
                case "scuttler" -> EnemyDef.SCUTTLER;
                case "warden" -> EnemyDef.WARDEN;
                case "knight" -> EnemyDef.KNIGHT;
                default -> EnemyDef.SENTINEL;
            });
            case "tutorial" -> FightScreen.tutorial(host);
            case "newrun" -> MenuScreen.title(host).askAboutTutorial();
            case "run" -> RunScreens.devRun(host, Integer.getInteger("ascii.runfights", 0));
            case "settings" -> new SettingsScreen(host, () -> host.show(MenuScreen.title(host).select(3))).select(select);
            case "gallery" -> MenuScreen.gallery(host).select(select);
            default -> MenuScreen.title(host).select(select);
        };
    }
}
