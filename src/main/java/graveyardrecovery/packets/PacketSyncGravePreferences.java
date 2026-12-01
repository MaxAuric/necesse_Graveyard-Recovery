package graveyardrecovery.packets;

import graveyardrecovery.GraveyardSettings;
import graveyardrecovery.PlayerGravePreferences;
import necesse.engine.network.NetworkPacket;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;

/**
 * Sent from client to server on level join and whenever the player changes their
 * Graveyard Recovery preferences via the /grave menu.
 */
public class PacketSyncGravePreferences extends Packet {

    public final String gravestoneStyle;
    public final boolean allowOthersToLoot;
    public final boolean showHelmetOnGrave;

    public PacketSyncGravePreferences(byte[] data) {
        super(data);
        PacketReader reader = new PacketReader(this);
        this.gravestoneStyle = GraveyardSettings.sanitizeStyle(reader.getNextString());
        this.allowOthersToLoot = reader.getNextBoolean();
        this.showHelmetOnGrave = reader.getNextBoolean();
    }

    public PacketSyncGravePreferences(String gravestoneStyle, boolean allowOthersToLoot, boolean showHelmetOnGrave) {
        this.gravestoneStyle = GraveyardSettings.sanitizeStyle(gravestoneStyle);
        this.allowOthersToLoot = allowOthersToLoot;
        this.showHelmetOnGrave = showHelmetOnGrave;

        PacketWriter writer = new PacketWriter(this);
        writer.putNextString(this.gravestoneStyle);
        writer.putNextBoolean(this.allowOthersToLoot);
        writer.putNextBoolean(this.showHelmetOnGrave);
    }

    @Override
    public void processServer(NetworkPacket packet, Server server, ServerClient client) {
        if (client == null) {
            return;
        }
        PlayerGravePreferences.set(client.authentication, gravestoneStyle, allowOthersToLoot, showHelmetOnGrave);
    }
}
