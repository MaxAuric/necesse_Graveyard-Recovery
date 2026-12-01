package graveyardrecovery.container;

import necesse.engine.network.client.Client;
import necesse.engine.window.GameWindow;
import necesse.gfx.forms.ContainerComponent;
import necesse.gfx.forms.components.FormContentBox;
import necesse.gfx.forms.components.FormInputSize;
import necesse.gfx.forms.components.FormLabel;
import necesse.gfx.forms.components.FormTextButton;
import necesse.gfx.forms.components.containerSlot.FormContainerSlot;
import necesse.gfx.forms.presets.containerComponent.ContainerForm;
import necesse.gfx.gameFont.FontOptions;
import necesse.gfx.ui.ButtonColor;

import java.awt.Rectangle;

/**
 * Chest-style UI form for manually looting a grave when the player's inventory
 * cannot fit all items automatically. Positioned cleanly above the player's inventory
 * (using ContainerComponent.setPosFocus) with scrolling for graves larger than 4 rows.
 */
public class GraveContainerForm extends ContainerForm<GraveContainer> {

    private static final int COLS = 10;
    private static final int SLOT_SIZE = 40;
    private static final int PADDING = 8;
    private static final int MAX_VISIBLE_ROWS = 4;
    private static final int SCROLLBAR_EXTRA_WIDTH = 16;

    public GraveContainerForm(Client client, GraveContainer container) {
        super(client, calculateWidth(container), calculateHeight(container), container);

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
        int totalRows = getTotalRows(container);

        if (totalRows <= MAX_VISIBLE_ROWS) {
            for (int i = 0; i < totalSlots; i++) {
                int col = i % COLS;
                int row = i / COLS;
                int slotX = PADDING + col * SLOT_SIZE;
                int slotY = slotsStartY + row * SLOT_SIZE;
                addComponent(new FormContainerSlot(client, container, container.GRAVE_START + i, slotX, slotY));
            }
        } else {
            int boxWidth = COLS * SLOT_SIZE + SCROLLBAR_EXTRA_WIDTH;
            int boxHeight = MAX_VISIBLE_ROWS * SLOT_SIZE;
            FormContentBox scrollBox = addComponent(new FormContentBox(PADDING, slotsStartY, boxWidth, boxHeight));
            for (int i = 0; i < totalSlots; i++) {
                int col = i % COLS;
                int row = i / COLS;
                int slotX = col * SLOT_SIZE;
                int slotY = row * SLOT_SIZE;
                scrollBox.addComponent(new FormContainerSlot(client, container, container.GRAVE_START + i, slotX, slotY));
            }
            scrollBox.setContentBox(new Rectangle(0, 0, COLS * SLOT_SIZE, totalRows * SLOT_SIZE));
        }

        ContainerComponent.setPosFocus(this);
    }

    private static int getTotalRows(GraveContainer container) {
        return Math.max(1, (container.graveInventory.getSize() + COLS - 1) / COLS);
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

    private static int calculateWidth(GraveContainer container) {
        int extra = getTotalRows(container) > MAX_VISIBLE_ROWS ? SCROLLBAR_EXTRA_WIDTH : 0;
        return COLS * SLOT_SIZE + PADDING * 2 + extra;
    }

    private static int calculateHeight(GraveContainer container) {
        int visibleRows = Math.min(MAX_VISIBLE_ROWS, getTotalRows(container));
        int headerHeight = buildSubtitle(container).isEmpty() ? 38 : 56;
        return headerHeight + visibleRows * SLOT_SIZE + PADDING;
    }

    @Override
    public void onWindowResized(GameWindow window) {
        super.onWindowResized(window);
        ContainerComponent.setPosFocus(this);
    }

    @Override
    public boolean shouldOpenInventory() {
        return true;
    }
}
