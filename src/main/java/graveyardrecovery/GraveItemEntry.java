package graveyardrecovery;

import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.inventory.InventoryItem;

/**
 * Represents a single item stored inside a grave together with the exact
 * player inventory slot it came from, enabling Valheim-style auto-equip.
 */
public class GraveItemEntry {

    public final InventoryItem item;
    public final int inventoryID;
    public final int inventorySlot;
    public final boolean isLocked;

    public GraveItemEntry(InventoryItem item, int inventoryID, int inventorySlot, boolean isLocked) {
        this.item = item;
        this.inventoryID = inventoryID;
        this.inventorySlot = inventorySlot;
        this.isLocked = isLocked;
    }

    public SaveData getSaveData(String name) {
        SaveData save = new SaveData(name);
        save.addInt("inventoryID", inventoryID);
        save.addInt("inventorySlot", inventorySlot);
        save.addBoolean("isLocked", isLocked);
        save.addSaveData(item.getSaveData("item"));
        return save;
    }

    public static GraveItemEntry fromLoadData(LoadData save) {
        if (save == null) {
            return null;
        }
        LoadData itemSave = save.getFirstLoadDataByName("item");
        if (itemSave == null) {
            return null;
        }
        InventoryItem loadedItem = InventoryItem.fromLoadData(itemSave);
        if (loadedItem == null) {
            return null;
        }
        int invID = save.getInt("inventoryID", -1, false);
        int invSlot = save.getInt("inventorySlot", -1, false);
        boolean locked = save.getBoolean("isLocked", false, false);
        return new GraveItemEntry(loadedItem, invID, invSlot, locked);
    }
}
