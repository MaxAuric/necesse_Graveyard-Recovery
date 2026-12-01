package graveyardrecovery.container;

import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.inventory.Inventory;
import necesse.inventory.container.events.ContainerEvent;

/**
 * Syncs the grave inventory content from server to client after a partial Loot All action.
 */
public class GraveInventorySyncEvent extends ContainerEvent {

    public final Packet inventoryContent;

    public GraveInventorySyncEvent(Inventory inventory) {
        this.inventoryContent = inventory.getContentPacket();
    }

    public GraveInventorySyncEvent(PacketReader reader) {
        super(reader);
        this.inventoryContent = reader.getNextContentPacket();
    }

    @Override
    public void write(PacketWriter writer) {
        writer.putNextContentPacket(inventoryContent);
    }
}
