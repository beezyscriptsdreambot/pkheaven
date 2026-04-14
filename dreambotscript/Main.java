import Gui.TrackerGui;
import Nodes.AutoWalkNode;
import Nodes.WalkAreaNode;
import Nodes.WorldHopNode;
import org.dreambot.api.script.Category;
import org.dreambot.api.script.ScriptManifest;
import org.dreambot.api.script.impl.TaskScript;



import java.awt.*;
import javax.swing.SwingUtilities;


@ScriptManifest(
        name = "Beezy's PK Heaven Script",
        description = "Sends player positions, gear and combat data to the tracker server.",
        author = "Beezy",
        version = 1.4,
        category = Category.MISC
)
public class Main extends TaskScript {

    private TrackerThread tracker;
    private TrackerGui gui;



    @Override
    public void onStart() {
        try {
            SwingUtilities.invokeAndWait(() -> {
                TrackerGui.createInstance();
                gui = TrackerGui.getInstance();
                gui.setOnStartListener(() -> {
                    tracker = new TrackerThread(gui.isTrackSelf());
                    tracker.start();
                    log(
                            "Script started! Area: " + gui.getSelectedArea() +
                                    " | Track self: " + gui.isTrackSelf()
                    );
                });
                gui.setVisible(true);
            });
        } catch (Exception e) {
            log("Gui error: " + e.getMessage());
        }

        addNodes(new WorldHopNode());
        addNodes(new WalkAreaNode());
        addNodes(new AutoWalkNode());
    }

    @Override
    public void onExit() {
        if (gui != null) {
            SwingUtilities.invokeLater(() -> gui.dispose());
        }
        if (tracker != null) tracker.shutdown();
    }

    @Override
    public void onPaint(Graphics2D g) {

    }





}