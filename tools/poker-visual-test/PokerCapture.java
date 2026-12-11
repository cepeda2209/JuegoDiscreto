import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.graphsyndicate.core.GraphSyndicateGame;
import com.graphsyndicate.core.character.CharacterCatalog;
import com.graphsyndicate.core.screens.table.PokerSceneChecks;
import com.badlogic.gdx.scenes.scene2d.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener.ChangeEvent;
import com.graphsyndicate.core.ui.CasinoButton;
import com.graphsyndicate.core.navigation.ScreenId;
import com.graphsyndicate.core.session.GameApiFactories;
import com.graphsyndicate.core.session.SessionController;
import com.graphsyndicate.domain.map.Graph;
import com.graphsyndicate.domain.map.Vertex;
import java.io.IOException;

/** Standalone test launcher. Capture the real TableScreen with the production casino factory. */
public final class PokerCapture extends GraphSyndicateGame {
    private static final int[][] SIZES = {
            {1024, 768}, {1280, 720}, {1366, 768}, {1920, 1080}, {1920, 1200}, {2560, 1440}
    };
    private SessionController controller;
    private boolean finished;

    @Override public SessionController session() { return controller; }

    @Override public void create() {
        super.create();
        PokerSceneChecks.run(skin());
        controller = new SessionController(
                GameApiFactories.withTables(new Graph(), GameApiFactories.casinoTables()).get(),
                CharacterCatalog.ALL.get(1));
        travel(Vertex.ROULETTE);
        controller.enterRound();
        controller.act(controller.roundView().actions().get(0));
        travel(Vertex.POKER);
        navigator().goTo(com.graphsyndicate.core.navigation.ScreenId.TABLE);
        navigator().applyPending();
    }

    private void travel(Vertex destination) {
        controller.move(controller.availableMoves().stream()
                .filter(move -> move.destination() == destination).findFirst().orElseThrow());
    }

    @Override public void render() {
        for (int[] size : SIZES) capture(size[0], size[1]);
        if (finished) {
            var before = controller.state();
            var view = controller.roundView();
            if (view.outcome() == com.graphsyndicate.domain.table.RoundOutcome.WON
                    || view.outcome() == com.graphsyndicate.domain.table.RoundOutcome.LOST) {
                var stage = (Stage) Gdx.input.getInputProcessor();
                if (stage.getRoot().findActor("Escenario de personaje y mascota") == null)
                    throw new AssertionError("Missing poker result performance");
                var overlay = (Group) stage.getRoot().findActor("Presentación de resultado");
                Actor reason = overlay.findActor("Explicación de la mano");
                if (reason.getColor().a != 1f) throw new AssertionError("Automatic result did not settle");
                click("Volver a las cartas");
                if (overlay.getStage() != null) throw new AssertionError("Early dismissal failed");
                click("Ver resumen");
                overlay = stage.getRoot().findActor("Presentación de resultado");
                reason = overlay.findActor("Explicación de la mano");
                if (reason.getColor().a != (ambientMotion() ? 0f : 1f))
                    throw new AssertionError("Incorrect initial comparison timing");
                capture(1280, 720, "resumen-entrada.png", 7);
                capture(1280, 720, "resumen.png", 90);
                if (reason.getColor().a != 1f) throw new AssertionError("Explanation never appeared");
            } else {
                if (present("Volver a las cartas")) throw new AssertionError("Unexpected automatic receipt");
                click("Ver resumen");
            }
            click("Volver a las cartas");
            for (int i = 0; i < 40; i++) getScreen().render(1f / 30);
            if (present("Volver a las cartas") || !present("Ver resumen")) throw new AssertionError("Showdown lost");
            if (!before.equals(controller.state()) || !view.equals(controller.roundView()))
                throw new AssertionError("Presentation changed the session");
            click("Volver al mapa");
            navigator().applyPending();
            if (navigator().current() != ScreenId.MAP) throw new AssertionError("Map navigation failed");
            Gdx.app.exit();
        } else {
            click("Continuar");
            if (!controller.roundView().finished()) throw new AssertionError("Poker action was not accepted");
            finished = true;
        }
    }

    private boolean present(String label) {
        var stage = (Stage) Gdx.input.getInputProcessor();
        return find(stage.getRoot(), label) != null;
    }

    private void click(String label) {
        var stage = (Stage) Gdx.input.getInputProcessor();
        CasinoButton button = find(stage.getRoot(), label);
        if (button == null || button.isDisabled()) throw new AssertionError("Unavailable button: " + label);
        button.fire(new ChangeEvent());
    }

    private CasinoButton find(Group group, String label) {
        for (Actor actor : group.getChildren()) {
            if (actor instanceof CasinoButton button && button.getText().toString().equals(label)) return button;
            if (actor instanceof Group child) {
                var result = find(child, label);
                if (result != null) return result;
            }
        }
        return null;
    }

    private void capture(int width, int height) {
        capture(width, height, (finished ? "final-" : "") + width + "x" + height + ".png", 90);
    }

    private void capture(int width, int height, String filename, int frames) {
        FrameBuffer buffer = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        buffer.begin();
        try {
            getScreen().resize(width, height);
            for (int frame = 0; frame < frames; frame++) getScreen().render(1f / 30);
            Pixmap pixels = Pixmap.createFromFrameBuffer(0, 0, width, height);
            PixmapIO.PNG png = new PixmapIO.PNG();
            try {
                png.setFlipY(true);
                png.write(Gdx.files.absolute(System.getProperty("captures")).child(filename), pixels);
            } catch (IOException failure) {
                throw new IllegalStateException("Could not save poker capture", failure);
            } finally {
                png.dispose();
                pixels.dispose();
            }
        } finally {
            buffer.end();
            buffer.dispose();
        }
    }

    public static void main(String[] args) {
        var config = new Lwjgl3ApplicationConfiguration();
        config.setWindowedMode(960, 600);
        config.disableAudio(true);
        config.setInitialVisible(false);
        new Lwjgl3Application(new PokerCapture(), config);
    }
}
