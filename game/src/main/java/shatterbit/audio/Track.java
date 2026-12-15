package shatterbit.audio;

import bitgrid.audio.MusicTrack;

public enum Track implements MusicTrack {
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

    @Override
    public String file() {
        return file;
    }

    @Override
    public boolean loops() {
        return loops;
    }
}
