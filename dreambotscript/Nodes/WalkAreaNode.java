package Nodes;

import Gui.TrackerGui;
import Gui.AreaHelper;
import org.dreambot.api.methods.interactive.Players;
import org.dreambot.api.methods.map.Area;
import org.dreambot.api.methods.walking.impl.Walking;
import org.dreambot.api.script.TaskNode;
import org.dreambot.api.utilities.Sleep;


public class WalkAreaNode extends TaskNode {



    @Override
    public int priority() {

        return 90;
    }

    @Override
    public boolean accept() {
        TrackerGui gui = TrackerGui.getInstance();
        if (gui == null || !gui.isStarted()) return false;
        return AreaHelper.isNotInSelectedArea();

    }

    @Override
    public int execute() {
        Area targetArea = AreaHelper.getAreaForName(TrackerGui.getInstance().getSelectedArea());
        if(Walking.walk(targetArea)){
            Sleep.sleepUntil(()-> targetArea.contains(Players.getLocal()), 2500);
        }


        return 0;
    }
}
