package graveyardrecovery.container;

import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.components.containerSlot.FormContainerSlot;
import necesse.gfx.forms.presets.containerComponent.ContainerForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;

/**
 * Chest-style UI form for manually looting a grave when the player's inventory
 * cannot fit all items automatically.
 */
public class GraveContainerForm extends ContainerForm<GraveContainer> {

    private static final int COLS = 10;
    private static final int SLOT_SIZE = 40;
    private static final int PADDING = 8;

    public GraveContainerForm(Client client, GraveContainer container) {
        super(client, calculateWidth(), calculateHeight(container), container);

        String title = container.grave.getLocalization().translate();
        addComponent(new FormLabel(title, new FontOptions(20), FormLabel.ALIGN_LEFT, PADDING + 2, PADDING));

        FormTextButton lootAllBtn = addComponent(new FormTextButton(
                "Recoger todo",
                getWidth() - 128 - PADDING,
                PADDING - 2,
                128,
                FormInputSize.SIZE_24,
                ButtonColor.BASE
        ));
        lootAllBtn.onClicked(e -> container.lootAllButton.runAndSend());

        int infoY = PADDING + 26;
        String subtitle = buildSubtitle(container);
        if (!subtitle.isEmpty()) {
            addComponent(new FormLabel(subtitle, new FontOptions(12), FormLabel.ALIGN_LEFT, PADDING + 2, infoY));
            infoY += 18;
        }

        int slotsStartY = infoY + 4;
        int totalSlots = container.graveInventory.getSize();
        for (int i = 0; i < totalSlots; i++) {
            int col = i % COLS;
            int row = i / COLS;
            int slotX = PADDING + col * SLOT_SIZE;
            int slotY = slotsStartY + row * SLOT_SIZE;
            addComponent(new FormContainerSlot(client, container, container.GRAVE_START + i, slotX, slotY));
        }
    }

    private static String buildSubtitle(GraveContainer container) {
        StringBuilder sb = new StringBuilder();
        if (container.grave.getDeathMessage() != null) {
            String cause = container.grave.getDeathMessage().translate();
            if (cause != null && !cause.isEmpty()) {
                sb.append(cause);
            }
        }
        String time = container.grave.getDeathTimeText();
        if (time != null && !time.isEmpty()) {
            if (sb.length() > 0) {
                sb.append("  |  ");
            }
            sb.append(time);
        }
        return sb.toString();
    }

    private static int calculateWidth() {
        return COLS * SLOT_SIZE + PADDING * 2;
    }

    private static int calculateHeight(GraveContainer container) {
        int rows = Math.max(1, (container.graveInventory.getSize() + COLS - 1) / COLS);
        int headerHeight = buildSubtitle(container).isEmpty() ? 38 : 56;
        return headerHeight + rows * SLOT_SIZE + PADDING;
    }

    @Override
    public void onWindowResized(GameWindow window) {
        super.onWindowResized(window);
        setPosMiddle(window.getHudWidth() / 2, window.getHudHeight() / 2);
    }

    @Override
    public boolean shouldOpenInventory() {
        return true;
    }
}
