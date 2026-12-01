package graveyardrecovery.container;

import graveyardrecovery.GraveMob;
import graveyardrecovery.GraveyardRecoveryMod;
import graveyardrecovery.GraveyardSettings;
import graveyardrecovery.packets.PacketSyncGravePreferences;
import graveyardrecovery.patches.PlayerDeathPatch;
import necesse.engine.Settings;
import necesse.engine.gameLoop.tickManager.TickManager;
import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.entity.mobs.PlayerMob;
import necesse.gfx.forms.components.FormCheckBox;
import necesse.gfx.forms.components.FormCustomDraw;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.presets.containerComponent.ContainerForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.gameTexture.GameSprite;
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.ui.ButtonColor;
import necesse.inventory.InventoryItem;

import java.awt.Rectangle;

/**
 * In-game settings menu (/grave) allowing each player to pick their preferred
 * native Necesse gravestone design (with live sprite preview), toggle helmet
 * display on the gravestone, and configure multiplayer looting permissions.
 */
public class GraveSettingsContainerForm extends ContainerForm<GraveSettingsContainer> {

    private static final String[] STYLE_LABELS = new String[] {
            "Lapida 1",
            "Lapida 2",
            "Lapida de Cripta 1",
            "Lapida de Cripta 2",
            "Katana en Piedra"
    };

    private final FormTextButton[] styleButtons;

    public GraveSettingsContainerForm(Client client, GraveSettingsContainer container) {
        super(client, 440, 326, container);

        GraveyardSettings settings = GraveyardRecoveryMod.SETTINGS;

        addComponent(new FormLabel(
                "Graveyard Recovery - Configuracion",
                new FontOptions(18),
                FormLabel.ALIGN_LEFT,
                14,
                12
        ));

        addComponent(new FormLabel(
                "Diseno de tu tumba:",
                new FontOptions(14),
                FormLabel.ALIGN_LEFT,
                14,
                46
        ));

        String[] styles = GraveyardRecoveryMod.NATIVE_GRAVESTONE_STYLES;
        this.styleButtons = new FormTextButton[styles.length];
        for (int i = 0; i < styles.length; i++) {
            final String styleId = styles[i];
            String label = i < STYLE_LABELS.length ? STYLE_LABELS[i] : styleId;
            FormTextButton btn = addComponent(new FormTextButton(
                    label,
                    14,
                    70 + i * 32,
                    215,
                    FormInputSize.SIZE_24,
                    ButtonColor.BASE
            ));
            btn.onClicked(e -> {
                if (settings != null) {
                    settings.gravestoneStyle = styleId;
                    saveAndSync(client, settings);
                    refreshStyleButtons(settings);
                }
            });
            styleButtons[i] = btn;
        }
        if (settings != null) {
            refreshStyleButtons(settings);
        }

        // Live preview box on the right side
        addComponent(new FormLabel(
                "Vista previa",
                new FontOptions(14),
                FormLabel.ALIGN_MID,
                332,
                46
        ));

        addComponent(new FormCustomDraw(262, 72, 140, 140) {
            @Override
            public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
                String currentStyle = settings != null ? settings.gravestoneStyle : GraveMob.DEFAULT_STYLE;
                GameTexture tex = GraveyardRecoveryMod.getGravestoneTexture(currentStyle);
                if (tex == null) {
                    return;
                }

                if (GraveMob.KATANA_STYLE.equals(currentStyle)) {
                    int spriteW = Math.min(64, tex.getWidth());
                    int spriteH = tex.getHeight();
                    int drawX = getX() + (width - spriteW) / 2;
                    int drawY = getY() + (height - spriteH) / 2 + 8;
                    tex.initDraw()
                            .sprite(0, 0, spriteW, spriteH)
                            .draw(drawX, drawY);
                    return;
                }

                int texHeight = tex.getHeight();
                int bodyHeight = Math.max(32, texHeight - 32);
                int drawX = getX() + (width - 32) / 2;
                int drawY = getY() + 76;

                if (texHeight >= 64) {
                    tex.initDraw()
                            .sprite(0, (texHeight / 32) - 1, 32)
                            .draw(drawX, drawY);
                }
                int bodyDrawY = drawY - (bodyHeight - 32);
                tex.initDraw()
                        .sprite(0, 0, 32, bodyHeight)
                        .draw(drawX, bodyDrawY);

                // Preview currently equipped helmet on top of the gravestone if enabled
                if (settings != null && settings.showHelmetOnGrave && perspective != null) {
                    InventoryItem helmet = PlayerDeathPatch.extractEquippedHelmet(perspective);
                    if (helmet != null && helmet.item != null) {
                        GameSprite helmetSprite = helmet.item.getItemSprite(helmet, null);
                        if (helmetSprite != null) {
                            helmetSprite.initDraw()
                                    .size(22, 22)
                                    .draw(drawX + 5, bodyDrawY + 4);
                        }
                    }
                }
            }
        });

        // Multiplayer permission checkbox
        boolean initialAllow = settings != null && settings.allowOthersToLoot;
        FormCheckBox mpCheck = addComponent(new FormCheckBox(
                "Permitir que otros jugadores abran mi tumba",
                14,
                238,
                initialAllow
        ));
        mpCheck.onClicked(e -> {
            if (settings != null) {
                settings.allowOthersToLoot = e.from.checked;
                saveAndSync(client, settings);
            }
        });

        // Helmet-on-grave checkbox (does not apply to Katana in Stone)
        boolean initialHelmet = settings == null || settings.showHelmetOnGrave;
        FormCheckBox helmetCheck = addComponent(new FormCheckBox(
                "Mostrar mi casco sobre la tumba (no aplica a Katana)",
                14,
                262,
                initialHelmet
        ));
        helmetCheck.onClicked(e -> {
            if (settings != null) {
                settings.showHelmetOnGrave = e.from.checked;
                saveAndSync(client, settings);
            }
        });

        // Close button
        FormTextButton closeBtn = addComponent(new FormTextButton(
                "Cerrar",
                getWidth() - 114,
                getHeight() - 36,
                100,
                FormInputSize.SIZE_24,
                ButtonColor.BASE
        ));
        closeBtn.onClicked(e -> client.closeContainer(true));
    }

    private void refreshStyleButtons(GraveyardSettings settings) {
        String[] styles = GraveyardRecoveryMod.NATIVE_GRAVESTONE_STYLES;
        for (int i = 0; i < styleButtons.length; i++) {
            boolean selected = styles[i].equals(settings.gravestoneStyle);
            styleButtons[i].color = selected ? ButtonColor.GREEN : ButtonColor.BASE;
        }
    }

    private static void saveAndSync(Client client, GraveyardSettings settings) {
        Settings.saveClientSettings();
        if (client != null && client.network != null) {
            client.network.sendPacket(new PacketSyncGravePreferences(
                    settings.gravestoneStyle,
                    settings.allowOthersToLoot,
                    settings.showHelmetOnGrave
            ));
        }
    }

    @Override
    public void onWindowResized(GameWindow window) {
        super.onWindowResized(window);
        setPosMiddle(window.getHudWidth() / 2, window.getHudHeight() / 2);
    }

    @Override
    public boolean shouldOpenInventory() {
        return false;
    }
}
