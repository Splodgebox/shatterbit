package ascii.audio;

public interface Audio {
    default void play(Sfx sfx) {
        play(sfx, 0f);
    }

    void play(Sfx sfx, float delay);

    void music(Track track);

    void update(float delta);

    float volume(Channel channel);

    void setVolume(Channel channel, float level);

    void setMuted(boolean muted);

    boolean isMuted();

    void dispose();

    Audio SILENT = new Audio() {
        @Override public void play(Sfx sfx, float delay) { }
        @Override public void music(Track track) { }
        @Override public void update(float delta) { }
        @Override public void setMuted(boolean muted) { }
        @Override public float volume(Channel channel) { return 0f; }
        @Override public void setVolume(Channel channel, float level) { }
        @Override public boolean isMuted() { return true; }
        @Override public void dispose() { }
    };
}
