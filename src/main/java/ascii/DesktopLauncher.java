package ascii;

import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;

public final class DesktopLauncher {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration config = new Lwjgl3ApplicationConfiguration();
        config.setTitle("Shatterbit");
        config.setDecorated(false);
        Graphics.DisplayMode screen = Lwjgl3ApplicationConfiguration.getDisplayMode();
        float scale = System.getProperty("ascii.screenshot") != null ? 1f
                : Math.min(1f, Math.min(screen.width * 0.92f / 1600f, screen.height * 0.92f / 900f));
        config.setWindowedMode(Math.round(1600 * scale), Math.round(900 * scale));
        config.setResizable(false);
        config.useVsync(true);
        config.setForegroundFPS(60);
        new Lwjgl3Application(new AsciiApp(), config);
    }
}
