package ascii.audio;

public enum Track {
    TITLE("music_title", true),
    BATTLE("music_battle", true),
    BOSS("music_boss", true),
    VICTORY("music_victory", false),
    DEFEAT("music_defeat", false);

    public final String file;
    public final boolean loops;

    Track(String file, boolean loops) {
        this.file = file;
        this.loops = loops;
    }
}
