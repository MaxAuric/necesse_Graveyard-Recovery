package graveyardrecovery.container;

import necesse.inventory.Inventory;
import necesse.inventory.InventoryItem;
import necesse.inventory.container.slots.ContainerSlot;

/**
 * Container slot for a grave: allows taking items out, but forbids placing new items in.
 */
public class GraveContainerSlot extends ContainerSlot {

    public GraveContainerSlot(Inventory inventory, int inventorySlot) {
        super(inventory, inventorySlot);
    }

    @Override
    public String getItemInvalidError(InventoryItem item) {
        // Allow clearing/taking items (item == null), block inserting items into the grave
        return item == null ? null : "";
    }
}
