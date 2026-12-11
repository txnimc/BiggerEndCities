package ol1v3.biggerendcities.city;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.structures.EndCityPieces.EndCityPiece;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * Lays out one End City from the vanilla End City templates, as vanilla's {@code EndCityPieces} does, but bigger and
 * with more branches, and never past the build limit: every piece has to fit under {@link #ceiling} and inside the
 * area the game places a structure's pieces in. Towers stop growing (and get their top) where the next floor would not
 * fit, and a branch that cannot fit is left out.
 * <p>
 * The pieces are vanilla {@link EndCityPiece}s, so saved chunks need nothing from this mod, and loot, shulkers and the
 * elytra are vanilla's. One builder per city: no state is shared between cities generated on different threads.
 */
public final class CityBuilder {
    /** How deep the branching goes (vanilla's limit too). */
    static final int MAX_DEPTH = 8;
    /** Blocks kept free under the top of the world. */
    static final int TOP_MARGIN = 8;
    /**
     * How far a piece may reach from the city's start, in blocks. The game places a structure's pieces only within 8
     * chunks of its starting chunk; anything further would be cut off at a chunk border, so it is not built at all.
     */
    static final int HORIZONTAL_REACH = 120;
    /** End ships per city. */
    static final int MAX_SHIPS = 3;
    /** Floors of a fat tower, counting the first. */
    static final int MAX_FAT_TOWER_FLOORS = 7;

    private record Attachment(Rotation rotation, BlockPos offset) {
    }

    /** Where bridges leave a small tower floor ({@code tower_piece}), one per side. */
    private static final List<Attachment> TOWER_SIDES = List.of(
        new Attachment(Rotation.NONE, new BlockPos(1, -1, 0)),
        new Attachment(Rotation.CLOCKWISE_90, new BlockPos(6, -1, 1)),
        new Attachment(Rotation.COUNTERCLOCKWISE_90, new BlockPos(0, -1, 5)),
        new Attachment(Rotation.CLOCKWISE_180, new BlockPos(5, -1, 6)));
    /** Where bridges leave a fat tower floor ({@code fat_tower_middle}), one per side. */
    private static final List<Attachment> FAT_TOWER_SIDES = List.of(
        new Attachment(Rotation.NONE, new BlockPos(4, -1, 0)),
        new Attachment(Rotation.CLOCKWISE_90, new BlockPos(12, -1, 4)),
        new Attachment(Rotation.COUNTERCLOCKWISE_90, new BlockPos(0, -1, 8)),
        new Attachment(Rotation.CLOCKWISE_180, new BlockPos(8, -1, 12)));

    @FunctionalInterface
    private interface Section {
        boolean generate(int depth, EndCityPiece parent, BlockPos offset, List<StructurePiece> pieces);
    }

    private final StructureTemplateManager templates;
    private final RandomSource random;
    private final int ceiling;
    private final int minX;
    private final int maxX;
    private final int minZ;
    private final int maxZ;
    private int ships;
    /** Which piece each piece was attached to, and which are bridge pieces: see {@link #hangsFrom}. */
    private final Map<StructurePiece, StructurePiece> attachedTo = new IdentityHashMap<>();
    private final Map<StructurePiece, Boolean> bridgePieces = new IdentityHashMap<>();

    private CityBuilder(StructureTemplateManager templates, BlockPos origin, RandomSource random, int worldTop) {
        this.templates = templates;
        this.random = random;
        this.ceiling = worldTop - TOP_MARGIN;
        this.minX = origin.getX() - HORIZONTAL_REACH;
        this.maxX = origin.getX() + HORIZONTAL_REACH;
        this.minZ = origin.getZ() - HORIZONTAL_REACH;
        this.maxZ = origin.getZ() + HORIZONTAL_REACH;
    }

    /**
     * The pieces of a city starting at {@code origin}.
     *
     * @param worldTop the highest block y of the dimension (inclusive)
     */
    public static List<StructurePiece> build(StructureTemplateManager templates, BlockPos origin, Rotation rotation,
                                             RandomSource random, int worldTop) {
        return new CityBuilder(templates, origin, random, worldTop).start(origin, rotation);
    }

    /** The highest block y any piece of a city reaches, for checks. */
    public static int ceiling(int worldTop) {
        return worldTop - TOP_MARGIN;
    }

    private List<StructurePiece> start(BlockPos origin, Rotation rotation) {
        List<StructurePiece> pieces = new ArrayList<>();
        EndCityPiece last = add(pieces, new EndCityPiece(templates, "base_floor", origin, rotation, true));
        last = add(pieces, piece(last, new BlockPos(-1, 0, -1), "second_floor_1", rotation, false));
        last = add(pieces, piece(last, new BlockPos(-1, 4, -1), "third_floor_1", rotation, false));
        last = add(pieces, piece(last, new BlockPos(-1, 8, -1), "third_roof", rotation, true));
        branch(this::tower, 1, last, null, pieces);
        return pieces;
    }

    // Sections. Each adds its pieces to `pieces`; branch() checks them against the rest of the city.

    /** A house of one to four floors, on the far end of a bridge, with a tower on its roof. */
    private boolean house(int depth, EndCityPiece parent, BlockPos offset, List<StructurePiece> pieces) {
        if (depth > MAX_DEPTH) {
            return false;
        }
        Rotation rotation = parent.placeSettings().getRotation();
        EndCityPiece base = piece(parent, offset, "base_floor", rotation, true);
        if (!fits(base)) {
            return false;
        }
        // The tallest house that fits, from a random number of floors down
        for (int floors = 1 + random.nextInt(4); floors >= 1; floors--) {
            List<StructurePiece> house = new ArrayList<>();
            EndCityPiece roof = stackHouse(base, floors, rotation, house);
            if (allFit(house)) {
                add(pieces, base);
                pieces.addAll(house);
                branch(this::tower, depth + 1, roof, null, pieces);
                return true;
            }
        }
        EndCityPiece roof = piece(base, new BlockPos(-1, 4, -1), "base_roof", rotation, true);
        if (!fits(roof)) {
            return false;
        }
        add(pieces, base);
        add(pieces, roof);
        return true;
    }

    private EndCityPiece stackHouse(EndCityPiece base, int floors, Rotation rotation, List<StructurePiece> out) {
        EndCityPiece last = add(out, piece(base, new BlockPos(-1, 0, -1), "second_floor_2", rotation, false));
        if (floors == 1) {
            return add(out, piece(last, new BlockPos(-1, 8, -1), "second_roof", rotation, false));
        }
        last = add(out, piece(last, new BlockPos(-1, 4, -1), "third_floor_2", rotation, false));
        for (int i = 2; i < floors; i++) {
            last = add(out, piece(last, new BlockPos(0, 4, 0), "third_floor_2", rotation, false));
        }
        return add(out, piece(last, new BlockPos(-1, 8, -1), "third_roof", rotation, true));
    }

    /**
     * A slim tower on a roof. Any of its floors below the top can be a junction with bridges on its sides (vanilla
     * allows one); a tower without one grows into a fat tower.
     */
    private boolean tower(int depth, EndCityPiece parent, BlockPos offset, List<StructurePiece> pieces) {
        Rotation rotation = parent.placeSettings().getRotation();
        EndCityPiece last = piece(parent, new BlockPos(3 + random.nextInt(2), -3, 3 + random.nextInt(2)), "tower_base", rotation, true);
        EndCityPiece first = piece(last, new BlockPos(0, 7, 0), "tower_piece", rotation, true);
        if (!fits(last) || !fits(first) || !fits(towerTop(first, rotation))) {
            return false;
        }
        add(pieces, last);
        last = add(pieces, first);

        List<EndCityPiece> junctions = new ArrayList<>();
        if (random.nextInt(4) == 0) {
            junctions.add(last);
        }
        int floors = 1 + random.nextInt(3);
        for (int i = 0; i < floors; i++) {
            EndCityPiece next = piece(last, new BlockPos(0, 4, 0), "tower_piece", rotation, true);
            if (!fits(next) || !fits(towerTop(next, rotation))) {
                break;
            }
            last = add(pieces, next);
            if (i < floors - 1 && random.nextInt(3) == 0) {
                junctions.add(last);
            }
        }

        if (junctions.isEmpty() && depth != MAX_DEPTH - 1
            && branch(this::fatTower, depth + 1, last, null, pieces)) {
            return true;
        }
        for (EndCityPiece junction : junctions) {
            bridges(depth, junction, TOWER_SIDES, rotation, pieces);
        }
        add(pieces, towerTop(last, rotation));
        return true;
    }

    private EndCityPiece towerTop(EndCityPiece floor, Rotation rotation) {
        return piece(floor, new BlockPos(-1, 4, -1), "tower_top", rotation, true);
    }

    /** A fat tower: a stack of wide floors, each with bridges going out on some of its sides. */
    private boolean fatTower(int depth, EndCityPiece parent, BlockPos offset, List<StructurePiece> pieces) {
        Rotation rotation = parent.placeSettings().getRotation();
        EndCityPiece base = piece(parent, new BlockPos(-3, 4, -3), "fat_tower_base", rotation, true);
        EndCityPiece last = piece(base, new BlockPos(0, 4, 0), "fat_tower_middle", rotation, true);
        if (!fits(base) || !fits(last) || !fits(fatTowerTop(last, rotation))) {
            return false;
        }
        add(pieces, base);
        add(pieces, last);

        for (int floor = 1; floor < MAX_FAT_TOWER_FLOORS && random.nextInt(5) != 0; floor++) {
            EndCityPiece next = piece(last, new BlockPos(0, 8, 0), "fat_tower_middle", rotation, true);
            if (!fits(next) || !fits(fatTowerTop(next, rotation))) {
                break;
            }
            last = add(pieces, next);
            bridges(depth, last, FAT_TOWER_SIDES, rotation, pieces);
        }
        add(pieces, fatTowerTop(last, rotation));
        return true;
    }

    private EndCityPiece fatTowerTop(EndCityPiece floor, Rotation rotation) {
        return piece(floor, new BlockPos(-2, 8, -2), "fat_tower_top", rotation, true);
    }

    /** Bridges out of some sides of a tower floor: each side about half the time, never none. */
    private void bridges(int depth, EndCityPiece floor, List<Attachment> sides, Rotation rotation, List<StructurePiece> pieces) {
        int first = random.nextInt(sides.size());
        for (int i = 0; i < sides.size(); i++) {
            Attachment side = sides.get((first + i) % sides.size());
            if (i == 0 || random.nextInt(5) < 3) {
                EndCityPiece end = piece(floor, side.offset(), "bridge_end", rotation.getRotated(side.rotation()), true);
                if (!fits(end)) {
                    continue;
                }
                add(pieces, end);
                if (!branch(this::bridge, depth + 1, end, null, pieces)) {
                    pieces.remove(pieces.size() - 1); // no stub that leads nowhere
                }
            }
        }
    }

    /** A bridge, long near the middle of the city and shorter further out, to a house or an End ship. */
    private boolean bridge(int depth, EndCityPiece parent, BlockPos offset, List<StructurePiece> pieces) {
        Rotation rotation = parent.placeSettings().getRotation();
        int length = 1 + random.nextInt(4) + Math.max(0, 6 - depth / 2);
        EndCityPiece last = add(pieces, piece(parent, new BlockPos(0, 0, -4), "bridge_piece", rotation, true));
        int rise = 0;
        for (int i = 0; i < length; i++) {
            EndCityPiece next;
            int nextRise;
            if (random.nextBoolean()) {
                next = piece(last, new BlockPos(0, rise, -4), "bridge_piece", rotation, true);
                nextRise = 0;
            } else if (random.nextBoolean()) {
                next = piece(last, new BlockPos(0, rise, -4), "bridge_steep_stairs", rotation, true);
                nextRise = 4;
            } else {
                next = piece(last, new BlockPos(0, rise, -8), "bridge_gentle_stairs", rotation, true);
                nextRise = 4;
            }
            if (!fits(next)) {
                break;
            }
            last = add(pieces, next);
            rise = nextRise;
        }

        boolean shipped = false;
        if (ships < MAX_SHIPS && random.nextInt(Math.max(2, 9 - depth)) == 0) {
            EndCityPiece ship = piece(last, new BlockPos(-8 + random.nextInt(8), rise, -70 + random.nextInt(10)), "ship", rotation, true);
            if (fits(ship)) {
                add(pieces, ship);
                ships++;
                shipped = true;
            }
        }
        if (!shipped && !branch(this::house, depth + 1, last, new BlockPos(-3, rise + 1, -11), pieces)) {
            return false;
        }

        add(pieces, piece(last, new BlockPos(4, rise, 0), "bridge_end", rotation.getRotated(Rotation.CLOCKWISE_180), true));
        return true;
    }

    // Plumbing, as in vanilla's EndCityPieces

    /**
     * Generates a section and keeps it only if all of it fits and none of it runs into the rest of the city, except
     * the pieces it hangs from. (Vanilla lets a section run into anything of the branch it grew from, which in a city
     * this size puts ships and bridges through towers.)
     */
    private boolean branch(Section section, int depth, EndCityPiece parent, BlockPos offset, List<StructurePiece> pieces) {
        if (depth > MAX_DEPTH) {
            return false;
        }
        List<StructurePiece> children = new ArrayList<>();
        if (!section.generate(depth, parent, offset, children)) {
            return false;
        }
        for (StructurePiece child : children) {
            if (!fits(child) || collides(child, pieces)) {
                return false;
            }
        }
        pieces.addAll(children);
        return true;
    }

    private boolean collides(StructurePiece piece, List<StructurePiece> pieces) {
        BoundingBox box = piece.getBoundingBox();
        for (StructurePiece other : pieces) {
            if (other.getBoundingBox().intersects(box) && !hangsFrom(piece, other)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Whether {@code piece} hangs from {@code ancestor}: one of the pieces of the building it belongs to or starts
     * from, up to the bridge that leads into it. A tower may touch the house under it, a bridge the tower floor it
     * leaves from, but a branch that turns back towards where it came from must not run through earlier buildings.
     */
    private boolean hangsFrom(StructurePiece piece, StructurePiece ancestor) {
        int bridges = 0;
        for (StructurePiece at = attachedTo.get(piece); at != null; at = attachedTo.get(at)) {
            if (at == ancestor) {
                return true;
            }
            if (bridgePieces.containsKey(at) && ++bridges >= 2) {
                return false;
            }
        }
        return false;
    }

    private EndCityPiece piece(EndCityPiece parent, BlockPos offset, String template, Rotation rotation, boolean overwrite) {
        EndCityPiece child = new EndCityPiece(templates, template, parent.templatePosition(), rotation, overwrite);
        BlockPos at = parent.template().calculateConnectedPosition(parent.placeSettings(), offset, child.placeSettings(), BlockPos.ZERO);
        child.move(at.getX(), at.getY(), at.getZ());
        attachedTo.put(child, parent);
        if (template.startsWith("bridge_")) {
            bridgePieces.put(child, true);
        }
        return child;
    }

    private static <T extends StructurePiece> T add(List<StructurePiece> pieces, T piece) {
        pieces.add(piece);
        return piece;
    }

    private boolean fits(StructurePiece piece) {
        BoundingBox box = piece.getBoundingBox();
        return box.maxY() <= ceiling && box.minX() >= minX && box.maxX() <= maxX && box.minZ() >= minZ && box.maxZ() <= maxZ;
    }

    private boolean allFit(List<StructurePiece> pieces) {
        for (StructurePiece piece : pieces) {
            if (!fits(piece)) {
                return false;
            }
        }
        return true;
    }
}
