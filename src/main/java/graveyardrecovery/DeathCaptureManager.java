package graveyardrecovery;

import necesse.engine.localization.message.GameMessage;
import necesse.entity.Entity;
import necesse.entity.pickup.ItemPickupEntity;
import necesse.inventory.InventoryItem;

import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates capturing ItemPickupEntities dropped by a dying player during
 * PlayerMob.onDeath -> ServerClient.die on the current server thread.
 */
public class DeathCaptureManager {

    public static class CapturedDrop {
        public final GraveItemEntry entry;
        public final ItemPickupEntity originalPickup;

        public CapturedDrop(GraveItemEntry entry, ItemPickupEntity originalPickup) {
            this.entry = entry;
            this.originalPickup = originalPickup;
        }
    }

    public static class CaptureSession {
        public final long ownerAuth;
        public final String ownerName;
        public final GameMessage deathMessage;
        public final String deathTimeText;
        public final String gravestoneStyle;
        public final boolean allowOthersToLoot;
        public final InventoryItem displayHelmet;
        public final List<CapturedDrop> drops = new ArrayList<>();

        public CaptureSession(
                long ownerAuth,
                String ownerName,
                GameMessage deathMessage,
                String deathTimeText,
                String gravestoneStyle,
                boolean allowOthersToLoot,
                InventoryItem displayHelmet
        ) {
            this.ownerAuth = ownerAuth;
            this.ownerName = ownerName;
            this.deathMessage = deathMessage;
            this.deathTimeText = deathTimeText;
            this.gravestoneStyle = gravestoneStyle;
            this.allowOthersToLoot = allowOthersToLoot;
            this.displayHelmet = displayHelmet;
        }
    }

    private static final ThreadLocal<CaptureSession> ACTIVE_SESSION = new ThreadLocal<>();

    public static void beginCapture(
            long ownerAuth,
            String ownerName,
            GameMessage deathMessage,
            String deathTimeText,
            String gravestoneStyle,
            boolean allowOthersToLoot,
            InventoryItem displayHelmet
    ) {
        ACTIVE_SESSION.set(new CaptureSession(ownerAuth, ownerName, deathMessage, deathTimeText, gravestoneStyle, allowOthersToLoot, displayHelmet));
    }

    public static CaptureSession endCapture() {
        CaptureSession session = ACTIVE_SESSION.get();
        ACTIVE_SESSION.remove();
        return session;
    }

    /**
     * Called from DeathPickupCapturePatch when an Entity is about to be added to an EntityList.
     * Returns true if the entity was captured into the active grave session and should NOT be spawned on the ground.
     */
    public static boolean tryCapture(Entity entity) {
        CaptureSession session = ACTIVE_SESSION.get();
        if (session == null || !(entity instanceof ItemPickupEntity)) {
            return false;
        }

        ItemPickupEntity pickup = (ItemPickupEntity) entity;
        if (pickup.item == null || pickup.playerDeathAuth != session.ownerAuth) {
            return false;
        }

        GraveItemEntry entry = new GraveItemEntry(
                pickup.item.copy(),
                pickup.deathInventoryID,
                pickup.deathInventorySlot,
                pickup.deathIsLocked
        );
        session.drops.add(new CapturedDrop(entry, pickup));
        return true;
    }
}
