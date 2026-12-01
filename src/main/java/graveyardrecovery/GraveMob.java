package graveyardrecovery;

import graveyardrecovery.packets.PacketClearGraveDeathMarker;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.localization.message.GameMessage;
import necesse.engine.localization.message.StaticMessage;
import necesse.engine.network.NetworkClient;
import necesse.engine.network.Packet;
import necesse.engine.network.PacketReader;
import necesse.engine.network.PacketWriter;
import necesse.engine.network.packet.PacketOpenContainer;
import necesse.engine.network.server.ServerClient;
import necesse.engine.registries.ContainerRegistry;
import necesse.engine.registries.MobRegistry;
import necesse.engine.save.LoadData;
import necesse.engine.save.SaveData;
import necesse.engine.sound.SoundEffect;
import necesse.engine.sound.SoundManager;
import necesse.entity.mobs.Attacker;
import necesse.entity.mobs.Mob;
import necesse.entity.mobs.MobDrawable;
import necesse.entity.mobs.PlayerMob;
import necesse.entity.mobs.ability.EmptyMobAbility;
import necesse.entity.mobs.friendly.human.HumanMob;
import necesse.gfx.GameResources;
import necesse.gfx.camera.GameCamera;
import necesse.gfx.drawOptions.DrawOptions;
import necesse.gfx.drawables.OrderableDrawables;
import necesse.gfx.gameTexture.GameSprite;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.gameTooltips.ListGameTooltips;
import necesse.inventory.Inventory;
import necesse.inventory.InventoryItem;
import necesse.inventory.PlayerInventory;
import necesse.inventory.PlayerInventoryManager;
import necesse.inventory.PlayerInventorySlot;
import necesse.level.gameTile.GameTile;
import necesse.level.maps.Level;
import necesse.level.maps.light.GameLight;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Indestructible grave entity that stores a player's dropped items on death.
 * Supports Valheim-style right-click smart recovery (auto-loot + auto-equip if everything fits,
 * or opens a chest-like GraveContainer UI otherwise) and disappears automatically once empty.
 */
public class GraveMob extends Mob {

    public static final String MOB_STRING_ID = "graveyardrecovery_grave";
    public static final String DEFAULT_STYLE = "gravestone1";
    public static final String KATANA_STYLE = "katanastone";

    private static class SlotMeta {
        final int inventoryID;
        final int inventorySlot;
        final boolean isLocked;

        SlotMeta(int inventoryID, int inventorySlot, boolean isLocked) {
            this.inventoryID = inventoryID;
            this.inventorySlot = inventorySlot;
            this.isLocked = isLocked;
        }
    }

    private long ownerAuth = -1L;
    private String ownerName = "";
    private GameMessage deathMessage = new StaticMessage("");
    private String deathTimeText = "";
    private String gravestoneStyle = DEFAULT_STYLE;
    private boolean allowOthersToLoot = false;
    private InventoryItem displayHelmet = null;
    private int syncedItemCount = 0;
    private int deathMarkerX = 0;
    private int deathMarkerY = 0;
    private boolean hasDeathMarkerPos = false;

    private Inventory graveInventory = new Inventory(10);
    private final ArrayList<SlotMeta> slotMetas = new ArrayList<>();
    private boolean configured = false;
    private boolean isBeingCollected = false;

    public final EmptyMobAbility playCollectSoundAbility;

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

        this.playCollectSoundAbility = registerAbility(new EmptyMobAbility() {
            @Override
            protected void run() {
                if (isClient()) {
                    SoundManager.playSound(GameResources.pop, SoundEffect.effect(GraveMob.this).volume(0.8f));
                }
            }
        });
    }

    public void configure(
            long ownerAuth,
            String ownerName,
            GameMessage deathMessage,
            String deathTimeText,
            String gravestoneStyle,
            boolean allowOthersToLoot,
            List<GraveItemEntry> items
    ) {
        this.ownerAuth = ownerAuth;
        this.ownerName = ownerName != null ? ownerName : "";
        this.deathMessage = deathMessage != null ? deathMessage : new StaticMessage("");
        this.deathTimeText = deathTimeText != null ? deathTimeText : "";
        this.gravestoneStyle = GraveyardSettings.sanitizeStyle(gravestoneStyle);
        this.allowOthersToLoot = allowOthersToLoot;

        int itemCount = items != null ? items.size() : 0;
        int invSize = Math.max(10, ((itemCount + 9) / 10) * 10);
        this.graveInventory = new Inventory(invSize);
        this.slotMetas.clear();
        for (int i = 0; i < invSize; i++) {
            this.slotMetas.add(null);
        }

        if (items != null) {
            for (int i = 0; i < items.size(); i++) {
                GraveItemEntry entry = items.get(i);
                if (entry != null && entry.item != null) {
                    this.graveInventory.setItem(i, entry.item.copy());
                    this.slotMetas.set(i, new SlotMeta(entry.inventoryID, entry.inventorySlot, entry.isLocked));
                }
            }
        }
        this.syncedItemCount = countNonEmptyItems();
        this.configured = true;
    }

    public void setDeathMarkerPos(int x, int y) {
        this.deathMarkerX = x;
        this.deathMarkerY = y;
        this.hasDeathMarkerPos = true;
    }

    public void setDisplayHelmet(InventoryItem helmet) {
        if (helmet != null && !KATANA_STYLE.equals(this.gravestoneStyle)) {
            this.displayHelmet = helmet.copy();
        } else {
            this.displayHelmet = null;
        }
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

    public boolean isAllowOthersToLoot() {
        return allowOthersToLoot;
    }

    public Inventory getGraveInventory() {
        return graveInventory;
    }

    public Packet getContainerContentPacket() {
        return graveInventory.getContentPacket();
    }

    public int countNonEmptyItems() {
        int count = 0;
        for (int i = 0; i < graveInventory.getSize(); i++) {
            if (graveInventory.getItem(i) != null) {
                count++;
            }
        }
        return count;
    }

    public boolean hasAnyItems() {
        for (int i = 0; i < graveInventory.getSize(); i++) {
            if (graveInventory.getItem(i) != null) {
                return true;
            }
        }
        return false;
    }

    public int getItemCount() {
        return isServer() ? countNonEmptyItems() : syncedItemCount;
    }

    // --- Right-click Interaction (Valheim-style smart recovery) ---

    @Override
    public boolean canInteract(Mob mob) {
        return mob instanceof PlayerMob && !removed();
    }

    @Override
    public boolean inInteractRange(Mob mob) {
        return getDistance(mob) <= 100f;
    }

    @Override
    protected String getInteractTip(PlayerMob perspective, boolean debug) {
        return "Recuperar tumba";
    }

    @Override
    public void interact(PlayerMob player) {
        super.interact(player);
        if (!isServer() || player == null || removed() || isBeingCollected) {
            return;
        }
        ServerClient client = player.getServerClient();
        if (client == null) {
            return;
        }

        // Enforce multiplayer looting permission
        if (ownerAuth != -1L && client.authentication != ownerAuth && !allowOthersToLoot) {
            String ownerLabel = (ownerName != null && !ownerName.isEmpty()) ? ownerName : "otro jugador";
            client.sendChatMessage("No tienes permiso para abrir la tumba de " + ownerLabel + ".");
            return;
        }

        if (!hasAnyItems()) {
            finishAndRemove();
            return;
        }

        if (canPlayerFitAllItems(player)) {
            isBeingCollected = true;
            try {
                lootAllPossible(player);
                if (!hasAnyItems()) {
                    finishAndRemove();
                } else {
                    isBeingCollected = false;
                    openGraveContainer(client);
                }
            } catch (Throwable t) {
                isBeingCollected = false;
                t.printStackTrace();
            }
        } else {
            openGraveContainer(client);
        }
    }

    private void openGraveContainer(ServerClient client) {
        PacketOpenContainer packet = PacketOpenContainer.Mob(
                GraveyardRecoveryMod.GRAVE_CONTAINER,
                this,
                getContainerContentPacket()
        );
        ContainerRegistry.openAndSendContainer(client, packet);
    }

    /**
     * Dry-run check: returns true if every item currently inside the grave can be placed
     * either into its exact empty original slot (auto-equip) or into the player's main inventory
     * without overwriting any existing items.
     */
    private boolean canPlayerFitAllItems(PlayerMob player) {
        PlayerInventoryManager inv = player.getInv();
        Set<String> claimedOriginalSlots = new HashSet<>();
        List<InventoryItem> fallbackItems = new ArrayList<>();

        for (int i = 0; i < graveInventory.getSize(); i++) {
            InventoryItem item = graveInventory.getItem(i);
            if (item == null) {
                continue;
            }
            SlotMeta meta = i < slotMetas.size() ? slotMetas.get(i) : null;
            if (canAutoEquipToOriginalSlot(inv, meta, item, claimedOriginalSlots)) {
                claimedOriginalSlots.add(meta.inventoryID + ":" + meta.inventorySlot);
            } else {
                fallbackItems.add(item.copy());
            }
        }

        if (fallbackItems.isEmpty()) {
            return true;
        }

        // Simulate adding all fallback items into a temporary copy of the player's main inventory
        Inventory simMain = new Inventory(inv.main.getSize());
        for (int s = 0; s < inv.main.getSize(); s++) {
            InventoryItem existing = inv.main.getItem(s);
            if (existing != null) {
                simMain.setItem(s, existing.copy());
            }
        }

        for (InventoryItem toAdd : fallbackItems) {
            simMain.addItem(getLevel(), player, toAdd, "graverecovery", null);
            if (toAdd.getAmount() > 0) {
                return false;
            }
        }
        return true;
    }

    private boolean canAutoEquipToOriginalSlot(
            PlayerInventoryManager inv,
            SlotMeta meta,
            InventoryItem item,
            Set<String> alreadyClaimed
    ) {
        if (meta == null || meta.inventoryID < 0 || meta.inventorySlot < 0) {
            return false;
        }
        PlayerInventory targetInv = inv.getInventoryByID(meta.inventoryID);
        if (targetInv == null || meta.inventorySlot >= targetInv.getSize()) {
            return false;
        }
        if (alreadyClaimed != null && alreadyClaimed.contains(meta.inventoryID + ":" + meta.inventorySlot)) {
            return false;
        }
        PlayerInventorySlot slot = new PlayerInventorySlot(meta.inventoryID, meta.inventorySlot);
        if (!slot.isSlotClear(inv)) {
            return false;
        }
        return targetInv.isItemValid(meta.inventorySlot, item);
    }

    /**
     * Transfers as many items as possible from the grave to the player:
     * Pass 1: Auto-equips items into their exact original slots (armor, trinkets, mount, hotbar, main)
     *         ONLY if those slots are currently empty (never overwrites temporary gear).
     * Pass 2: Adds remaining items to the player's normal inventory.
     */
    public void lootAllPossible(PlayerMob player) {
        if (player == null) {
            return;
        }
        PlayerInventoryManager inv = player.getInv();

        // Pass 1: Restore into exact empty original slots (Valheim auto-equip)
        for (int i = 0; i < graveInventory.getSize(); i++) {
            InventoryItem item = graveInventory.getItem(i);
            if (item == null) {
                continue;
            }
            SlotMeta meta = i < slotMetas.size() ? slotMetas.get(i) : null;
            if (canAutoEquipToOriginalSlot(inv, meta, item, null)) {
                PlayerInventory targetInv = inv.getInventoryByID(meta.inventoryID);
                targetInv.setItem(meta.inventorySlot, item.copy());
                targetInv.setItemLocked(meta.inventorySlot, meta.isLocked);
                graveInventory.clearSlot(i);
                slotMetas.set(i, null);
            }
        }

        // Pass 2: Add remaining items into general player inventory
        for (int i = 0; i < graveInventory.getSize(); i++) {
            InventoryItem item = graveInventory.getItem(i);
            if (item == null) {
                continue;
            }
            InventoryItem toAdd = item.copy();
            inv.addItem(toAdd, true, "graverecovery", null);
            if (toAdd.getAmount() <= 0) {
                graveInventory.clearSlot(i);
                slotMetas.set(i, null);
            } else if (toAdd.getAmount() < item.getAmount()) {
                graveInventory.setItem(i, toAdd);
            }
        }

        this.syncedItemCount = countNonEmptyItems();
    }

    public void finishAndRemove() {
        if (removed()) {
            return;
        }
        if (isServer()) {
            clearOwnerDeathMarker();
            playCollectSoundAbility.runAndSend();
        }
        remove();
    }

    private void clearOwnerDeathMarker() {
        Level level = getLevel();
        if (level == null || level.getServer() == null || ownerAuth == -1L) {
            return;
        }
        ServerClient ownerClient = level.getServer().getClientByAuth(ownerAuth);
        if (ownerClient == null) {
            return;
        }
        int markerX = hasDeathMarkerPos ? deathMarkerX : getX();
        int markerY = hasDeathMarkerPos ? deathMarkerY : getY();
        ownerClient.removeDeathLocation(level.getIdentifier(), markerX, markerY);
        ownerClient.sendPacket(new PacketClearGraveDeathMarker(level.getIdentifier(), markerX, markerY, false));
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
            GameTile tile = level.getTile(getTileX(), getTileY());
            if (tile != null && tile.isLiquid) {
                String tileID = tile.getStringID();
                if (tileID != null && tileID.toLowerCase().contains("lava")) {
                    // Warm ember glow when floating in lava
                    level.lightManager.refreshParticleLightFloat(x, y, 25f, 0.75f, 105);
                } else {
                    // Soft aqua ghostly glow when floating in water
                    level.lightManager.refreshParticleLightFloat(x, y, 195f, 0.65f, 100);
                }
            } else {
                level.lightManager.refreshParticleLightFloat(x, y, 200f, 0.55f, 95);
            }
        }
    }

    @Override
    public void serverTick() {
        super.serverTick();
        this.dx = 0f;
        this.dy = 0f;
        if (configured && !isBeingCollected && !hasAnyItems()) {
            finishAndRemove();
        }
    }

    // --- Rendering (reusing native GravestoneObject textures cleanly) ---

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
        GameTile tile = level.getTile(getTileX(), getTileY());
        boolean onLiquid = tile != null && tile.isLiquid;
        boolean isKatana = KATANA_STYLE.equals(gravestoneStyle);

        int drawX = camera.getDrawX(x) - 16;
        int drawY = camera.getDrawY(y) - 22;

        // Katana-in-Stone style (64px wide native sprite, never draws helmet)
        if (isKatana) {
            int spriteW = Math.min(64, texture.getWidth());
            int spriteH = texture.getHeight();
            int katanaDrawX = camera.getDrawX(x) - (spriteW / 2);
            int katanaDrawY = camera.getDrawY(y) - spriteH + 14;

            if (onLiquid) {
                int liquidBob = tile.getLiquidBobbing(level, getTileX(), getTileY());
                long localTime = level.getWorldEntity() != null ? level.getWorldEntity().getLocalTime() : System.currentTimeMillis();
                int floatSway = (int) Math.round(Math.sin(localTime * 0.003 + getUniqueID()) * 1.5);
                String tileID = tile.getStringID();
                boolean isLava = tileID != null && tileID.toLowerCase().contains("lava");

                if (!isLava && isOpenSeaOnSurface(level, getTileX(), getTileY()) && MobRegistry.Textures.woodBoat != null) {
                    int boatDrawX = camera.getDrawX(x) - 32;
                    int boatDrawY = camera.getDrawY(y) - 36 + liquidBob + floatSway;
                    DrawOptions boatOptions = MobRegistry.Textures.woodBoat.initDraw()
                            .sprite(0, 2, 64)
                            .light(light)
                            .pos(boatDrawX, boatDrawY);
                    DrawOptions katanaOptions = texture.initDraw()
                            .sprite(0, 0, spriteW, spriteH)
                            .light(light)
                            .pos(katanaDrawX, katanaDrawY - 4 + liquidBob + floatSway);
                    list.add(new MobDrawable() {
                        @Override
                        public void draw(TickManager tm) {
                            boatOptions.draw();
                            katanaOptions.draw();
                        }
                    });
                    return;
                }

                int sinkPixels = 6;
                int visibleH = Math.max(16, spriteH - sinkPixels);
                DrawOptions floatingKatana = texture.initDraw()
                        .section(0, spriteW, 0, visibleH)
                        .light(light)
                        .pos(katanaDrawX, katanaDrawY + sinkPixels + liquidBob + floatSway);
                list.add(new MobDrawable() {
                    @Override
                    public void draw(TickManager tm) {
                        floatingKatana.draw();
                    }
                });
                return;
            }

            DrawOptions katanaOptions = texture.initDraw()
                    .sprite(0, 0, spriteW, spriteH)
                    .light(light)
                    .pos(katanaDrawX, katanaDrawY);
            list.add(new MobDrawable() {
                @Override
                public void draw(TickManager tm) {
                    katanaOptions.draw();
                }
            });
            return;
        }

        // Standard 4 native gravestone styles (with optional perched helmet)
        int rotation = 0;
        int texHeight = texture.getHeight();
        int bodyHeight = Math.max(32, texHeight - 32);

        if (onLiquid) {
            int liquidBob = tile.getLiquidBobbing(level, getTileX(), getTileY());
            long localTime = level.getWorldEntity() != null ? level.getWorldEntity().getLocalTime() : System.currentTimeMillis();
            int floatSway = (int) Math.round(Math.sin(localTime * 0.003 + getUniqueID()) * 1.5);
            String tileID = tile.getStringID();
            boolean isLava = tileID != null && tileID.toLowerCase().contains("lava");

            // Option 3: Viking funeral boat when dying in open sea on the base surface world
            if (!isLava && isOpenSeaOnSurface(level, getTileX(), getTileY()) && MobRegistry.Textures.woodBoat != null) {
                int boatDrawX = camera.getDrawX(x) - 32;
                int boatDrawY = camera.getDrawY(y) - 36 + liquidBob + floatSway;
                int graveInBoatY = drawY - (bodyHeight - 32) - 4 + liquidBob + floatSway;

                DrawOptions boatOptions = MobRegistry.Textures.woodBoat.initDraw()
                        .sprite(0, 2, 64)
                        .light(light)
                        .pos(boatDrawX, boatDrawY);
                DrawOptions graveOptions = texture.initDraw()
                        .sprite(rotation, 0, 32, bodyHeight)
                        .light(light)
                        .pos(drawX, graveInBoatY);
                DrawOptions helmetOptions = buildHelmetDrawOptions(drawX, graveInBoatY, light);

                list.add(new MobDrawable() {
                    @Override
                    public void draw(TickManager tm) {
                        boatOptions.draw();
                        graveOptions.draw();
                        if (helmetOptions != null) {
                            helmetOptions.draw();
                        }
                    }
                });
                return;
            }

            // Option 1: Floating gravestone on water/lava (no dry dirt mound, gentle bobbing + slight submersion)
            int sinkPixels = 6;
            int visibleBodyHeight = Math.max(16, bodyHeight - sinkPixels);
            int bodyDrawY = drawY - (bodyHeight - 32) + sinkPixels + liquidBob + floatSway;

            DrawOptions floatingOptions = texture.initDraw()
                    .section(rotation * 32, (rotation + 1) * 32, 0, visibleBodyHeight)
                    .light(light)
                    .pos(drawX, bodyDrawY);
            DrawOptions helmetOptions = buildHelmetDrawOptions(drawX, bodyDrawY, light);

            list.add(new MobDrawable() {
                @Override
                public void draw(TickManager tm) {
                    floatingOptions.draw();
                    if (helmetOptions != null) {
                        helmetOptions.draw();
                    }
                }
            });
            return;
        }

        // Ground shadow/base (bottom 32px row) on solid land
        if (texHeight >= 64) {
            DrawOptions groundOptions = texture.initDraw()
                    .sprite(rotation, (texHeight / 32) - 1, 32)
                    .light(light)
                    .pos(drawX, drawY);
            tileList.add(tm -> groundOptions.draw());
        }

        // Gravestone body aligned flush with the base
        int bodyDrawY = drawY - (bodyHeight - 32);
        DrawOptions bodyOptions = texture.initDraw()
                .sprite(rotation, 0, 32, bodyHeight)
                .light(light)
                .pos(drawX, bodyDrawY);
        DrawOptions helmetOptions = buildHelmetDrawOptions(drawX, bodyDrawY, light);

        list.add(new MobDrawable() {
            @Override
            public void draw(TickManager tm) {
                bodyOptions.draw();
                if (helmetOptions != null) {
                    helmetOptions.draw();
                }
            }
        });
    }

    private DrawOptions buildHelmetDrawOptions(int graveDrawX, int graveBodyDrawY, GameLight light) {
        if (displayHelmet == null || displayHelmet.item == null || KATANA_STYLE.equals(gravestoneStyle)) {
            return null;
        }
        GameSprite sprite = displayHelmet.item.getItemSprite(displayHelmet, null);
        if (sprite == null) {
            return null;
        }
        return sprite.initDraw()
                .size(22, 22)
                .light(light)
                .pos(graveDrawX + 5, graveBodyDrawY + 4);
    }

    // --- Hover Tooltip ---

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
        tooltips.add(allowOthersToLoot ? "Acceso: Libre" : "Acceso: Solo dueno");
    }

    private static boolean isOpenSeaOnSurface(Level level, int tileX, int tileY) {
        if (level == null || level.isCave || level.isIncursionLevel) {
            return false;
        }
        int radius = 4;
        int[][] offsets = new int[][] {
                {radius, 0}, {-radius, 0}, {0, radius}, {0, -radius},
                {radius, radius}, {-radius, -radius}, {radius, -radius}, {-radius, radius}
        };
        for (int[] off : offsets) {
            GameTile neighbor = level.getTile(tileX + off[0], tileY + off[1]);
            if (neighbor == null || !neighbor.isLiquid) {
                return false;
            }
            String id = neighbor.getStringID();
            if (id != null && id.toLowerCase().contains("lava")) {
                return false;
            }
        }
        return true;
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
        writer.putNextBoolean(allowOthersToLoot);
        writer.putNextBoolean(displayHelmet != null);
        if (displayHelmet != null) {
            InventoryItem.addPacketContent(displayHelmet, writer);
        }
        writer.putNextInt(countNonEmptyItems());
    }

    @Override
    public void applySpawnPacket(PacketReader reader) {
        super.applySpawnPacket(reader);
        this.ownerAuth = reader.getNextLong();
        this.ownerName = reader.getNextString();
        this.deathMessage = GameMessage.fromPacket(reader);
        this.deathTimeText = reader.getNextString();
        this.gravestoneStyle = reader.getNextString();
        this.allowOthersToLoot = reader.getNextBoolean();
        boolean hasHelmet = reader.getNextBoolean();
        this.displayHelmet = hasHelmet ? InventoryItem.fromContentPacket(reader) : null;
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
        save.addBoolean("allowOthersToLoot", allowOthersToLoot);
        if (displayHelmet != null) {
            save.addSaveData(displayHelmet.getSaveData("displayHelmet"));
        }
        save.addBoolean("hasDeathMarkerPos", hasDeathMarkerPos);
        save.addInt("deathMarkerX", deathMarkerX);
        save.addInt("deathMarkerY", deathMarkerY);

        SaveData itemsSave = new SaveData("GRAVE_ITEMS");
        for (int i = 0; i < graveInventory.getSize(); i++) {
            InventoryItem item = graveInventory.getItem(i);
            if (item != null) {
                SlotMeta meta = i < slotMetas.size() ? slotMetas.get(i) : null;
                GraveItemEntry entry = new GraveItemEntry(
                        item,
                        meta != null ? meta.inventoryID : -1,
                        meta != null ? meta.inventorySlot : -1,
                        meta != null && meta.isLocked
                );
                itemsSave.addSaveData(entry.getSaveData("ENTRY"));
            }
        }
        save.addSaveData(itemsSave);
    }

    @Override
    public void applyLoadData(LoadData save) {
        super.applyLoadData(save);
        long loadedAuth = save.getLong("ownerAuth", -1L, false);
        String loadedName = save.getSafeString("ownerName", "", false);
        GameMessage loadedMsg = GameMessage.loadSave(save, "deathMessage", false);
        String loadedTime = save.getSafeString("deathTimeText", "", false);
        String loadedStyle = save.getSafeString("gravestoneStyle", DEFAULT_STYLE, false);
        boolean loadedAllowOthers = save.getBoolean("allowOthersToLoot", false, false);
        this.hasDeathMarkerPos = save.getBoolean("hasDeathMarkerPos", false, false);
        this.deathMarkerX = save.getInt("deathMarkerX", getX(), false);
        this.deathMarkerY = save.getInt("deathMarkerY", getY(), false);

        List<GraveItemEntry> loadedItems = new ArrayList<>();
        LoadData itemsSave = save.getFirstLoadDataByName("GRAVE_ITEMS");
        if (itemsSave != null) {
            for (LoadData entrySave : itemsSave.getLoadDataByName("ENTRY")) {
                GraveItemEntry entry = GraveItemEntry.fromLoadData(entrySave);
                if (entry != null) {
                    loadedItems.add(entry);
                }
            }
        }

        LoadData helmetSave = save.getFirstLoadDataByName("displayHelmet");
        InventoryItem loadedHelmet = helmetSave != null ? InventoryItem.fromLoadData(helmetSave) : null;

        configure(loadedAuth, loadedName, loadedMsg, loadedTime, loadedStyle, loadedAllowOthers, loadedItems);
        setDisplayHelmet(loadedHelmet);
    }
}
