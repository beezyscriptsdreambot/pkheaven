package Gui;

import org.dreambot.api.methods.map.Area;
import org.dreambot.api.methods.interactive.Players;

public class AreaHelper {

    public static final Area WILDERNESS    = new Area(3081, 3526, 3103, 3523);
    public static final Area GRAND_EXCHANGE = new Area(3158, 3494, 3170, 3484);
    public static final Area LUMBRIDGE     = new Area(3200, 3195, 3245, 3240);
    public static final Area FALADOR       = new Area(2961, 3384, 2969, 3376);
    public static final Area EDGEVILLE     = new Area(3097, 3488, 3091, 3498);
    public static final Area FEROX_ENCLAVE = new Area(3131, 3633, 3138, 3626);

    public static Area getAreaForName(String name) {
        if (name == null) return null;
        switch (name) {
            case "Wilderness ditch": return WILDERNESS;
            case "Grand Exchange":   return GRAND_EXCHANGE;
            case "Lumbridge":        return LUMBRIDGE;
            case "Falador":          return FALADOR;
            case "Edgeville":        return EDGEVILLE;
            case "Ferox Enclave":    return FEROX_ENCLAVE;
            default:                 return null;
        }
    }

    public static boolean isInSelectedArea() {
        TrackerGui gui = TrackerGui.getInstance();
        if (gui == null) return false;
        Area area = getAreaForName(gui.getSelectedArea());
        if (area == null) return false;
        return area.contains(Players.getLocal().getTile());
    }

    public static boolean isNotInSelectedArea() {
        return !isInSelectedArea();
    }
}