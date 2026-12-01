package graveyardrecovery.patches;

import graveyardrecovery.DeathCaptureManager;
import graveyardrecovery.GraveItemEntry;
import graveyardrecovery.GraveMob;
import graveyardrecovery.PlayerGravePreferences;
import necesse.engine.GameDeathPenalty;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.engine.network.server.ServerClient;
import necesse.engine.world.WorldEntity;
import necesse.entity.mobs.Attacker;
import necesse.entity.mobs.DeathMessageTable;
import necesse.entity.mobs.PlayerMob;
import necesse.level.maps.Level;
import net.bytebuddy.asm.Advice;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * Hooks PlayerMob.onDeath to capture items dropped according to Necesse's native
 * GameDeathPenalty rules (skipping NONE and HARDCORE) and spawn a GraveMob.
 */
@ModMethodPatch(target = PlayerMob.class, name = "onDeath", arguments = {Attacker.class, HashSet.class})
public class PlayerDeathPatch {

    @Advice.OnMethodEnter
    static void onEnter(
            @Advice.This PlayerMob player,
            @Advice.Argument(0) Attacker attacker
    ) {
        if (player == null || !player.isServer()) {
            return;
        }

        ServerClient client = player.getServerClient();
        Level level = player.getLevel();
        if (client == null || client.isDead() || level == null || level.getServer() == null) {
            return;
        }

        GameDeathPenalty penalty = level.getServer().world.settings.deathPenalty;
        // NONE drops nothing; HARDCORE is permadeath (no grave spawned)
        if (penalty == GameDeathPenalty.NONE || penalty == GameDeathPenalty.HARDCORE) {
            return;
        }

        GameMessage deathMessage = DeathMessageTable.getDeathMessage(attacker, player.getLocalization());

        String timeText = "";
        WorldEntity worldEntity = level.getWorldEntity();
        if (worldEntity != null) {
            timeText = "Dia " + worldEntity.getDay() + " - " + worldEntity.getDayTimeReadable();
        }

        PlayerGravePreferences.Pref pref = PlayerGravePreferences.get(client.authentication);
        DeathCaptureManager.beginCapture(
                client.authentication,
                client.getName(),
                deathMessage,
                timeText,
                pref.gravestoneStyle,
                pref.allowOthersToLoot
        );
    }

    @Advice.OnMethodExit(onThrowable = Throwable.class)
    static void onExit(@Advice.This PlayerMob player) {
        DeathCaptureManager.CaptureSession session = DeathCaptureManager.endCapture();
        if (session == null || session.drops.isEmpty()) {
            return;
        }

        Level level = player != null ? player.getLevel() : null;
        if (level == null) {
            return;
        }

        try {
            List<GraveItemEntry> entries = new ArrayList<>(session.drops.size());
            for (DeathCaptureManager.CapturedDrop drop : session.drops) {
                entries.add(drop.entry);
            }

            GraveMob grave = new GraveMob();
            grave.configure(
                    session.ownerAuth,
                    session.ownerName,
                    session.deathMessage,
                    session.deathTimeText,
                    session.gravestoneStyle,
                    session.allowOthersToLoot,
                    entries
            );
            grave.setDeathMarkerPos(player.getX(), player.getY());
            grave.setPos(player.x, player.y, true);
            level.entityManager.mobs.add(grave);

            System.out.println("[Graveyard Recovery] Spawned grave for " + session.ownerName
                    + " with " + entries.size() + " item stack(s) at ("
                    + (int) player.x + ", " + (int) player.y + ") on " + level.getIdentifier());
        } catch (Throwable t) {
            // Defensive fallback: never lose player items if grave spawning fails
            System.err.println("[Graveyard Recovery] Failed to spawn grave, restoring ground drops: " + t.getMessage());
            t.printStackTrace();
            for (DeathCaptureManager.CapturedDrop drop : session.drops) {
                level.entityManager.pickups.add(drop.originalPickup);
            }
        }
    }
}
