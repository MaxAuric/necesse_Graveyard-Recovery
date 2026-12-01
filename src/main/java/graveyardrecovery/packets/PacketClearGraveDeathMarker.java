package graveyardrecovery.packets;

import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.client.Client;
import necesse.engine.network.client.ClientLevelManager;
import necesse.engine.util.LevelIdentifier;

import java.lang.reflect.Field;
import java.util.Iterator;
import java.util.LinkedList;

/**
 * Sent from server to client when a grave is emptied/removed (or an incursion level closes)
 * so the native red 'X' death marker disappears immediately from the map and minimap.
 */
public class PacketClearGraveDeathMarker extends Packet {

    public final LevelIdentifier levelIdentifier;
    public final int x;
    public final int y;
    public final boolean clearWholeLevel;

    private static Field deathLocationsField;

    public PacketClearGraveDeathMarker(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.levelIdentifier = new LevelIdentifier(reader);
        this.x = reader.getNextInt();
        this.y = reader.getNextInt();
        this.clearWholeLevel = reader.getNextBoolean();
    }

    public PacketClearGraveDeathMarker(LevelIdentifier levelIdentifier, int x, int y, boolean clearWholeLevel) {
        this.levelIdentifier = levelIdentifier;
        this.x = x;
        this.y = y;
        this.clearWholeLevel = clearWholeLevel;

        PacketWriter writer = new PacketWriter(this);
        levelIdentifier.writePacket(writer);
        writer.putNextInt(x);
        writer.putNextInt(y);
        writer.putNextBoolean(clearWholeLevel);
    }

    @Override
    @SuppressWarnings("unchecked")
    public void processClient(NetworkPacket packet, Client client) {
        if (client == null || client.levelManager == null || client.getLevel() == null) {
            return;
        }
        if (!client.getLevel().getIdentifier().equals(levelIdentifier)) {
            return;
        }

        try {
            if (deathLocationsField == null) {
                Field f = ClientLevelManager.class.getDeclaredField("deathLocations");
                f.setAccessible(true);
                deathLocationsField = f;
            }

            LinkedList<ClientLevelManager.ClientDeathLocation> list =
                    (LinkedList<ClientLevelManager.ClientDeathLocation>) deathLocationsField.get(client.levelManager);
            if (list == null || list.isEmpty()) {
                return;
            }

            Iterator<ClientLevelManager.ClientDeathLocation> it = list.iterator();
            while (it.hasNext()) {
                ClientLevelManager.ClientDeathLocation entry = it.next();
                if (entry == null || entry.location == null) {
                    continue;
                }
                boolean matches = clearWholeLevel
                        || (Math.abs(entry.location.x - x) <= 2 && Math.abs(entry.location.y - y) <= 2);
                if (matches) {
                    if (entry.drawElement != null) {
                        entry.drawElement.remove();
                    }
                    it.remove();
                    if (!clearWholeLevel) {
                        break;
                    }
                }
            }
        } catch (Throwable t) {
            System.err.println("[Graveyard Recovery] Failed to remove client death marker: " + t.getMessage());
        }
    }
}
