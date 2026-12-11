package com.graphsyndicate.core.audio;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.TimeUtils;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Shared original sound bank. Per-cue rate limits and a reduced mix leave room for music. */
public final class AudioManager implements Disposable {

    public enum Theme { MAIN, SHOP, ARCANA, CELESTIAL, BOSS }

    public enum MusicMix {
        NORMAL(1f), DIALOGUE(.80f), CHIPS(.56f);

        private final float gain;

        MusicMix(float gain) {
            this.gain = gain;
        }
    }

    public enum Cue {
        CARD_SLIDE, CARD_FLIP, CHIP, COLLISION, STACK, COUNT, WELCOME, DOOR, HOVER, PRESS, SELECT,
        TRANSITION, PAYMENT, VICTORY, LOSS, REFUND, CHARACTER, DIALOGUE,
        CHIP_SELECT, CHIP_REMOVE, BET_COMMIT, WHEEL_DRIVE, BALL_TICK, WHEEL_RESULT,
        BALANCE_TICK, WINDOW_OPEN, WINDOW_CLOSE, ERROR,
        PROFILE_SELECT, PROFILE_CONFIRM, PROFILE_WIN, PROFILE_LOSS, PROFILE_REACT,
        CAT_MEOW, CAT_PURR, CAT_ANGRY, CAT_MIAU, CAT_DANCE, CAT_SLEEP, CAT_WAKE,
        CAT_LAPTOP, CAT_DUMBBELL, CAT_CHIP, CAT_JUMP, CAT_TAP,
        TATO_PAW, TATO_TAIL, TATO_ALERT, TATO_SALUTE, TATO_DANCE, TATO_JACKPOT, TATO_COMFORT
    }

    private record Voice(Cue cue, Sound sound, long id, long expires, int priority, float level) {}

    private static final int MAX_VOICES = 5;
    private static final float MUSIC_GAIN = .29f;
    private final List<Voice> voices = new ArrayList<>(MAX_VOICES);
    private int variation;

    private static final String DIRECTORY = "casino/audio/";
    private static final int[] MELODY = {0, 2, 4, 7, 9, 12};

    private final Map<Cue, Sound> sounds = new EnumMap<>(Cue.class);
    private final Map<Cue, Long> lastPlayed = new EnumMap<>(Cue.class);
    private static final String BACKGROUND = "audio/music/background.ogg";
    private static final String ORIGINAL = "audio/music/midnight-circuit.ogg";

    private static final float CROSSFADE_SECONDS = 1.5f;

    private Music music;
    private Music outgoing;
    private Theme theme;
    private FileHandle currentTrack;
    private FileHandle outgoingTrack;
    private float progress = 1f;
    private float outgoingGain = 1f;
    private MusicMix mix = MusicMix.NORMAL;
    private float playingVolume;
    private float emphasisSeconds;
    private boolean muted;
    private boolean effectsMuted;
    private boolean paused;
    private boolean fadingOut;
    private float master;
    private float musicLevel;
    private float effects;

    public AudioManager() {
        for (Cue cue : Cue.values()) {
            try {
                sounds.put(cue, Gdx.audio.newSound(Gdx.files.internal(DIRECTORY + cue.name().toLowerCase(Locale.ROOT) + ".wav")));
            } catch (RuntimeException unavailable) {
                Gdx.app.error("Casino audio", "Efecto no disponible: " + cue, unavailable);
            }
        }
        selectTheme(Theme.MAIN);
    }

    public void selectTheme(Theme next) {
        if (theme == next || fadingOut) {
            return;
        }
        theme = next;
        var track = resolve("audio/music/" + next.name().toLowerCase(Locale.ROOT) + ".ogg");
        if (!track.exists()) {
            track = resolve(BACKGROUND);
        }
        if (!track.exists()) {
            track = resolve(ORIGINAL);
        }
        if (track.equals(currentTrack)) {
            return;
        }
        if (track.equals(outgoingTrack) && outgoingGain == 1f) {
            Music previous = music;
            music = outgoing;
            outgoing = previous;
            outgoingTrack = currentTrack;
            currentTrack = track;
            progress = 1f - progress;
            return;
        }

        Music nextPlayer = loadTrack(track);
        if (nextPlayer == null) {
            return;
        }
        releaseOutgoing();
        outgoing = music;
        outgoingTrack = currentTrack;
        outgoingGain = progress;
        music = nextPlayer;
        currentTrack = track;
        progress = outgoing == null ? 1f : 0f;
    }

    private FileHandle resolve(String name) {
        var internal = Gdx.files.internal(name);
        return internal.exists() ? internal : Gdx.files.local("assets/" + name);
    }

    private void releaseOutgoing() {
        if (outgoing != null) {
            outgoing.dispose();
            outgoing = null;
            outgoingTrack = null;
        }
    }

    private Music loadTrack(FileHandle track) {
        try {
            Music player = Gdx.audio.newMusic(track);
            player.setLooping(true);
            player.setVolume(0f);
            Gdx.app.log("Casino audio", "Pista ambiental: " + track.name());
            return player;
        } catch (RuntimeException unavailable) {
            Gdx.app.error("Casino audio", "No se pudo cargar la pista ambiental: " + track.path(), unavailable);
            return null;
        }
    }

    public void levels(float master, float musicLevel, float effects, boolean muted, boolean effectsMuted) {
        this.master = master;
        this.musicLevel = musicLevel;
        this.effects = effects;
        this.muted = muted;
        this.effectsMuted = effectsMuted;
        if (effectsMuted || master * effects == 0f) {
            stopEffects();
        } else {
            balanceEffects();
        }
    }

    public void setMusicMix(MusicMix mix) {
        this.mix = mix;
    }

    public void update(float delta) {
        if (music == null || paused) {
            return;
        }
        if (!fadingOut && !music.isPlaying()) {
            music.play();
        }
        emphasisSeconds = Math.max(0f, emphasisSeconds - delta);
        boolean emphasizingEffect = emphasisSeconds > 0f;
        float emphasisGain = emphasizingEffect ? .59f : 1f;
        float target = muted || fadingOut ? 0f : MUSIC_GAIN * master * musicLevel * mix.gain * emphasisGain;
        float seconds = target >= playingVolume ? .65f : fadingOut ? .42f : emphasizingEffect ? .12f : .24f;
        float step = Math.min(delta, .1f) / seconds;
        playingVolume += MathUtils.clamp(target - playingVolume, -step, step);
        if (outgoing != null) {
            if (!outgoing.isPlaying()) {
                outgoing.play();
            }
            progress = Math.min(1f, progress + delta / CROSSFADE_SECONDS);
            outgoing.setVolume(playingVolume * outgoingGain * (1f - progress));
            if (progress == 1f) {
                releaseOutgoing();
            }
        }
        music.setVolume(playingVolume * progress);
    }

    public void fadeOut() {
        fadingOut = true;
    }

    public boolean isSilent() {
        return music == null || playingVolume <= .001f;
    }

    public void pause() {
        paused = true;
        emphasisSeconds = 0f;
        stopEffects();
        if (outgoing != null) {
            outgoing.pause();
            outgoing.setVolume(0f);
        }
        if (music != null) {
            music.pause();
            music.setVolume(0f);
            playingVolume = 0f;
        }
    }

    public void resume() {
        paused = false;
    }

    public void play(Cue cue) {
        play(cue, 0.96f + 0.013f * (variation++ & 7), 0f);
    }

    public void play(Cue cue, float pitch, float pan) {
        Sound sound = sounds.get(cue);
        if (sound == null || paused || effectsMuted || master * effects == 0f) {
            return;
        }
        long now = TimeUtils.millis();
        long interval = switch (cue) {
            case COUNT, CHIP, BALL_TICK, BALANCE_TICK -> 26;
            case HOVER -> 85;
            default -> 58;
        };
        if (now - lastPlayed.getOrDefault(cue, 0L) < interval) {
            return;
        }
        voices.removeIf(voice -> now >= voice.expires());
        Voice repeated = null;
        int sameCue = 0;
        for (Voice voice : voices) {
            if (voice.cue() == cue && sameCue++ == 0) {
                repeated = voice;
            }
        }
        if (sameCue >= 2 && repeated != null) {
            repeated.sound().stop(repeated.id());
            voices.remove(repeated);
        }
        int priority = switch (cue) {
            case ERROR, VICTORY, LOSS, WHEEL_RESULT, PROFILE_WIN -> 3;
            case BET_COMMIT, PAYMENT, WHEEL_DRIVE, REFUND, WELCOME, DOOR, COLLISION, CHIP_REMOVE -> 2;
            case HOVER, BALANCE_TICK -> 0;
            case CAT_DANCE, PROFILE_LOSS -> 2;
            default -> 1;
        };
        if (voices.size() >= MAX_VOICES) {
            Voice quietest = voices.get(0);
            for (Voice voice : voices) {
                if (voice.priority() < quietest.priority()) {
                    quietest = voice;
                }
            }
            if (quietest.priority() > priority) {
                return;
            }
            quietest.sound().stop(quietest.id());
            voices.remove(quietest);
        }
        float level = switch (cue) {
            case PROFILE_WIN -> .84f;
            case PROFILE_LOSS -> .54f;
            case HOVER -> .16f;
            case BALANCE_TICK -> .23f;
            case PRESS -> .32f;
            case BALL_TICK -> .48f;
            case COUNT, CHIP, CHIP_SELECT -> .62f;
            case COLLISION, CHIP_REMOVE, REFUND -> .72f;
            case BET_COMMIT, PAYMENT, WHEEL_DRIVE, LOSS -> .78f;
            case ERROR, VICTORY, WHEEL_RESULT -> .86f;
            default -> .43f;
        };
        float effectivePitch = MathUtils.clamp(pitch, 0.5f, 2f);
        long id = sound.play(0f, effectivePitch, pan);
        if (id != -1) {
            int duration = switch (cue) {
                case VICTORY, WELCOME -> 650;
                case DOOR -> 500;
                case CAT_DANCE -> 1850;
                case TATO_DANCE, TATO_JACKPOT -> 1100;
                case TATO_SALUTE, TATO_COMFORT -> 600;
                case CAT_PURR -> 650;
                case PROFILE_WIN -> 680;
                case PROFILE_LOSS -> 350;
                case CAT_MIAU, CAT_SLEEP, PROFILE_CONFIRM -> 500;
                case LOSS, REFUND -> 340;
                case BALL_TICK, BALANCE_TICK, HOVER -> 85;
                case COUNT, CHIP, COLLISION, PRESS, SELECT, DIALOGUE, CHIP_SELECT, CHIP_REMOVE -> 165;
                default -> 310;
            };
            lastPlayed.put(cue, now);
            voices.add(new Voice(cue, sound, id, now + (long) (duration / effectivePitch), priority, level));
            if (priority >= 2) {
                emphasisSeconds = Math.max(emphasisSeconds, (duration + 65) / (1000f * effectivePitch));
            }
            balanceEffects();
        }
    }

    private void balanceEffects() {
        float requested = 0f;
        for (Voice voice : voices) {
            requested += voice.level() * master * effects;
        }
        float headroom = .92f - Math.max(playingVolume, muted ? 0f : MUSIC_GAIN * master * musicLevel);
        float scale = requested > headroom ? headroom / requested : 1f;
        for (Voice voice : voices) {
            voice.sound().setVolume(voice.id(), voice.level() * master * effects * scale);
        }
    }

    private void stopEffects() {
        for (Voice voice : voices) {
            voice.sound().stop(voice.id());
        }
        voices.clear();
    }

    public void count(int index, int count) {
        int step = Math.min(MELODY.length - 1, (int) ((long) index * MELODY.length / Math.max(1, count)));
        float pitch = (float) Math.pow(2, MELODY[step] / 12f) * (0.991f + 0.004f * (index % 4));
        play(Cue.COUNT, pitch, 0.12f);
    }

    @Override
    public void dispose() {
        stopEffects();
        releaseOutgoing();
        if (music != null) {
            music.dispose();
        }
        sounds.values().forEach(Sound::dispose);
        sounds.clear();
    }
}
