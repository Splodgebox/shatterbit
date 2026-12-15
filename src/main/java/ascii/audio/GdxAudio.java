package ascii.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class GdxAudio implements Audio {
    private static final String[] EXTENSIONS = {"ogg", "mp3", "wav"};
    private static final float MUSIC_VOLUME = 0.45f;
    private static final float SFX_VOLUME = 0.8f;
    private static final float FADE_SECONDS = 0.6f;
    private static final float MIN_REPEAT = 0.05f;

    private final Map<Sfx, Optional<Sound>> sounds = new EnumMap<>(Sfx.class);
    private final Map<Sfx, Float> lastPlayed = new EnumMap<>(Sfx.class);
    private final List<Pending> pending = new ArrayList<>();
    private float clock;
    private boolean muted;

    private Track track;
    private Music current;
    private float currentLevel;
    private Music outgoing;
    private float outgoingLevel;

    // The old working title, kept so saved volume levels survive the rename to Shatterbit.
    private static final String PREFS = "bit-armory";
    private final VolumeLevels levels = new VolumeLevels();
    private final Preferences prefs;

    public GdxAudio() {
        prefs = Gdx.app.getPreferences(PREFS);
        for (Channel c : Channel.values()) {
            levels.set(c, prefs.getFloat("volume." + c.name().toLowerCase(), 1f));
        }
    }

    private record Pending(Sfx sfx, float at) { }

    @Override
    public void play(Sfx sfx, float delay) {
        if (muted) return;
        if (delay > 0f) {
            pending.add(new Pending(sfx, clock + delay));
            return;
        }
        Float last = lastPlayed.get(sfx);
        if (last != null && clock - last < MIN_REPEAT) return;
        sound(sfx).ifPresent(s -> s.play(sfx.volume * SFX_VOLUME * levels.effective(Channel.EFFECTS)));
        lastPlayed.put(sfx, clock);
    }

    @Override
    public void music(Track next) {
        if (next == track && (current == null || current.isPlaying() || !next.loops)) return;
        if (outgoing != null) {
            outgoing.stop();
            outgoing.dispose();
        }
        outgoing = current;
        outgoingLevel = currentLevel;
        track = next;
        current = null;
        currentLevel = 0f;
        Optional<FileHandle> file = find(next.file);
        if (file.isEmpty()) return;
        try {
            current = Gdx.audio.newMusic(file.get());
            current.setLooping(next.loops);
            current.setVolume(0f);
            current.play();
        } catch (RuntimeException e) {
            Gdx.app.error("audio", "could not load " + file.get().path() + ": " + e.getMessage());
            current = null;
        }
    }

    @Override
    public void update(float delta) {
        clock += delta;
        for (Iterator<Pending> it = pending.iterator(); it.hasNext(); ) {
            Pending p = it.next();
            if (p.at() <= clock) {
                it.remove();
                play(p.sfx(), 0f);
            }
        }
        float step = delta / FADE_SECONDS;
        if (current != null) {
            currentLevel = Math.min(1f, currentLevel + step);
            current.setVolume(muted ? 0f : currentLevel * musicVolume());
        }
        if (outgoing != null) {
            outgoingLevel -= step;
            if (outgoingLevel <= 0f) {
                outgoing.stop();
                outgoing.dispose();
                outgoing = null;
            } else {
                outgoing.setVolume(muted ? 0f : outgoingLevel * musicVolume());
            }
        }
    }

    @Override
    public void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) pending.clear();
    }

    @Override
    public float volume(Channel channel) {
        return levels.get(channel);
    }

    @Override
    public void setVolume(Channel channel, float level) {
        levels.set(channel, level);
        prefs.putFloat("volume." + channel.name().toLowerCase(), levels.get(channel));
        prefs.flush();
        applyMusicVolume();
    }

    private float musicVolume() {
        return MUSIC_VOLUME * levels.effective(Channel.MUSIC);
    }

    private void applyMusicVolume() {
        if (current != null) current.setVolume(muted ? 0f : currentLevel * musicVolume());
        if (outgoing != null) outgoing.setVolume(muted ? 0f : outgoingLevel * musicVolume());
    }

    @Override
    public boolean isMuted() {
        return muted;
    }

    @Override
    public void dispose() {
        sounds.values().forEach(s -> s.ifPresent(Sound::dispose));
        sounds.clear();
        if (current != null) current.dispose();
        if (outgoing != null) outgoing.dispose();
        current = outgoing = null;
    }

    private Optional<Sound> sound(Sfx sfx) {
        return sounds.computeIfAbsent(sfx, s -> {
            Optional<FileHandle> file = find(s.file);
            if (file.isEmpty()) return Optional.empty();
            try {
                return Optional.of(Gdx.audio.newSound(file.get()));
            } catch (RuntimeException e) {
                Gdx.app.error("audio", "could not load " + file.get().path() + ": " + e.getMessage());
                return Optional.empty();
            }
        });
    }

    private static Optional<FileHandle> find(String name) {
        for (String ext : EXTENSIONS) {
            FileHandle f = Gdx.files.internal("audio/" + name + "." + ext);
            if (f.exists()) return Optional.of(f);
        }
        Gdx.app.log("audio", "no file for " + name + " (silent)");
        return Optional.empty();
    }
}
