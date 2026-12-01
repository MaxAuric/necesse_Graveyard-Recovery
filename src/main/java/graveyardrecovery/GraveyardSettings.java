package graveyardrecovery;

import necesse.engine.modLoader.ModSettings;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;

/**
 * Persistent client/mod settings for Graveyard Recovery.
 * Saved automatically by Necesse to cfg/mods/maxauric.graveyardrecovery.cfg.
 */
public class GraveyardSettings extends ModSettings {

    public String gravestoneStyle = GraveMob.DEFAULT_STYLE;
    public boolean allowOthersToLoot = false;
    public boolean showHelmetOnGrave = true;

    @Override
    public void addSaveData(SaveData data) {
        data.addSafeString("gravestoneStyle", sanitizeStyle(gravestoneStyle));
        data.addBoolean("allowOthersToLoot", allowOthersToLoot);
        data.addBoolean("showHelmetOnGrave", showHelmetOnGrave);
    }

    @Override
    public void applyLoadData(LoadData data) {
        gravestoneStyle = sanitizeStyle(data.getSafeString("gravestoneStyle", gravestoneStyle, false));
        allowOthersToLoot = data.getBoolean("allowOthersToLoot", allowOthersToLoot, false);
        showHelmetOnGrave = data.getBoolean("showHelmetOnGrave", showHelmetOnGrave, false);
    }

    public static String sanitizeStyle(String style) {
        if (style != null) {
            for (String valid : GraveyardRecoveryMod.NATIVE_GRAVESTONE_STYLES) {
                if (valid.equals(style)) {
                    return valid;
                }
            }
        }
        return GraveMob.DEFAULT_STYLE;
    }
}
