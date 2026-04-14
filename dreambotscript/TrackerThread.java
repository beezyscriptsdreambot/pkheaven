import org.dreambot.api.methods.interactive.Players;
import org.dreambot.api.methods.grandexchange.LivePrices;
import org.dreambot.api.wrappers.interactive.Player;

import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

public class TrackerThread extends Thread {

    private static final String API_KEY = "changeme";
    private static final String BACKEND_URL = "http://localhost:3000/update";
    private static final int ITEM_OFFSET = 2048;
    private static final int INTERVAL_MS = 500;

    private final Map<String, String> lastPositions = new HashMap<>();
    private volatile boolean running = true;

    public TrackerThread() {
        setName("PlayerTrackerThread");
        setDaemon(true);
    }

    public void shutdown() {
        running = false;
    }

    @Override
    public void run() {
        while (running) {
            try {
                scanAndSend();
                Thread.sleep(INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
            }
        }
    }

    private void scanAndSend() {
        List<Player> nearbyPlayers = Players.all(p ->
                p != null &&
                        p.getName() != null &&
                        !p.getName().equals(Players.getLocal().getName())
        );

        if (nearbyPlayers.isEmpty()) {
            lastPositions.clear();
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\"apiKey\":\"").append(escapeJson(API_KEY)).append("\",\"players\":[");
        int count = 0;

        for (Player player : nearbyPlayers) {
            if (player.getTile() == null) continue;

            int x = player.getTile().getX();
            int y = player.getTile().getY();
            String name = player.getName();
            String posKey = x + "," + y;

            if (posKey.equals(lastPositions.get(name))) continue;
            lastPositions.put(name, posKey);

            long gearValue = calculateGearValue(player);
            String gear = buildGearJson(player);
            String region = getRegionName(x, y);
            boolean inCombat = player.isInCombat();
            int combatLevel = player.getLevel();

            if (count > 0) sb.append(",");
            sb.append("{")
                    .append("\"name\":\"").append(escapeJson(name)).append("\",")
                    .append("\"x\":").append(x).append(",")
                    .append("\"y\":").append(y).append(",")
                    .append("\"gear\":").append(gear).append(",")
                    .append("\"gearValue\":").append(gearValue).append(",")
                    .append("\"region\":\"").append(escapeJson(region)).append("\",")
                    .append("\"combatLevel\":").append(combatLevel).append(",")
                    .append("\"inCombat\":").append(inCombat)
                    .append("}");
            count++;
        }

        lastPositions.keySet().retainAll(
                nearbyPlayers.stream().map(Player::getName).collect(Collectors.toSet())
        );

        if (count == 0) return;

        sb.append("]}");
        sendHttp(sb.toString());
    }

    private long calculateGearValue(Player player) {
        int[] appearance = player.getAppearance();
        if (appearance == null) return 0L;
        long total = 0L;
        for (int raw : appearance) {
            int itemId = raw - ITEM_OFFSET;
            if (itemId <= 0) continue;
            int price = LivePrices.get(itemId);
            if (price > 0) total += price;
        }
        return total;
    }

    private String buildGearJson(Player player) {
        int[] appearance = player.getAppearance();
        if (appearance == null) return "[]";
        StringBuilder gb = new StringBuilder("[");
        boolean first = true;
        for (int slot = 0; slot < appearance.length; slot++) {
            int itemId = appearance[slot] - ITEM_OFFSET;
            if (itemId <= 0) continue;
            int price = LivePrices.get(itemId);
            if (price <= 0) continue;
            if (!first) gb.append(",");
            gb.append("{")
                    .append("\"slot\":").append(slot).append(",")
                    .append("\"itemId\":").append(itemId).append(",")
                    .append("\"price\":").append(price)
                    .append("}");
            first = false;
        }
        gb.append("]");
        return gb.toString();
    }

    private void sendHttp(String json) {
        new Thread(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(BACKEND_URL).openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setDoOutput(true);
                conn.setConnectTimeout(3000);
                conn.setReadTimeout(3000);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(json.getBytes("UTF-8"));
                }
                conn.getResponseCode();
                conn.disconnect();
            } catch (Exception ignored) {}
        }).start();
    }

    private String getRegionName(int x, int y) {
        if (x >= 3200 && x <= 3245 && y >= 3195 && y <= 3240) return "Lumbridge";
        if (x >= 3195 && x <= 3240 && y >= 3415 && y <= 3445) return "Varrock";
        if (x >= 3155 && x <= 3175 && y >= 3480 && y <= 3510) return "Grand Exchange";
        if (x >= 2955 && x <= 3000 && y >= 3330 && y <= 3380) return "Falador";
        if (x >= 3080 && x <= 3110 && y >= 3485 && y <= 3515) return "Edgeville";
        if (x >= 3075 && x <= 3110 && y >= 3240 && y <= 3270) return "Draynor Village";
        if (x >= 3075 && x <= 3095 && y >= 3415 && y <= 3435) return "Barbarian Village";
        if (x >= 3280 && x <= 3310 && y >= 3155 && y <= 3185) return "Al Kharid";
        if (y >= 3520 && y <= 3970) return "Wilderness";
        return "Unknown (" + x + ", " + y + ")";
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }
}