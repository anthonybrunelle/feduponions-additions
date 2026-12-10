package com.pantzer101.fuoadditions.robot;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class RobotTests {
    @GameTest(template = "empty")
    public static void cinderSentrySpawnsInTheNether(GameTestHelper helper) {
        var biomes = helper.getLevel().registryAccess().registryOrThrow(Registries.BIOME);
        for (var key : java.util.List.of(Biomes.NETHER_WASTES, Biomes.BASALT_DELTAS, Biomes.CRIMSON_FOREST)) {
            var biome = biomes.getHolderOrThrow(key).value();
            boolean listed = biome.getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                    .anyMatch(data -> data.type == FedUpOnionsAdditions.CINDER_SENTRY.get());
            helper.assertTrue(listed, "Cinder Sentries should spawn in " + key.location());
        }
        boolean inPlains = biomes.getHolderOrThrow(Biomes.PLAINS).value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                .anyMatch(data -> data.type == FedUpOnionsAdditions.CINDER_SENTRY.get());
        helper.assertFalse(inPlains, "Cinder Sentries are Nether only");
        helper.succeed();
    }

    @GameTest(template = "empty_large")
    public static void cinderSentryShootsFireballs(GameTestHelper helper) {
        CinderSentry sentry = helper.spawnWithNoFreeWill(FedUpOnionsAdditions.CINDER_SENTRY.get(), new BlockPos(1, 1, 1));
        var target = helper.spawnWithNoFreeWill(net.minecraft.world.entity.EntityType.PIG, new BlockPos(1, 1, 5));
        helper.assertTrue(sentry.fireImmune(), "Cinder Sentries shouldn't burn");
        sentry.performRangedAttack(target, 1.0f);
        AABB around = new AABB(sentry.blockPosition()).inflate(4);
        helper.assertTrue(sentry.isCharging(), "The sentry should charge up first");
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(SmallFireball.class, around).isEmpty(), "No fireball until the charge is full");
        helper.runAfterDelay(CinderSentry.CHARGE_TICKS + 1, () -> {
            helper.assertFalse(sentry.isCharging(), "The charge should be spent");
            var fireballs = helper.getLevel().getEntitiesOfClass(SmallFireball.class, around);
            helper.assertTrue(fireballs.size() == 1, "Expected one fireball after charging, found " + fireballs.size()
                    + " (target alive " + target.isAlive() + ", in sight " + sentry.hasLineOfSight(target)
                    + ", all fireballs " + helper.getLevel().getEntitiesOfClass(SmallFireball.class, around.inflate(30)).size() + ")");
            helper.assertTrue(fireballs.get(0).getOwner() == sentry, "The fireball should be the sentry's");
            helper.assertTrue(fireballs.get(0).getDeltaMovement().z > 0, "The fireball should fly towards the target");
            fireballs.forEach(fireball -> fireball.discard());
            sentry.discard();
            target.discard();
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void robotsDropCircuits(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.get(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "circuit_test"));
        for (var type : java.util.List.of(FedUpOnionsAdditions.BUNKER_GUARD.get(), FedUpOnionsAdditions.CINDER_SENTRY.get())) {
            var robot = helper.spawnWithNoFreeWill(type, new BlockPos(1, 1, 1));
            var table = level.getServer().reloadableRegistries().getLootTable(type.getDefaultLootTable());
            var params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.THIS_ENTITY, robot)
                    .withParameter(LootContextParams.ORIGIN, robot.position())
                    .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(player))
                    .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                    .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                    .create(LootContextParamSets.ENTITY);
            int circuits = 0;
            for (int i = 0; i < 200; i++) {
                for (var stack : table.getRandomItems(params)) {
                    if (stack.is(FedUpOnionsAdditions.BROKEN_CIRCUIT_BOARD.get())) circuits += stack.getCount();
                }
            }
            // The main drop: 1-2 every kill
            helper.assertTrue(circuits >= 200 && circuits <= 400, type.getDescriptionId() + " dropped " + circuits + " circuits in 200 kills");
            robot.discard();
        }
        helper.succeed();
    }

    /** Both Circuit Board recipes load and make a Circuit Board (exact ingredients are free to change). */
    @GameTest(template = "empty")
    public static void circuitBoardRecipes(GameTestHelper helper) {
        var recipes = helper.getLevel().getRecipeManager();
        var registries = helper.getLevel().registryAccess();
        for (String name : new String[] { "circuit_board", "circuit_board_from_salvage" }) {
            var recipe = recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, name));
            helper.assertTrue(recipe.isPresent(), "Recipe " + name + " didn't load");
            helper.assertTrue(recipe.get().value().getResultItem(registries).is(FedUpOnionsAdditions.CIRCUIT_BOARD.get()),
                    name + " should make a Circuit Board");
        }
        var salvage = recipes.byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(FedUpOnionsAdditions.MODID, "circuit_board_from_salvage")).get();
        boolean usesBroken = salvage.value().getIngredients().stream()
                .anyMatch(ingredient -> ingredient.test(new net.minecraft.world.item.ItemStack(FedUpOnionsAdditions.BROKEN_CIRCUIT_BOARD.get())));
        helper.assertTrue(usesBroken, "Salvaging should use a Broken Circuit Board");
        helper.succeed();
    }
    @GameTest(template = "empty")
    public static void cinderSentryDropsFireCharges(GameTestHelper helper) {
        var level = helper.getLevel();
        CinderSentry sentry = helper.spawn(FedUpOnionsAdditions.CINDER_SENTRY.get(), new BlockPos(1, 1, 1));
        var table = level.getServer().reloadableRegistries().getLootTable(FedUpOnionsAdditions.CINDER_SENTRY.get().getDefaultLootTable());
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, sentry)
                .withParameter(LootContextParams.ORIGIN, sentry.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                .create(LootContextParamSets.ENTITY);
        int charges = 0;
        for (int i = 0; i < 50; i++) {
            for (var stack : table.getRandomItems(params)) {
                if (stack.is(net.minecraft.world.item.Items.FIRE_CHARGE)) charges += stack.getCount();
            }
        }
        helper.assertTrue(charges > 0, "Cinder Sentries should drop fire charges");
        sentry.discard();
        helper.succeed();
    }
}
