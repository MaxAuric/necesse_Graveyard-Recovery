package graveyardrecovery.patches;

import graveyardrecovery.packets.PacketClearGraveDeathMarker;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.server.ServerClient;
import necesse.engine.util.LevelIdentifier;
import necesse.engine.util.WorldDeathLocation;
import necesse.engine.world.LevelManager;
import necesse.engine.world.ReturnedObjects;
import necesse.engine.world.World;
import net.bytebuddy.asm.Advice;

import java.util.ArrayList;
import java.util.List;

/**
 * When a temporary level (such as a closed Incursion) is deleted, any grave inside it
 * is permanently lost and we clean up all orphaned 'X' death markers pointing to that level.
 */
@ModMethodPatch(target = LevelManager.class, name = "deleteLevel", arguments = {LevelIdentifier.class, ReturnedObjects.class})
public class IncursionDeleteLevelPatch {

    @Advice.OnMethodExit
    static void onExit(
            @Advice.FieldValue("world") World world,
            @Advice.Argument(0) LevelIdentifier deletedLevelId
    ) {
        onLevelDeleted(world, deletedLevelId);
    }

    public static void onLevelDeleted(World world, LevelIdentifier deletedLevelId) {
        if (world == null || world.server == null || deletedLevelId == null) {
            return;
        }
        world.server.streamClients().forEach(client -> clearMarkersForLevel(client, deletedLevelId));
    }

    public static void clearMarkersForLevel(ServerClient client, LevelIdentifier deletedLevelId) {
        if (client == null || deletedLevelId == null) {
            return;
        }
        List<WorldDeathLocation> toRemove = new ArrayList<>();
        for (WorldDeathLocation loc : client.getDeathLocations()) {
            if (loc != null && deletedLevelId.equals(loc.levelIdentifier)) {
                toRemove.add(loc);
            }
        }
        if (toRemove.isEmpty()) {
            return;
        }
        for (WorldDeathLocation loc : toRemove) {
            client.removeDeathLocation(loc.levelIdentifier, loc.x, loc.y);
        }
        client.sendPacket(new PacketClearGraveDeathMarker(deletedLevelId, 0, 0, true));
    }
}
