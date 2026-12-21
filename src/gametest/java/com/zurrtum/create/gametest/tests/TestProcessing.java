package com.zurrtum.create.gametest.tests;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import java.util.List;

import com.zurrtum.create.AllBlocks;
import com.zurrtum.create.AllItems;
import com.zurrtum.create.Create;
import com.zurrtum.create.content.processing.recipe.ProcessingOutput;
import com.zurrtum.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.zurrtum.create.foundation.item.ItemHelper;
import com.zurrtum.create.gametest.CreateGameTestHelper;
import com.zurrtum.create.gametest.CreateGameTests;
import com.zurrtum.create.infrastructure.component.SequencedAssemblyJunk;

import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

public class TestProcessing extends CreateGameTests {
	@GameTest(structure = "create:processing/brass_mixing", maxTicks = CreateGameTestHelper.TEN_SECONDS, skyAccess = true)
	public static void brassMixing(CreateGameTestHelper helper) {
		BlockPos lever = new BlockPos(2, 3, 2);
		BlockPos chest = new BlockPos(7, 3, 1);
		helper.pullLever(lever);
		helper.succeedWhen(() -> helper.assertContainerContains(chest, AllItems.BRASS_INGOT));
	}

	@GameTest(structure = "create:processing/brass_mixing_2", maxTicks = CreateGameTestHelper.TWENTY_SECONDS, skyAccess = true)
	public static void brassMixing2(CreateGameTestHelper helper) {
		BlockPos basinLever = new BlockPos(3, 3, 1);
		BlockPos armLever = new BlockPos(3, 3, 5);
		BlockPos output = new BlockPos(1, 2, 3);
		helper.pullLever(armLever);
		helper.whenSecondsPassed(7, () -> helper.pullLever(armLever));
		helper.whenSecondsPassed(10, () -> helper.pullLever(basinLever));
		helper.succeedWhen(() -> helper.assertContainerContains(output, AllItems.BRASS_INGOT));
	}

	@GameTest(structure = "create:processing/potion_brewing", maxTicks = CreateGameTestHelper.THIRTY_SECONDS, skyAccess = true)
	public static void potionBrewing(CreateGameTestHelper helper) {
		BlockPos chest = new BlockPos(8, 3, 5);
		BlockPos potionLever = new BlockPos(2, 3, 4);
		BlockPos bottleLever = new BlockPos(7, 3, 2);
		ItemStack expected = PotionContents.createItemStack(Items.POTION, Potions.HEALING);

		helper.pullLever(potionLever);
		helper.whenSecondsPassed(15, () -> helper.pullLever(bottleLever));
		helper.succeedWhen(() -> helper.assertContainerContains(chest, expected));
	}

	@GameTest(structure = "create:processing/spout_crafting", maxTicks = CreateGameTestHelper.TEN_SECONDS, skyAccess = true)
	public static void spoutCrafting(CreateGameTestHelper helper) {
		BlockPos chest = new BlockPos(5, 3, 1);
		helper.pullLever(2, 3, 2);
		helper.succeedWhen(() -> helper.assertContainerContains(chest, Items.REDSTONE));
	}

	@GameTest(structure = "create:processing/crushing_wheel_crafting", maxTicks = CreateGameTestHelper.TEN_SECONDS, skyAccess = true)
	public static void crushingWheelCrafting(CreateGameTestHelper helper) {
		BlockPos chest = new BlockPos(1, 4, 3);
		List<BlockPos> levers = List.of(
				new BlockPos(2, 3, 2),
				new BlockPos(6, 3, 2),
				new BlockPos(3, 7, 3)
		);
		levers.forEach(helper::pullLever);
		ItemStack expected = new ItemStack(AllBlocks.CRUSHING_WHEEL, 2);
		helper.succeedWhen(() -> helper.assertContainerContains(chest, expected));
	}

	@GameTest(structure = "create:processing/precision_mechanism_crafting", maxTicks = CreateGameTestHelper.TWENTY_SECONDS, skyAccess = true)
	public static void precisionMechanismCrafting(CreateGameTestHelper helper) {
		BlockPos lever = new BlockPos(6, 3, 6);
		BlockPos output = new BlockPos(11, 3, 1);
		// Left to chance, all 16 come out right in one of 35 runs and there is no scrap to find.
		SequencedAssemblyJunk.random.setSeed(0);
		helper.pullLever(lever);

		SequencedAssemblyRecipe recipe = (SequencedAssemblyRecipe) helper.getLevel().recipeAccess()
				.byKey(ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Create.MOD_ID, "sequenced_assembly/precision_mechanism")))
				.orElseThrow(() -> helper.assertionException(Component.literal("Precision Mechanism recipe not found"))).value();
		Item result = recipe.result().item().value();
		Item[] possibleResults = recipe.junks().stream()
				.map(junk -> junk.item().value())
				.filter(item -> item != result)
				.toArray(Item[]::new);

		helper.succeedWhen(() -> {
			helper.assertContainerContains(output, result);
			helper.assertAnyContained(output, possibleResults);
		});
	}

	@GameTest(structure = "create:processing/sand_washing", maxTicks = CreateGameTestHelper.TEN_SECONDS, skyAccess = true)
	public static void sandWashing(CreateGameTestHelper helper) {
		BlockPos leverPos = new BlockPos(5, 3, 1);
		helper.pullLever(leverPos);
		BlockPos chestPos = new BlockPos(8, 3, 2);
		helper.succeedWhen(() -> helper.assertContainerContains(chestPos, Items.CLAY_BALL));
	}

	@GameTest(structure = "create:processing/stone_cobble_sand_crushing", maxTicks = CreateGameTestHelper.TEN_SECONDS, skyAccess = true)
	public static void stoneCobbleSandCrushing(CreateGameTestHelper helper) {
		BlockPos chest = new BlockPos(1, 6, 2);
		BlockPos lever = new BlockPos(2, 3, 1);
		helper.pullLever(lever);
		ItemStack expected = new ItemStack(Items.SAND, 5);
		helper.succeedWhen(() -> helper.assertContainerContains(chest, expected));
	}

	@GameTest(structure = "create:processing/track_crafting", maxTicks = CreateGameTestHelper.TEN_SECONDS, skyAccess = true)
	public static void trackCrafting(CreateGameTestHelper helper) {
		BlockPos output = new BlockPos(7, 3, 2);
		BlockPos lever = new BlockPos(2, 3, 1);
		helper.pullLever(lever);
		ItemStack expected = new ItemStack(AllBlocks.TRACK, 6);
		helper.succeedWhen(() -> {
			helper.assertContainerContains(output, expected);
			Container handler = helper.itemStorageAt(output);
			handler.extract(ItemHelper.sameItemPredicate(expected), 6);
			helper.assertContainerEmpty(output);
		});
	}

	@GameTest(structure = "create:processing/water_filling_bottle", maxTicks = CreateGameTestHelper.FIVE_SECONDS, skyAccess = true)
	public static void waterFillingBottle(CreateGameTestHelper helper) {
		BlockPos lever = new BlockPos(3, 3, 3);
		BlockPos output = new BlockPos(2, 2, 4);
		ItemStack expected = PotionContents.createItemStack(Items.POTION, Potions.WATER);
		helper.pullLever(lever);
		helper.succeedWhen(() -> helper.assertContainerContains(output, expected));
	}

	@GameTest(structure = "create:processing/wheat_milling", maxTicks = CreateGameTestHelper.FIVE_SECONDS, skyAccess = true)
	public static void wheatMilling(CreateGameTestHelper helper) {
		BlockPos output = new BlockPos(1, 2, 1);
		BlockPos lever = new BlockPos(1, 7, 1);
		helper.pullLever(lever);
		ItemStack expected = new ItemStack(AllItems.WHEAT_FLOUR, 3);
		helper.succeedWhen(() -> helper.assertContainerContains(output, expected));
	}

	@GameTest(structure = "create:processing/mixer_crafting_remainders", maxTicks = CreateGameTestHelper.TWENTY_SECONDS, skyAccess = true)
	public static void mixerCraftingRemainders(CreateGameTestHelper helper) {
		BlockPos output = new BlockPos(1, 3, 1);
		BlockPos lever = new BlockPos(5, 4, 1);
		helper.pullLever(lever);

		ItemStack expectedDough = new ItemStack(AllItems.DOUGH, 3);
		ItemStack expectedBuckets = new ItemStack(Items.BUCKET, 3);
		helper.succeedWhen(() -> {
			helper.assertContainerContains(output, expectedDough);
			helper.assertContainerContains(output, expectedBuckets);
		});
	}
}
