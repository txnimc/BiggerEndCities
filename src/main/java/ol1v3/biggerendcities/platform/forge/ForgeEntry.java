package ol1v3.biggerendcities.platform.forge;

// Forge 1.20.1 (ModDevGradle Legacy). Later versions are NeoForge only.
//? forge {
/*import ol1v3.biggerendcities.BiggerEndCities;
import ol1v3.biggerendcities.BiggerEndCitiesClient;
import ol1v3.biggerendcities.platform.Platform;
import java.nio.file.Path;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;

@Mod(BiggerEndCities.MOD_ID)
public final class ForgeEntry implements Platform {
    public ForgeEntry() {
        BiggerEndCities.init(this);
        if (isClient()) BiggerEndCitiesClient.init();
    }

    @Override
    public String loader() {
        return "forge";
    }

    @Override
    public boolean isClient() {
        return FMLEnvironment.dist == Dist.CLIENT;
    }

    @Override
    public Path gameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    @Override
    public Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    @Override
    public boolean isModLoaded(String modId) {
        return ModList.get().isLoaded(modId);
    }
}
*///?}
