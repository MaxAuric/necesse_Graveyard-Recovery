package graveyardrecovery.patches;

import graveyardrecovery.GraveyardRecoveryMod;
import graveyardrecovery.packets.PacketSyncGravePreferences;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.client.Client;
import necesse.engine.network.client.ClientLevelManager;
import necesse.level.maps.Level;
import net.bytebuddy.asm.Advice;

/**
 * Automatically syncs the player's saved gravestone style and multiplayer loot permission
 * to the server whenever the client loads/switches a level.
 */
@ModMethodPatch(target = ClientLevelManager.class, name = "setLevel", arguments = {Level.class})
public class ClientSyncPreferencesPatch {

    @Advice.OnMethodExit
    static void onExit(@Advice.FieldValue("client") Client client) {
        syncToServer(client);
    }

    public static void syncToServer(Client client) {
        if (client == null || client.network == null || GraveyardRecoveryMod.SETTINGS == null) {
            return;
        }
        client.network.sendPacket(new PacketSyncGravePreferences(
                GraveyardRecoveryMod.SETTINGS.gravestoneStyle,
                GraveyardRecoveryMod.SETTINGS.allowOthersToLoot,
                GraveyardRecoveryMod.SETTINGS.showHelmetOnGrave
        ));
    }
}
