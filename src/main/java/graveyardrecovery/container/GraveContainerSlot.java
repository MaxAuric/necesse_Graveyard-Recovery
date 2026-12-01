package graveyardrecovery.container;

import necesse.inventory.Inventory;
import necesse.inventory.InventoryItem;
import necesse.inventory.container.slots.ContainerSlot;

/**
 * Container slot for a grave: behaves like a standard chest slot so players can
 * freely swap, move, and temporarily place items while managing a full inventory.
 */
public class GraveContainerSlot extends ContainerSlot {

    public GraveContainerSlot(Inventory inventory, int inventorySlot) {
        super(inventory, inventorySlot);
    }

    @Override
    public String getItemInvalidError(InventoryItem item) {
        return null;
    }
}
