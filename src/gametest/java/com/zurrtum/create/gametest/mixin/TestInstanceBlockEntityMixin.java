package com.zurrtum.create.gametest.mixin;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.TestInstanceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Places the test structures with block updates, as the game did when Create's tests were written.
 */
@Mixin(TestInstanceBlockEntity.class)
public class TestInstanceBlockEntityMixin {
	@ModifyArg(method = "placeStructure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;setKnownShape(Z)Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;"))
	private boolean updateShapes(boolean knownShape) {
		return false;
	}

	@ModifyArg(method = "placeStructure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;placeInWorld(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Lnet/minecraft/util/RandomSource;I)Z"))
	private int updateBlocks(int updateMode) {
		return Block.UPDATE_CLIENTS;
	}
}
