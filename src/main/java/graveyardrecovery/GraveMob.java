package graveyardrecovery;

import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.network.NetworkClient;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.entity.mobs.Attacker;
import necesse.entity.mobs.Mob;
import necesse.entity.mobs.MobDrawable;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.mobs.friendly.human.HumanMob;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.DrawOptions;
import necesse.gfx.drawables.OrderableDrawables;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.level.maps.Level;
import necesse.level.maps.light.GameLight;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/**
 * Indestructible grave entity that stores a player's dropped items on death.
 * Implemented as a non-colliding, invulnerable Mob so that tiles, stalactites,
 * chests, and boss arena effects can never overwrite or destroy it.
 */
public class GraveMob extends Mob {

    public static final String MOB_STRING_ID = "graveyardrecovery_grave";
    public static final String DEFAULT_STYLE = "gravestone1";

    private long ownerAuth = -1L;
    private String ownerName = "";
    private GameMessage deathMessage = new StaticMessage("");
    private String deathTimeText = "";
    private String gravestoneStyle = DEFAULT_STYLE;
    private int syncedItemCount = 0;

    private final ArrayList<GraveItemEntry> storedItems = new ArrayList<>();

    // Required empty constructor for Necesse MobRegistry
    public GraveMob() {
        super(100);
        setSpeed(0f);
        setFriction(10f);
        this.shouldSave = true;
        this.canDespawn = false;

        // No physical collision so it never blocks players, mobs, or bosses
        this.collision = new Rectangle(0, 0, 0, 0);
        this.hitBox = new Rectangle(-12, -12, 24, 24);
        this.selectBox = new Rectangle(-14, -36, 28, 42);
    }

    public void configure(
            long ownerAuth,
            String ownerName,
            GameMessage deathMessage,
            String deathTimeText,
            String gravestoneStyle,
            List<GraveItemEntry> items
    ) {
        this.ownerAuth = ownerAuth;
        this.ownerName = ownerName != null ? ownerName : "";
        this.deathMessage = deathMessage != null ? deathMessage : new StaticMessage("");
        this.deathTimeText = deathTimeText != null ? deathTimeText : "";
        this.gravestoneStyle = (gravestoneStyle != null && !gravestoneStyle.isEmpty()) ? gravestoneStyle : DEFAULT_STYLE;
        this.storedItems.clear();
        if (items != null) {
            this.storedItems.addAll(items);
        }
        this.syncedItemCount = this.storedItems.size();
    }

    public long getOwnerAuth() {
        return ownerAuth;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public GameMessage getDeathMessage() {
        return deathMessage;
    }

    public String getDeathTimeText() {
        return deathTimeText;
    }

    public String getGravestoneStyle() {
        return gravestoneStyle;
    }

    public ArrayList<GraveItemEntry> getStoredItems() {
        return storedItems;
    }

    public int getItemCount() {
        return isServer() ? storedItems.size() : syncedItemCount;
    }

    // --- Indestructibility & Non-interference ---

    @Override
    public boolean canTakeDamage() {
        return false;
    }

    @Override
    public boolean canBeHit(Attacker attacker) {
        return false;
    }

    @Override
    public boolean canBeTargeted(Mob attacker, NetworkClient attackerClient) {
        return false;
    }

    @Override
    public boolean canBeTargetedByHumans(HumanMob attacker) {
        return false;
    }

    @Override
    public boolean canBePushed(Mob other) {
        return false;
    }

    @Override
    public boolean isHealthBarVisible() {
        return false;
    }

    @Override
    public boolean canDespawn() {
        return false;
    }

    @Override
    public boolean shouldSave() {
        return true;
    }

    @Override
    public GameMessage getLocalization() {
        if (ownerName != null && !ownerName.isEmpty()) {
            return new StaticMessage("Tumba de " + ownerName);
        }
        return new StaticMessage("Tumba");
    }

    // --- Ticks & Ghostly Glow ---

    @Override
    public void clientTick() {
        super.clientTick();
        Level level = getLevel();
        if (level != null && level.lightManager != null) {
            // Soft ghostly cyan/blue glow in the dark
            level.lightManager.refreshParticleLightFloat(x, y, 200f, 0.55f, 95);
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        // Keep stationary at exact death coordinates
        this.dx = 0f;
        this.dy = 0f;
    }

    // --- Rendering (reusing native GravestoneObject textures) ---

    @Override
    protected void addDrawables(
            List<MobDrawable> list,
            OrderableDrawables tileList,
            OrderableDrawables topList,
            Level level,
            int x,
            int y,
            TickManager tickManager,
            GameCamera camera,
            PlayerMob perspective
    ) {
        super.addDrawables(list, tileList, topList, level, x, y, tickManager, camera, perspective);
        GameTexture texture = GraveyardRecoveryMod.getGravestoneTexture(gravestoneStyle);
        if (texture == null) {
            return;
        }

        GameLight light = level.getLightLevel(getTileX(), getTileY());
        int drawX = camera.getDrawX(x) - 16;
        int drawY = camera.getDrawY(y) - 16;

        // Rotation 2 is front-facing in Necesse's native gravestone sprite sheets
        int rotation = 2;
        int texHeight = texture.getHeight();
        int bodyHeight = Math.max(32, texHeight - 32);

        // Ground base (bottom 32px row)
        if (texHeight >= 64) {
            DrawOptions groundOptions = texture.initDraw()
                    .sprite(rotation, (texHeight / 32) - 1, 32)
                    .light(light)
                    .pos(drawX, drawY);
            tileList.add(tm -> groundOptions.draw());
        }

        // Gravestone body
        int bodyDrawY = drawY - (bodyHeight - 32);
        DrawOptions bodyOptions = texture.initDraw()
                .sprite(rotation, 0, 32, bodyHeight)
                .light(light)
                .pos(drawX, bodyDrawY);

        list.add(new MobDrawable() {
            @Override
            public void draw(TickManager tm) {
                bodyOptions.draw();
            }
        });
    }

    // --- Hover Tooltip (preview of stored metadata) ---

    @Override
    protected void addHoverTooltips(ListGameTooltips tooltips, boolean debug) {
        super.addHoverTooltips(tooltips, debug);
        if (deathMessage != null) {
            String cause = deathMessage.translate();
            if (cause != null && !cause.isEmpty()) {
                tooltips.add(cause);
            }
        }
        if (deathTimeText != null && !deathTimeText.isEmpty()) {
            tooltips.add(deathTimeText);
        }
        tooltips.add("Objetos guardados: " + getItemCount());
    }

    // --- Network Sync (Server -> Client) ---

    @Override
    public void setupSpawnPacket(PacketWriter writer) {
        super.setupSpawnPacket(writer);
        writer.putNextLong(ownerAuth);
        writer.putNextString(ownerName != null ? ownerName : "");
        GameMessage msg = deathMessage != null ? deathMessage : new StaticMessage("");
        msg.writePacket(writer);
        writer.putNextString(deathTimeText != null ? deathTimeText : "");
        writer.putNextString(gravestoneStyle != null ? gravestoneStyle : DEFAULT_STYLE);
        writer.putNextInt(storedItems.size());
    }

    @Override
    public void applySpawnPacket(PacketReader reader) {
        super.applySpawnPacket(reader);
        this.ownerAuth = reader.getNextLong();
        this.ownerName = reader.getNextString();
        this.deathMessage = GameMessage.fromPacket(reader);
        this.deathTimeText = reader.getNextString();
        this.gravestoneStyle = reader.getNextString();
        this.syncedItemCount = reader.getNextInt();
    }

    // --- World Persistence (Save / Load) ---

    @Override
    public void addSaveData(SaveData save) {
        super.addSaveData(save);
        save.addLong("ownerAuth", ownerAuth);
        save.addSafeString("ownerName", ownerName != null ? ownerName : "");
        if (deathMessage != null) {
            save.addSaveData(deathMessage.getSaveData("deathMessage"));
        }
        save.addSafeString("deathTimeText", deathTimeText != null ? deathTimeText : "");
        save.addSafeString("gravestoneStyle", gravestoneStyle != null ? gravestoneStyle : DEFAULT_STYLE);

        SaveData itemsSave = new SaveData("GRAVE_ITEMS");
        for (GraveItemEntry entry : storedItems) {
            if (entry != null && entry.item != null) {
                itemsSave.addSaveData(entry.getSaveData("ENTRY"));
            }
        }
        save.addSaveData(itemsSave);
    }

    @Override
    public void applyLoadData(LoadData save) {
        super.applyLoadData(save);
        this.ownerAuth = save.getLong("ownerAuth", -1L, false);
        this.ownerName = save.getSafeString("ownerName", "", false);
        GameMessage loadedMsg = GameMessage.loadSave(save, "deathMessage", false);
        this.deathMessage = loadedMsg != null ? loadedMsg : new StaticMessage("");
        this.deathTimeText = save.getSafeString("deathTimeText", "", false);
        this.gravestoneStyle = save.getSafeString("gravestoneStyle", DEFAULT_STYLE, false);

        this.storedItems.clear();
        LoadData itemsSave = save.getFirstLoadDataByName("GRAVE_ITEMS");
        if (itemsSave != null) {
            for (LoadData entrySave : itemsSave.getLoadDataByName("ENTRY")) {
                GraveItemEntry entry = GraveItemEntry.fromLoadData(entrySave);
                if (entry != null) {
                    this.storedItems.add(entry);
                }
            }
        }
        this.syncedItemCount = this.storedItems.size();
    }
}
