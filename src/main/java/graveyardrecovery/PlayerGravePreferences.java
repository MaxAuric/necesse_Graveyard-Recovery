package graveyardrecovery;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side cache of each connected player's personal gravestone style
 * and multiplayer looting permission preference.
 */
public class PlayerGravePreferences {

    public static class Pref {
        public final String gravestoneStyle;
        public final boolean allowOthersToLoot;

        public Pref(String gravestoneStyle, boolean allowOthersToLoot) {
            this.gravestoneStyle = GraveyardSettings.sanitizeStyle(gravestoneStyle);
            this.allowOthersToLoot = allowOthersToLoot;
        }
    }

    private static final ConcurrentHashMap<Long, Pref> PREFS = new ConcurrentHashMap<>();

    public static void set(long auth, String gravestoneStyle, boolean allowOthersToLoot) {
        PREFS.put(auth, new Pref(gravestoneStyle, allowOthersToLoot));
    }

    public static Pref get(long auth) {
        Pref pref = PREFS.get(auth);
        if (pref != null) {
            return pref;
        }
        // Fallback to local mod settings if running singleplayer / host before first sync
        if (GraveyardRecoveryMod.SETTINGS != null) {
            return new Pref(
                    GraveyardRecoveryMod.SETTINGS.gravestoneStyle,
                    GraveyardRecoveryMod.SETTINGS.allowOthersToLoot
            );
        }
        return new Pref(GraveMob.DEFAULT_STYLE, false);
    }
}
