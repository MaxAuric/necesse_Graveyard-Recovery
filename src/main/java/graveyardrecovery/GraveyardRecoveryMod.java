package graveyardrecovery;

import necesse.engine.modLoader.annotations.ModEntry;

@ModEntry
public class GraveyardRecoveryMod {

    public void init() {
        System.out.println("[Graveyard Recovery] Mod initialized for Necesse 1.4.0!");
    }

    public void initResources() {
        // Native game textures will be referenced here in upcoming phases
    }

    public void postInit() {
        // Post-initialization hooks if needed
    }

}
