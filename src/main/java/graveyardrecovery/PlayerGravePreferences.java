package graveyardrecovery;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side cache of each connected player's personal gravestone style,
 * multiplayer looting permission, and helmet-on-grave preference.
 */
public class PlayerGravePreferences {

    public static class Pref {
        public final String gravestoneStyle;
        public final boolean allowOthersToLoot;
        public final boolean showHelmetOnGrave;

        public Pref(String gravestoneStyle, boolean allowOthersToLoot, boolean showHelmetOnGrave) {
            this.gravestoneStyle = GraveyardSettings.sanitizeStyle(gravestoneStyle);
            this.allowOthersToLoot = allowOthersToLoot;
            this.showHelmetOnGrave = showHelmetOnGrave;
        }
    }

    private static final ConcurrentHashMap<Long, Pref> PREFS = new ConcurrentHashMap<>();

    public static void set(long auth, String gravestoneStyle, boolean allowOthersToLoot, boolean showHelmetOnGrave) {
        PREFS.put(auth, new Pref(gravestoneStyle, allowOthersToLoot, showHelmetOnGrave));
    }

    public static Pref get(long auth) {
        Pref pref = PREFS.get(auth);
        if (pref != null) {
            return pref;
        }
        if (GraveyardRecoveryMod.SETTINGS != null) {
            return new Pref(
                    GraveyardRecoveryMod.SETTINGS.gravestoneStyle,
                    GraveyardRecoveryMod.SETTINGS.allowOthersToLoot,
                    GraveyardRecoveryMod.SETTINGS.showHelmetOnGrave
            );
        }
        return new Pref(GraveMob.DEFAULT_STYLE, false, true);
    }
}
