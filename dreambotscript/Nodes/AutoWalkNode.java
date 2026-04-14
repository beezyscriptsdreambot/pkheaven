package Nodes;

import Gui.TrackerGui;
import Gui.AreaHelper;
import org.dreambot.api.methods.map.Area;
import org.dreambot.api.methods.walking.impl.Walking;
import org.dreambot.api.script.TaskNode;
import org.dreambot.api.utilities.Sleep;


public class AutoWalkNode extends TaskNode {



    @Override
    public int priority() {

        return 80;
    }

    @Override
    public boolean accept() {
        TrackerGui gui = TrackerGui.getInstance();
        if (gui == null || !gui.isStarted()) return false;
        return TrackerGui.getInstance().isAutoWalk();

    }

    @Override
    public int execute() {
        Area targetArea = AreaHelper.getAreaForName(TrackerGui.getInstance().getSelectedArea());
        if(Walking.walkOnScreen(targetArea.getRandomTile())){
            Sleep.sleep(25000, 45000);
        }


        return 0;
    }
}
