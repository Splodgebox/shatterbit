package ascii.screen;

import ascii.audio.Audio;

public interface ScreenHost {
    void show(Screen screen);

    void quit();

    int cols();

    int rows();

    Audio audio();

    default boolean isFullscreen() {
        return false;
    }

    default void setFullscreen(boolean on) {
    }

    default boolean tutorialSeen() {
        return true;
    }

    default void markTutorialSeen() {
    }
}
