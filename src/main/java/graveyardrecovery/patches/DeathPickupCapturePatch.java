package graveyardrecovery.patches;

import graveyardrecovery.DeathCaptureManager;
import necesse.engine.modLoader.annotations.ModMethodPatch;
import necesse.entity.Entity;
import necesse.entity.manager.EntityList;
import net.bytebuddy.asm.Advice;

/**
 * Intercepts EntityList.add(Entity) while a player death capture session is active
 * on the current thread so death-dropped ItemPickupEntities go into the GraveMob
 * instead of scattering on the ground.
 */
@ModMethodPatch(target = EntityList.class, name = "add", arguments = {Entity.class})
public class DeathPickupCapturePatch {

    @Advice.OnMethodEnter(skipOn = Advice.OnNonDefaultValue.class)
    static boolean onEnter(@Advice.Argument(0) Entity entity) {
        return DeathCaptureManager.tryCapture(entity);
    }
}
