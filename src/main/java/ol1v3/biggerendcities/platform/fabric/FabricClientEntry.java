package ol1v3.biggerendcities.platform.fabric;

//? fabric {
import ol1v3.biggerendcities.BiggerEndCitiesClient;
import net.fabricmc.api.ClientModInitializer;

public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        BiggerEndCitiesClient.init();
    }
}
//?}
