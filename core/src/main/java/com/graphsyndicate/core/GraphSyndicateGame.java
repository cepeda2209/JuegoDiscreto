package com.graphsyndicate.core;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.graphsyndicate.core.audio.AudioManager;
import com.graphsyndicate.core.audio.AudioManager.Cue;
import com.graphsyndicate.core.audio.AvSettings;
import com.graphsyndicate.core.audio.AvSettings.Level;
import com.graphsyndicate.core.audio.AvSettings.Option;
import com.graphsyndicate.core.character.CharacterArt;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.character.CharacterDefinition;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.screens.CharacterSelectionScreen;
import com.graphsyndicate.core.navigation.ScreenNavigator;
import com.graphsyndicate.core.screens.BaseScreen;
import com.graphsyndicate.core.screens.MainMenuScreen;
import com.graphsyndicate.core.screens.MapScreen;
import com.graphsyndicate.core.screens.ResultScreen;
import com.graphsyndicate.core.screens.TicketScreen;
import com.graphsyndicate.core.screens.table.GenericRoundRenderer;
import com.graphsyndicate.core.screens.table.PokerRoundRenderer;
import com.graphsyndicate.core.screens.table.RoundRenderers;
import com.graphsyndicate.core.screens.table.RouletteRoundRenderer;
import com.graphsyndicate.core.screens.table.TableScreen;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.core.ui.ScreenTransition;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.ui.AmbientShader;
import com.graphsyndicate.core.ui.theme.SkinFactory;
import com.graphsyndicate.domain.GameApi;
import com.graphsyndicate.core.history.RouletteHistory;
import com.graphsyndicate.domain.table.TableType;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.table.TableFactory;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Application entry point shared by all platforms.
 *
 * <p>Owns the resources shared by every screen (the {@link SpriteBatch} and the {@link Skin}), the
 * {@link ScreenNavigator} and the current game's {@link SessionController}. Screens borrow the shared
 * resources and must not dispose them; they are released once in {@link #dispose()}.</p>
 */
public class GraphSyndicateGame extends Game {

    private final Supplier<GameApi> sessionFactory;
    private final RoundRenderers roundRenderers;
    private final Graph graph;

    private SpriteBatch batch;
    private Skin skin;
    private ScreenNavigator navigator;
    private SessionController session;
    private CharacterArt characterArt;
    private String pendingNotice;
    private AvSettings settings;
    private AudioManager audio;
    private AmbientShader effects;
    private TicketScreen.Admission admission;
    private RouletteHistory rouletteHistory;
    private float coverRemaining;
    private boolean exiting;

    /** Uses the casino table factory for the desktop game. */
    public GraphSyndicateGame() {
        this(new Graph(), GameApiFactories.casinoTables());
    }

    /** Custom tables use the same graph instance that the map draws. */
    public GraphSyndicateGame(Graph graph, TableFactory tables) {
        this.graph = Objects.requireNonNull(graph, "graph");
        this.sessionFactory = GameApiFactories.withTables(this.graph, tables);
        this.roundRenderers = new RoundRenderers(new GenericRoundRenderer())
                .register(TableType.POKER, new PokerRoundRenderer(this::ambientMotion, cue -> audio.play(cue)))
                .register(TableType.ROULETTE, new RouletteRoundRenderer(this));
    }

    @Override
    public void create() {
        settings = new AvSettings(Gdx.app.getPreferences("graph-syndicate"));
        Preferences historyStorage = null;
        try {
            historyStorage = Gdx.app.getPreferences("graph-syndicate-roulette-history");
        } catch (RuntimeException failure) {
            Gdx.app.error("Ruleta", "No se pudo abrir el historial local", failure);
        }
        rouletteHistory = new RouletteHistory(historyStorage, message -> Gdx.app.error("Ruleta", message));
        audio = new AudioManager();
        applyAudioLevels();
        effects = new AmbientShader();
        batch = new SpriteBatch();
        skin = SkinFactory.create();
        characterArt = new CharacterArt();
        skin.add("button-audio", (CasinoButton.Feedback) audio::play, CasinoButton.Feedback.class);
        navigator = new ScreenNavigator(this)
                .register(ScreenId.MAIN_MENU, () -> new MainMenuScreen(this))
                .register(ScreenId.CHARACTER_SELECTION, () -> new CharacterSelectionScreen(this))
                .register(ScreenId.TICKET, () -> new TicketScreen(this, null))
                .register(ScreenId.DEALER, () -> new TicketScreen(this, admission))
                .register(ScreenId.MAP, () -> new MapScreen(this))
                .register(ScreenId.TABLE, () -> new TableScreen(this))
                .register(ScreenId.RESULT, () -> new ResultScreen(this));
        navigator.goTo(ScreenId.MAIN_MENU);
        navigator.applyPending();
    }

    @Override
    public void render() {
        updateMusicTheme();
        audio.update(Gdx.graphics.getDeltaTime());
        if (exiting && audio.isSilent()) {
            Gdx.app.exit();
            return;
        }
        if (navigator.hasPending() && ambientMotion() && getScreen() instanceof BaseScreen previous) {
            if (coverRemaining == 0f) {
                coverRemaining = ScreenTransition.COVER_SECONDS;
                previous.coverForNavigation();
                audio.play(Cue.TRANSITION);
            }
            super.render();
            coverRemaining = Math.max(0f, coverRemaining - Math.min(Gdx.graphics.getDeltaTime(), 1f / 30f));
            if (coverRemaining == 0f) {
                navigator.applyPending();
            }
            return;
        }
        navigator.applyPending();
        super.render();
    }

    private void updateMusicTheme() {
        if (navigator.current() == null) {
            return;
        }
        AudioManager.Theme theme = switch (navigator.current()) {
            case MAIN_MENU, CHARACTER_SELECTION, TICKET -> AudioManager.Theme.MAIN;
            case MAP, RESULT -> AudioManager.Theme.SHOP;
            case TABLE, DEALER -> session == null ? AudioManager.Theme.MAIN
                    : switch (session.state().currentVertex()) {
                        case ORACLE -> AudioManager.Theme.BOSS;
                        case SLOT -> AudioManager.Theme.CELESTIAL;
                        case ROULETTE, POKER, BLACKJACK -> AudioManager.Theme.ARCANA;
                        case START -> AudioManager.Theme.MAIN;
                    };
        };
        audio.selectTheme(theme);
    }

    public void exitWithMusicFade() {
        exiting = true;
        audio.fadeOut();
    }

    @Override
    public void pause() {
        audio.pause();
        super.pause();
    }

    @Override
    public void resume() {
        super.resume();
        audio.resume();
    }

    @Override
    public void dispose() {
        if (navigator != null) {
            navigator.disposeCurrent();
        }
        if (audio != null) {
            audio.dispose();
        }
        if (effects != null) {
            effects.dispose();
        }
        if (characterArt != null) {
            characterArt.dispose();
        }
        if (skin != null) {
            skin.dispose();
        }
        if (batch != null) {
            batch.dispose();
        }
    }

    // Game lifecycle.

    /** Commits the selection once, before scheduling the entrance. */
    public void startNewGame(CharacterDefinition character) {
        if (navigator.current() != ScreenId.CHARACTER_SELECTION || navigator.hasPending()
                || !CharacterCatalog.ALL.contains(character)) {
            return;
        }
        session = new SessionController(sessionFactory.get(), character);
        audio.play(Cue.PROFILE_CONFIRM);
        pendingNotice = null;
        admission = null;
        navigator.goTo(settings.get(Option.SKIP) ? ScreenId.MAP : ScreenId.TICKET);
    }

    public RouletteHistory rouletteHistory() {
        return rouletteHistory;
    }

    public TicketScreen.Admission admission() {
        return admission;
    }

    public void openAcceptedTable(TicketScreen.Admission confirmed) {
        admission = confirmed;
        if (settings.get(Option.SKIP)) {
            audio.play(Cue.PAYMENT);
            navigator.goTo(ScreenId.TABLE);
        } else {
            navigator.goTo(ScreenId.DEALER);
        }
    }

    /**
     * Discards the current session and returns to the main menu. It does not report a defeat to the
     * domain: S1-06 has no such operation, and abandoning is a UI decision.
     */
    public void abandonSession() {
        session = null;
        admission = null;
        pendingNotice = null;
        navigator.goTo(ScreenId.MAIN_MENU);
    }

    public boolean hasSession() {
        return session != null;
    }

    public boolean ambientMotion() {
        return !settings.get(Option.REDUCED);
    }

    public AvSettings settings() {
        return settings;
    }

    public AudioManager audio() {
        return audio;
    }

    public AmbientShader effects() {
        return effects;
    }

    public void applyAudioLevels() {
        audio.levels(settings.get(Level.MASTER), settings.get(Level.MUSIC), settings.get(Level.EFFECTS),
                settings.get(Option.MUTE_MUSIC), settings.get(Option.MUTE_EFFECTS));
    }

    // Shared services for screens.

    /** The current game's controller, or null when no game is running. */
    public SessionController session() {
        return session;
    }

    public Graph graph() {
        return graph;
    }

    public CharacterArt characterArt() {
        return characterArt;
    }

    public SpriteBatch batch() {
        return batch;
    }

    public Skin skin() {
        return skin;
    }

    public ScreenNavigator navigator() {
        return navigator;
    }

    public RoundRenderers roundRenderers() {
        return roundRenderers;
    }

    /** Leaves a message for the next screen (for example, a table error shown on the map). */
    public void postNotice(String message) {
        pendingNotice = message;
    }

    /** Returns and clears the pending message, or null. */
    public String consumeNotice() {
        String notice = pendingNotice;
        pendingNotice = null;
        return notice;
    }
}
