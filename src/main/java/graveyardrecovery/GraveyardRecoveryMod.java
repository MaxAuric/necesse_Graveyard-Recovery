package graveyardrecovery;

import graveyardrecovery.commands.GraveSettingsCommand;
import graveyardrecovery.container.GraveContainer;
import graveyardrecovery.container.GraveContainerForm;
import graveyardrecovery.container.GraveInventorySyncEvent;
import graveyardrecovery.container.GraveSettingsContainer;
import graveyardrecovery.container.GraveSettingsContainerForm;
import graveyardrecovery.packets.PacketClearGraveDeathMarker;
import graveyardrecovery.packets.PacketSyncGravePreferences;
import necesse.engine.commands.CommandsManager;
import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.registries.MobRegistry;
import necesse.engine.registries.PacketRegistry;
import necesse.gfx.gameTexture.GameTexture;
import necesse.inventory.container.events.ContainerEventRegistry;

import java.util.HashMap;
import java.util.Map;

@ModEntry
public class GraveyardRecoveryMod {

    public static final String[] NATIVE_GRAVESTONE_STYLES = new String[] {
            "gravestone1",
            "gravestone2",
            "cryptgravestone1",
            "cryptgravestone2",
            "katanastone"
    };

    public static GraveyardSettings SETTINGS;
    public static int GRAVE_CONTAINER;
    public static int GRAVE_SETTINGS_CONTAINER;

    private static final Map<String, GameTexture> GRAVESTONE_TEXTURES = new HashMap<>();

    public GraveyardSettings initSettings() {
        SETTINGS = new GraveyardSettings();
        return SETTINGS;
    }

    public void init() {
        System.out.println("[Graveyard Recovery] Mod initialized for Necesse 1.4.0!");
        MobRegistry.registerMob(GraveMob.MOB_STRING_ID, GraveMob.class, false);

        GRAVE_CONTAINER = ContainerRegistry.registerMobContainer(
                (client, uniqueSeed, mob, content) -> new GraveContainerForm(client, new GraveContainer(client.getClient(), uniqueSeed, (GraveMob) mob, content)),
                (client, uniqueSeed, mob, content, serverObject) -> new GraveContainer(client, uniqueSeed, (GraveMob) mob, content)
        );
        GRAVE_SETTINGS_CONTAINER = ContainerRegistry.registerContainer(
                (client, uniqueSeed, content) -> new GraveSettingsContainerForm(client, new GraveSettingsContainer(client.getClient(), uniqueSeed)),
                (client, uniqueSeed, content, serverObject) -> new GraveSettingsContainer(client, uniqueSeed)
        );

        ContainerEventRegistry.registerUpdate(GraveInventorySyncEvent.class);
        PacketRegistry.registerPacket(PacketClearGraveDeathMarker.class);
        PacketRegistry.registerPacket(PacketSyncGravePreferences.class);
        CommandsManager.registerServerCommand(new GraveSettingsCommand());
    }

    public void initResources() {
        GRAVESTONE_TEXTURES.clear();
        for (String style : NATIVE_GRAVESTONE_STYLES) {
            GRAVESTONE_TEXTURES.put(style, GameTexture.fromFile("objects/" + style));
        }
    }

    public void postInit() {
        // Post-initialization hooks if needed
    }

    public static GameTexture getGravestoneTexture(String style) {
        GameTexture texture = GRAVESTONE_TEXTURES.get(style);
        if (texture != null) {
            return texture;
        }
        return GRAVESTONE_TEXTURES.get(GraveMob.DEFAULT_STYLE);
    }
}
