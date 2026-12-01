package graveyardrecovery.container;

import graveyardrecovery.GraveMob;
import necesse.engine.network.NetworkClient;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.server.ServerClient;
import necesse.inventory.Inventory;
import necesse.inventory.container.customAction.EmptyCustomAction;
import necesse.inventory.container.mob.MobContainer;

/**
 * Container opened when a player right-clicks a grave but does not have enough free
 * inventory space to auto-collect everything at once.
 */
public class GraveContainer extends MobContainer {

    public final GraveMob grave;
    public final Inventory graveInventory;
    public final int GRAVE_START;
    public final int GRAVE_END;
    public final EmptyCustomAction lootAllButton;

    public GraveContainer(NetworkClient client, int uniqueSeed, GraveMob grave, Packet content) {
        super(client, uniqueSeed, grave);
        this.grave = grave;

        if (client.isServer()) {
            this.graveInventory = grave.getGraveInventory();
        } else {
            PacketReader reader = new PacketReader(content);
            this.graveInventory = Inventory.getInventory(reader);
        }

        int start = -1;
        int end = -1;
        for (int i = 0; i < graveInventory.getSize(); i++) {
            int index = addSlot(new GraveContainerSlot(graveInventory, i));
            if (start == -1) {
                start = index;
            }
            end = index;
        }
        this.GRAVE_START = start;
        this.GRAVE_END = end;

        if (GRAVE_START != -1 && GRAVE_END != -1) {
            addQuickTransferOption(GRAVE_START, GRAVE_END, CLIENT_INVENTORY_START, CLIENT_INVENTORY_END);
        }

        this.lootAllButton = registerAction(new EmptyCustomAction() {
            @Override
            protected void run() {
                if (client.isServer()) {
                    grave.lootAllPossible(client.playerMob);
                    if (!grave.hasAnyItems()) {
                        grave.finishAndRemove();
                        close();
                    } else {
                        new GraveInventorySyncEvent(grave.getGraveInventory()).applyAndSendToClient(client.getServerClient());
                    }
                }
            }
        });

        subscribeEvent(GraveInventorySyncEvent.class, e -> true, () -> true);
        onEvent(GraveInventorySyncEvent.class, event -> {
            if (client.isClient()) {
                Inventory synced = Inventory.getInventory(event.inventoryContent);
                int count = Math.min(graveInventory.getSize(), synced.getSize());
                for (int i = 0; i < count; i++) {
                    graveInventory.setItem(i, synced.getItem(i));
                }
            }
        });
    }

    @Override
    public void lootAllControlPressed() {
        lootAllButton.runAndSend();
    }

    @Override
    public void tick() {
        super.tick();
        if (client.isServer()) {
            if (grave.removed() || !grave.hasAnyItems()) {
                if (!grave.removed()) {
                    grave.finishAndRemove();
                }
                close();
            }
        }
    }

    @Override
    public boolean isValid(ServerClient client) {
        return super.isValid(client) && grave != null && !grave.removed() && grave.hasAnyItems();
    }
}
