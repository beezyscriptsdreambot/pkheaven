package Nodes;

import Gui.TrackerGui;
import org.dreambot.api.methods.world.Worlds;
import org.dreambot.api.methods.worldhopper.WorldHopper;
import org.dreambot.api.script.TaskNode;
import org.dreambot.api.utilities.Logger;
import org.dreambot.api.utilities.Sleep;


public class WorldHopNode extends TaskNode {

    @Override
    public int priority() {

        return 100;
    }

    @Override
    public boolean accept() {
        TrackerGui gui = TrackerGui.getInstance();
        if (gui == null || !gui.isStarted()) return false;
        return TrackerGui.getInstance().getWorld() != -1 &&  !TrackerGui.getInstance().isAutoHop() && Worlds.getCurrentWorld() != TrackerGui.getInstance().getWorld();

    }

    @Override
    public int execute() {
        if(WorldHopper.hopWorld(TrackerGui.getInstance().getWorld())){
            Logger.log("Hopping to world: " + TrackerGui.getInstance().getWorld());
            Sleep.sleepUntil(()-> Worlds.getCurrentWorld() == TrackerGui.getInstance().getWorld(), 5000);
        }

        return 0;
    }
}
