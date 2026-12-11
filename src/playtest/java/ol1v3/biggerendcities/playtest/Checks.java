package ol1v3.biggerendcities.playtest;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import ol1v3.biggerendcities.city.CityBuilder;
import ol1v3.comparator.api.CheckSet;
import ol1v3.comparator.api.Checks.Result;

/**
 * Checks for the city layout (dev runs only, never in the release jar).
 * <ul>
 * <li>{@code java city_heights}: lays out 1500 cities on the real templates, from start heights 60 to 140, and fails
 * if any piece reaches above the ceiling or out of the area the game builds. Logs how big they are, next to vanilla.</li>
 * <li>{@code java city_spot <n>}, then {@code java place_city}, then {@code java city_top}: finds the n-th spot in the
 * End where a city can start, builds one there with {@code /place structure} (the real generation path, so through
 * the mixin), and checks the highest block the city put down.</li>
 * </ul>
 */
public final class Checks implements CheckSet {
    @Override
    public void register() {
        ol1v3.comparator.api.Checks.register("city_heights", () -> onServer(Checks::cityHeights));
        ol1v3.comparator.api.Checks.registerWithArgument("city_spot", arg -> onServer(server -> citySpot(server, Integer.parseInt(arg.trim()))));
        ol1v3.comparator.api.Checks.register("place_city", () -> onServer(Checks::placeCity));
        ol1v3.comparator.api.Checks.register("city_top", () -> onServer(Checks::cityTop));
        // java vanilla_cities true: later cities are vanilla's (before/after screenshots)
        ol1v3.comparator.api.Checks.registerWithArgument("vanilla_cities", arg -> {
            System.setProperty("biggerendcities.vanilla", arg.trim());
            return ol1v3.comparator.api.Checks.pass("vanilla cities " + Boolean.getBoolean("biggerendcities.vanilla"));
        });
        // Screenshots of whole cities need a far view: java render_distance 16
        ol1v3.comparator.api.Checks.registerWithArgument("render_distance", arg -> {
            int chunks = Integer.parseInt(arg.trim());
            Minecraft.getInstance().options.renderDistance().set(chunks);
            MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
            if (server != null) {
                server.submit(() -> server.getPlayerList().setViewDistance(chunks)).join();
            }
            return ol1v3.comparator.api.Checks.equal("render distance", chunks, Minecraft.getInstance().options.renderDistance().get());
        });
    }

    private interface ServerCheck {
        Result run(MinecraftServer server);
    }

    private static Result onServer(ServerCheck check) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            return ol1v3.comparator.api.Checks.fail("no integrated server");
        }
        return server.submit(() -> check.run(server)).join();
    }

    private static StructureTemplateManager templates(MinecraftServer server) {
        //? if >=26.2 {
        return server.getStructureTemplateManager();
        //?} else {
        /*return server.getStructureManager();
        *///?}
    }

    private static int worldTop(ServerLevel level) {
        //? if >=1.21.2 {
        return level.getMaxY();
        //?} else {
        /*return level.getMaxBuildHeight() - 1;
        *///?}
    }

    private static Result cityHeights(MinecraftServer server) {
        ServerLevel end = server.getLevel(Level.END);
        int top = worldTop(end);
        int ceiling = CityBuilder.ceiling(top);
        StructureTemplateManager templates = templates(server);
        int cities = 0;
        int over = 0;
        int highest = Integer.MIN_VALUE;
        int widest = 0;
        long pieces = 0;
        long bridges = 0;
        long ships = 0;
        long vanillaPieces = 0;
        long vanillaBridges = 0;
        int vanillaHighestRise = 0;
        int highestRise = 0;
        int small = 0;
        int vanillaSmall = 0;
        for (int startY = 60; startY <= 140; startY += 20) {
            for (int seed = 0; seed < 300; seed++) {
                BlockPos origin = new BlockPos(0, startY, 0);
                RandomSource random = RandomSource.create(seed * 31L + startY);
                Rotation rotation = Rotation.getRandom(random);
                List<StructurePiece> city = CityBuilder.build(templates, origin, rotation, random, top);
                cities++;
                pieces += city.size();
                int cityTop = Integer.MIN_VALUE;
                for (StructurePiece piece : city) {
                    BoundingBox box = piece.getBoundingBox();
                    cityTop = Math.max(cityTop, box.maxY());
                    widest = Math.max(widest, Math.max(Math.max(-box.minX(), box.maxX()), Math.max(-box.minZ(), box.maxZ())));
                    String name = templateName(piece);
                    if ("bridge_piece".equals(name) || "bridge_steep_stairs".equals(name) || "bridge_gentle_stairs".equals(name)) {
                        bridges++;
                    } else if ("ship".equals(name)) {
                        ships++;
                    }
                }
                highest = Math.max(highest, cityTop);
                if (city.size() < 20) {
                    small++;
                }
                highestRise = Math.max(highestRise, cityTop - startY);
                if (cityTop > ceiling) {
                    over++;
                }

                List<StructurePiece> vanilla = new ArrayList<>();
                RandomSource vanillaRandom = RandomSource.create(seed * 31L + startY);
                EndCityPieces.startHouseTower(templates, origin, Rotation.getRandom(vanillaRandom), vanilla, vanillaRandom);
                vanillaPieces += vanilla.size();
                if (vanilla.size() < 20) {
                    vanillaSmall++;
                }
                int vanillaTop = Integer.MIN_VALUE;
                for (StructurePiece piece : vanilla) {
                    vanillaTop = Math.max(vanillaTop, piece.getBoundingBox().maxY());
                    String name = templateName(piece);
                    if (name != null && name.startsWith("bridge_") && !name.equals("bridge_end")) {
                        vanillaBridges++;
                    }
                }
                vanillaHighestRise = Math.max(vanillaHighestRise, vanillaTop - startY);
            }
        }
        String detail = String.format(
            "%d cities, world top %d, ceiling %d, highest piece %d, %d over; per city %.1f pieces (vanilla %.1f), %.1f bridge pieces (vanilla %.1f), %.2f ships, %d small (vanilla %d); tallest %d blocks (vanilla %d), reach %d blocks",
            cities, top, ceiling, highest, over, pieces / (double) cities, vanillaPieces / (double) cities,
            bridges / (double) cities, vanillaBridges / (double) cities, ships / (double) cities, small, vanillaSmall, highestRise, vanillaHighestRise, widest);
        return ol1v3.comparator.api.Checks.result(over == 0 && highest <= ceiling, detail);
    }

    private static BlockPos lastCity;

    /**
     * Picks the n-th city spot, loads the chunks a city there can cover (the place command needs them loaded) and moves
     * the player to a viewpoint south-west of it, above, looking north-east and a little down.
     */
    private static Result citySpot(MinecraftServer server, int n) {
        ServerLevel end = server.getLevel(Level.END);
        BlockPos spot = findSpot(end, n);
        if (spot == null) {
            return ol1v3.comparator.api.Checks.fail("no spot for a city found");
        }
        lastCity = spot;
        int x = spot.getX();
        int z = spot.getZ();
        // At most 256 chunks per forceload: two halves
        run(server, "execute in minecraft:the_end run forceload add " + (x - SCAN) + " " + (z - SCAN) + " " + (x + SCAN) + " " + z);
        run(server, "execute in minecraft:the_end run forceload add " + (x - SCAN) + " " + (z + 1) + " " + (x + SCAN) + " " + (z + SCAN));
        run(server, "execute in minecraft:the_end run tp @a " + (x - 110) + " " + (spot.getY() + 100) + " " + (z + 110) + " -135 14");
        return ol1v3.comparator.api.Checks.pass("city spot " + x + " " + spot.getY() + " " + z);
    }

    /** Builds a city at the spot {@code city_spot} picked, the way world generation does. */
    private static Result placeCity(MinecraftServer server) {
        BlockPos spot = lastCity;
        if (spot == null) {
            return ol1v3.comparator.api.Checks.fail("no city spot");
        }
        run(server, "execute in minecraft:the_end run place structure minecraft:end_city " + spot.getX() + " " + spot.getY() + " " + spot.getZ());
        return ol1v3.comparator.api.Checks.pass("placed at " + spot.getX() + " " + spot.getY() + " " + spot.getZ());
    }

    /** The highest block around the last placed city (run once the player is there, so its chunks are loaded). */
    private static Result cityTop(MinecraftServer server) {
        ServerLevel end = server.getLevel(Level.END);
        BlockPos spot = lastCity;
        if (spot == null) {
            return ol1v3.comparator.api.Checks.fail("no city placed");
        }
        int highest = Integer.MIN_VALUE;
        int topX = 0;
        int topZ = 0;
        int columns = 0;
        for (int dx = -SCAN; dx <= SCAN; dx++) {
            for (int dz = -SCAN; dz <= SCAN; dz++) {
                int bx = spot.getX() + dx;
                int bz = spot.getZ() + dz;
                if (!end.hasChunk(bx >> 4, bz >> 4)) {
                    continue;
                }
                columns++;
                int y = end.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1;
                if (y > highest) {
                    highest = y;
                    topX = bx;
                    topZ = bz;
                }
            }
        }
        int ceiling = CityBuilder.ceiling(worldTop(end));
        String ground = "ground under the start: " + end.getBlockState(spot.below()).getBlock() + ", terrain columns around it: "
            + end.getHeight(Heightmap.Types.OCEAN_FLOOR, spot.getX() + 20, spot.getZ()) + " / " + end.getHeight(Heightmap.Types.OCEAN_FLOOR, spot.getX(), spot.getZ() + 20)
            + " / " + end.getHeight(Heightmap.Types.OCEAN_FLOOR, spot.getX() - 20, spot.getZ()) + "; ";
        String detail = ground + "highest block y " + highest + " at " + topX + " " + topZ + " (city starts at y " + spot.getY()
            + ", ceiling " + ceiling + ", world top " + worldTop(end) + "), " + columns + " columns loaded";
        return ol1v3.comparator.api.Checks.result(highest > spot.getY() + 15 && highest <= ceiling, detail);
    }

    /** How far around the start the highest block is looked for: a little past the furthest a city reaches. */
    private static final int SCAN = 128;

    /** The n-th chunk, walking outwards in the End's outer islands, where an End City can start (y 60 or more). */
    private static BlockPos findSpot(ServerLevel end, int n) {
        var generator = end.getChunkSource().getGenerator();
        var randomState = end.getChunkSource().randomState();
        int found = 0;
        for (int cx = 70; cx < 400; cx++) {
            for (int cz = -8; cz <= 8; cz += 4) {
                int x = cx * 16 + 7;
                int z = cz * 16 + 7;
                int lowest = Integer.MAX_VALUE;
                for (int[] corner : new int[][]{{0, 0}, {5, 0}, {0, 5}, {5, 5}, {-5, 0}, {0, -5}}) {
                    lowest = Math.min(lowest, generator.getFirstOccupiedHeight(x + corner[0], z + corner[1], Heightmap.Types.WORLD_SURFACE_WG, end, randomState) + 1);
                }
                //? if >=26.4 {
                boolean highlands = generator.getBiomeSource().createUncachedResolver(randomState)
                    .getNoiseBiome(x >> 2, lowest >> 2, z >> 2).is(Biomes.END_HIGHLANDS);
                //?} else {
                /*boolean highlands = generator.getBiomeSource()
                    .getNoiseBiome(x >> 2, lowest >> 2, z >> 2, randomState.sampler()).is(Biomes.END_HIGHLANDS);
                *///?}
                if (lowest < 62 || !highlands) {
                    continue;
                }
                if (found++ == n) {
                    return new BlockPos(x, lowest, z);
                }
                cx += 20; // the next spot well away from this city
                break;
            }
        }
        return null;
    }

    private static void run(MinecraftServer server, String command) {
        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command);
    }

    private static final Field TEMPLATE_NAME = findTemplateName();

    private static Field findTemplateName() {
        try {
            Field field = TemplateStructurePiece.class.getDeclaredField("templateName");
            field.setAccessible(true);
            return field;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static String templateName(StructurePiece piece) {
        if (TEMPLATE_NAME == null || !(piece instanceof TemplateStructurePiece)) {
            return null;
        }
        try {
            return (String) TEMPLATE_NAME.get(piece);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }
}
