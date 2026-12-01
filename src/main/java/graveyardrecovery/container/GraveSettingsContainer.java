package graveyardrecovery.container;

import necesse.engine.network.NetworkClient;
import necesse.inventory.container.Container;

/**
 * Lightweight container opened by /grave so any player can customize their
 * gravestone design and multiplayer permissions directly in-game.
 */
public class GraveSettingsContainer extends Container {

    public GraveSettingsContainer(NetworkClient client, int uniqueSeed) {
        super(client, uniqueSeed);
    }
}
