package graveyardrecovery.container;

import graveyardrecovery.GraveyardRecoveryMod;
import graveyardrecovery.GraveyardSettings;
import graveyardrecovery.packets.PacketSyncGravePreferences;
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
import necesse.gfx.gameTexture.GameTexture;
import necesse.gfx.ui.ButtonColor;

import java.awt.Rectangle;

/**
 * In-game settings menu (/grave) allowing each player to pick their preferred
 * native Necesse gravestone design (with live sprite preview) and toggle
 * whether other players in multiplayer may open their grave.
 */
public class GraveSettingsContainerForm extends ContainerForm<GraveSettingsContainer> {

    private static final String[] STYLE_LABELS = new String[] {
            "Lapida 1",
            "Lapida 2",
            "Lapida de Cripta 1",
            "Lapida de Cripta 2"
    };

    private final FormTextButton[] styleButtons;

    public GraveSettingsContainerForm(Client client, GraveSettingsContainer container) {
        super(client, 420, 270, container);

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
                    210,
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
                320,
                46
        ));

        addComponent(new FormCustomDraw(260, 72, 120, 118) {
            @Override
            public void draw(TickManager tickManager, PlayerMob perspective, Rectangle renderBox) {
                String currentStyle = settings != null ? settings.gravestoneStyle : "gravestone1";
                GameTexture tex = GraveyardRecoveryMod.getGravestoneTexture(currentStyle);
                if (tex == null) {
                    return;
                }
                int texHeight = tex.getHeight();
                int bodyHeight = Math.max(32, texHeight - 32);
                int drawX = getX() + (width - 32) / 2;
                int drawY = getY() + 62;

                if (texHeight >= 64) {
                    tex.initDraw()
                            .sprite(0, (texHeight / 32) - 1, 32)
                            .draw(drawX, drawY);
                }
                tex.initDraw()
                        .sprite(0, 0, 32, bodyHeight)
                        .draw(drawX, drawY - (bodyHeight - 32));
            }
        });

        // Multiplayer permission checkbox
        boolean initialAllow = settings != null && settings.allowOthersToLoot;
        FormCheckBox mpCheck = addComponent(new FormCheckBox(
                "Permitir que otros jugadores abran mi tumba",
                14,
                206,
                initialAllow
        ));
        mpCheck.onClicked(e -> {
            if (settings != null) {
                settings.allowOthersToLoot = e.from.checked;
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
                    settings.allowOthersToLoot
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
