package graveyardrecovery.commands;

import graveyardrecovery.GraveyardRecoveryMod;
import necesse.engine.commands.CommandLog;
import necesse.engine.commands.ModularChatCommand;
import necesse.engine.commands.PermissionLevel;
import necesse.engine.network.client.Client;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.Server;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;

/**
 * Chat command /grave (available to all players, no cheats required) to open
 * the Graveyard Recovery configuration menu.
 */
public class GraveSettingsCommand extends ModularChatCommand {

    public GraveSettingsCommand() {
        super("grave", "Abre el menu de configuracion de Graveyard Recovery", PermissionLevel.USER, false);
    }

    @Override
    public void runModular(Client client, Server server, ServerClient serverClient, Object[] args, String[] errors, CommandLog commandLog) {
        if (serverClient == null) {
            commandLog.add("Este comando solo puede usarse desde un jugador conectado.");
            return;
        }
        ContainerRegistry.openAndSendContainer(
                serverClient,
                new PacketOpenContainer(GraveyardRecoveryMod.GRAVE_SETTINGS_CONTAINER)
        );
    }
}
