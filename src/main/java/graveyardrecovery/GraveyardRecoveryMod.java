package graveyardrecovery;

import necesse.engine.modLoader.annotations.ModEntry;
import necesse.engine.registries.MobRegistry;
import necesse.gfx.gameTexture.GameTexture;

import java.util.HashMap;
import java.util.Map;

@ModEntry
public class GraveyardRecoveryMod {

    public static final String[] NATIVE_GRAVESTONE_STYLES = new String[] {
            "gravestone1",
            "gravestone2",
            "cryptgravestone1",
            "cryptgravestone2"
    };

    private static final Map<String, GameTexture> GRAVESTONE_TEXTURES = new HashMap<>();

    public void init() {
        System.out.println("[Graveyard Recovery] Mod initialized for Necesse 1.4.0!");
        MobRegistry.registerMob(GraveMob.MOB_STRING_ID, GraveMob.class, false);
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
