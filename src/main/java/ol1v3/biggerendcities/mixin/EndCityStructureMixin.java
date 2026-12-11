package ol1v3.biggerendcities.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.EndCityStructure;
import ol1v3.biggerendcities.city.CityBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * End Cities are laid out by {@link CityBuilder} instead of vanilla's {@code EndCityPieces}. The system property
 * {@code biggerendcities.vanilla=true} leaves them to vanilla (for before/after comparisons).
 */
@Mixin(EndCityStructure.class)
public abstract class EndCityStructureMixin {
    @Inject(method = "generatePieces", at = @At("HEAD"), cancellable = true)
    private void biggerendcities$buildCity(StructurePiecesBuilder builder, BlockPos startPos, Rotation rotation,
                                           Structure.GenerationContext context, CallbackInfo ci) {
        if (Boolean.getBoolean("biggerendcities.vanilla")) {
            return;
        }
        //? if >=1.21.2 {
        int worldTop = context.heightAccessor().getMaxY();
        //?} else {
        /*int worldTop = context.heightAccessor().getMaxBuildHeight() - 1;
        *///?}
        CityBuilder.build(context.structureTemplateManager(), startPos, rotation, context.random(), worldTop)
            .forEach(builder::addPiece);
        ci.cancel();
    }
}
