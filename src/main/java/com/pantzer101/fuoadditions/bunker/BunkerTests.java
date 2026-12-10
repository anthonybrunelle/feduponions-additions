package com.pantzer101.fuoadditions.bunker;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.ObjectArguments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for bunkers. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class BunkerTests {
    private static final BlockPos LOCK = new BlockPos(2, 2, 3);
    private static final BlockPos COMPUTER = new BlockPos(2, 1, 3);
    private static final int AFTER_OPENING = BunkerLockBlockEntity.OPEN_DELAY + 5;

    /** Fills the test area with stone and builds a bunker in it. */
    private static BunkerLockBlockEntity build(GameTestHelper helper, BunkerPuzzle.Kind kind) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(BunkerFeature.SIZE_X - 1, BunkerFeature.SIZE_Y - 1, BunkerFeature.SIZE_Z - 1))) {
            helper.setBlock(pos, Blocks.STONE);
        }
        BunkerFeature.placeBunker(helper.getLevel(), helper.absolutePos(BlockPos.ZERO), RandomSource.create(42), kind);
        return (BunkerLockBlockEntity) helper.getBlockEntity(LOCK);
    }

    /** How fast a survival player mines the block (0 = never). */
    private static float miningSpeed(GameTestHelper helper, BlockPos pos) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        return helper.getBlockState(pos).getDestroyProgress(player, helper.getLevel(), helper.absolutePos(pos));
    }

    @GameTest(template = "empty_large")
    public static void bunkerIsASealedBox(GameTestHelper helper) {
        build(helper, BunkerPuzzle.Kind.CIPHER);
        helper.assertBlockPresent(FedUpOnionsAdditions.BUNKER_WALL.get(), new BlockPos(0, 0, 3));
        helper.assertBlockPresent(FedUpOnionsAdditions.BUNKER_WALL.get(), new BlockPos(4, 3, 7));
        helper.assertBlockPresent(FedUpOnionsAdditions.BUNKER_LOCK.get(), LOCK);
        helper.assertBlockPresent(Blocks.BARREL, new BlockPos(1, 1, 6));
        helper.assertBlockPresent(Blocks.BARREL, new BlockPos(3, 1, 6));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 5));
        helper.assertTrue(BuiltInRegistries.BLOCK.getKey(helper.getBlockState(COMPUTER).getBlock()).getNamespace().equals("computercraft"),
                "A CC computer should be set into the wall under the lock");
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(2, 1, 2)); // room in front to use it
        helper.assertTrue(miningSpeed(helper, new BlockPos(0, 1, 4)) == 0, "Sealed bunker walls should be unbreakable");
        BarrelBlockEntity endCity = (BarrelBlockEntity) helper.getBlockEntity(new BlockPos(1, 1, 6));
        helper.assertTrue(BuiltInLootTables.END_CITY_TREASURE.equals(endCity.getLootTable()), "One barrel should hold End City treasure");
        BarrelBlockEntity second = (BarrelBlockEntity) helper.getBlockEntity(new BlockPos(3, 1, 6));
        helper.assertTrue(BunkerFeature.SECOND_BARREL.contains(second.getLootTable()), "The other should be dungeon, Ancient City or buried treasure");
        BarrelBlockEntity supplies = (BarrelBlockEntity) helper.getBlockEntity(new BlockPos(2, 1, 6));
        helper.assertTrue(BunkerFeature.SUPPLIES.equals(supplies.getLootTable()), "The middle barrel should hold bunker supplies");
        helper.succeed();
    }

    /** The supplies loot table loads (no bad item names) and actually gives items. */
    @GameTest(template = "empty")
    public static void bunkerSuppliesLootRolls(GameTestHelper helper) {
        var table = helper.getLevel().getServer().reloadableRegistries().getLootTable(BunkerFeature.SUPPLIES);
        helper.assertTrue(table != net.minecraft.world.level.storage.loot.LootTable.EMPTY, "bunker_supplies loot table is missing");
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(helper.getLevel())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
        helper.assertTrue(table.getRandomItems(params).size() >= 5, "bunker_supplies should give at least 5 stacks");
        helper.succeed();
    }

    @GameTest(template = "empty_large")
    public static void onlyPlacedInSolidGround(GameTestHelper helper) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.ZERO, new BlockPos(4, 4, 7))) helper.setBlock(pos, Blocks.STONE);
        helper.assertTrue(BunkerFeature.canPlace(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)), "Solid stone should be fine");
        helper.setBlock(new BlockPos(2, 2, 5), Blocks.WATER);
        helper.assertFalse(BunkerFeature.canPlace(helper.getLevel(), helper.absolutePos(BlockPos.ZERO)), "Water should block a bunker");
        helper.succeed();
    }

    /** Like a dungeon, a bunker needs a cave opening onto its entrance room, but not a huge open cave. */
    @GameTest(template = "empty_large")
    public static void bunkerMustTouchACave(GameTestHelper helper) {
        BlockPos origin = new BlockPos(1, 0, 1); // leaves room for the block in front of the entrance (z = 0)
        for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(6, 4, 8))) helper.setBlock(pos, Blocks.STONE);
        var level = helper.getLevel();
        BlockPos at = helper.absolutePos(origin);
        helper.assertFalse(BunkerFeature.touchesCave(level, at), "Sealed in solid rock: players could never find it");

        // A 2-tall tunnel reaching the front of the entrance room
        helper.setBlock(origin.offset(2, 1, -1), Blocks.AIR);
        helper.setBlock(origin.offset(2, 2, -1), Blocks.AIR);
        helper.assertTrue(BunkerFeature.touchesCave(level, at), "A tunnel in front of the entrance should count as a cave");
        helper.assertTrue(BunkerFeature.canPlace(level, at), "A small tunnel shouldn't stop the bunker");

        // A 1-tall crack isn't an opening
        helper.setBlock(origin.offset(2, 2, -1), Blocks.STONE);
        helper.assertFalse(BunkerFeature.touchesCave(level, at), "A 1-block crack isn't a way in");

        // Wide open on every side of the entrance: a big cave, not a hidden bunker
        for (int x = 1; x <= 3; x++) { helper.setBlock(origin.offset(x, 1, -1), Blocks.AIR); helper.setBlock(origin.offset(x, 2, -1), Blocks.AIR); }
        for (int z = 0; z <= 2; z++) {
            for (int x : new int[] { 0, 4 }) { helper.setBlock(origin.offset(x, 1, z), Blocks.AIR); helper.setBlock(origin.offset(x, 2, z), Blocks.AIR); }
        }
        helper.assertFalse(BunkerFeature.touchesCave(level, at), "Open on all 9 sides is a big cave");
        helper.succeed();
    }

    /** The clue files must really lead to the answer, for many different bunkers. */
    @GameTest(template = "empty")
    public static void everyPuzzleIsSolvableFromItsFiles(GameTestHelper helper) {
        for (long seed = 1; seed <= 200; seed++) {
            // PASSWORD: the email names a pet type and a life event; the photo log has the name and the year
            BunkerPuzzle password = BunkerPuzzle.generate(seed, BunkerPuzzle.Kind.PASSWORD);
            String mail = password.file("request"), photos = password.file("photos");
            Matcher type = Pattern.compile("my (\\w+)'s name").matcher(mail);
            helper.assertTrue(type.find(), "Password email has no pet for seed " + seed);
            Matcher pet = Pattern.compile("(\\w+) \\(our " + type.group(1) + "\\)").matcher(photos);
            String year = null;
            for (String[] event : BunkerPuzzle.EVENTS) {
                if (!mail.contains("the year " + event[0])) continue;
                Matcher m = Pattern.compile(Pattern.quote(event[1]) + " - (\\d{4})").matcher(photos);
                if (m.find()) year = m.group(1);
            }
            helper.assertTrue(pet.find() && year != null, "Password clues missing for seed " + seed);
            boolean yearFirst = mail.indexOf("the year") < mail.indexOf("'s name");
            String guess = yearFirst ? year + pet.group(1) : pet.group(1) + year;
            helper.assertTrue(password.isCorrect(guess), "Password clues don't give the answer for seed " + seed);

            // CIPHER: the memo names the owner, which number is the key, and the direction
            BunkerPuzzle cipher = BunkerPuzzle.generate(seed, BunkerPuzzle.Kind.CIPHER);
            String memo = cipher.file("memo");
            String ownerLine = null;
            for (String line : cipher.file("directory").split("\n")) {
                String name = line.split(" ")[0];
                if (!name.isEmpty() && !line.startsWith("STAFF") && memo.contains(name)) ownerLine = line;
            }
            helper.assertTrue(ownerLine != null, "Cipher memo doesn't name anyone in the directory for seed " + seed);
            String column = null;
            for (String[] key : BunkerPuzzle.CIPHER_KEYS) if (memo.contains(key[1])) column = key[0];
            Matcher number = Pattern.compile(column + " (\\d+)").matcher(ownerLine);
            helper.assertTrue(number.find(), "Cipher key missing for seed " + seed);
            int shift = Integer.parseInt(number.group(1));
            String decoded = BunkerPuzzle.shiftLetters(cipher.file("code").trim(), memo.contains("forward") ? -shift : shift);
            helper.assertTrue(cipher.isCorrect(decoded), "Cipher code doesn't decode for seed " + seed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty_large")
    public static void rightPasswordOpensBunker(GameTestHelper helper) {
        BunkerLockBlockEntity lock = build(helper, BunkerPuzzle.Kind.PASSWORD);
        BunkerLockPeripheral peripheral = lock.peripheral();
        String answer = lock.puzzle().answer();
        var delay = com.pantzer101.fuoadditions.ServerConfig.WRONG_ANSWER_SECONDS;
        int configured = delay.get();
        delay.set(1); // the default 20 seconds is longer than a test may run
        try {
            peripheral.unlock(new ObjectArguments("definitely wrong"));
            helper.fail("A wrong password should be refused");
        } catch (LuaException expected) {
            // refused
        } finally {
            delay.set(configured);
        }
        helper.assertBlockPresent(FedUpOnionsAdditions.BUNKER_WALL.get(), new BlockPos(0, 1, 4));
        try {
            peripheral.unlock(new ObjectArguments(answer));
            helper.fail("Right after a wrong answer the lock should refuse even the right one");
        } catch (LuaException expected) {
            // still resetting
        }

        helper.runAfterDelay(25, () -> { // after the 1 second wrong-answer delay
            try {
                peripheral.unlock(new ObjectArguments(answer.toUpperCase()));
            } catch (LuaException e) {
                helper.fail("The right password was refused: " + e.getMessage());
            }
            helper.assertBlockPresent(FedUpOnionsAdditions.BUNKER_LOCK.get(), LOCK); // opens after a short pause
        });
        helper.runAfterDelay(25 + AFTER_OPENING, () -> {
            // The lock and computer are gone, leaving a doorway; the walls stay but can now be mined
            helper.assertBlockPresent(Blocks.AIR, LOCK);
            helper.assertBlockPresent(Blocks.AIR, COMPUTER);
            for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(0, 0, 3), new BlockPos(4, 3, 7))) {
                BlockState state = helper.getBlockState(pos.immutable());
                if (state.is(FedUpOnionsAdditions.BUNKER_WALL.get())) {
                    helper.assertFalse(state.getValue(BunkerWallBlock.SEALED), "Wall at " + pos + " should be unsealed");
                }
            }
            helper.assertBlockPresent(FedUpOnionsAdditions.BUNKER_WALL.get(), new BlockPos(0, 1, 4));
            helper.assertTrue(miningSpeed(helper, new BlockPos(0, 1, 4)) > 0, "Unsealed walls should be mineable");
            boolean lockDropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(LOCK)).inflate(3))
                    .stream().anyMatch(item -> item.getItem().is(FedUpOnionsAdditions.BUNKER_LOCK_ITEM.get()));
            helper.assertFalse(lockDropped, "The Bunker Lock shouldn't drop");
            helper.assertBlockPresent(Blocks.BARREL, new BlockPos(1, 1, 6));
            boolean computerDropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(COMPUTER)).inflate(3))
                    .stream().anyMatch(item -> BuiltInRegistries.ITEM.getKey(item.getItem().getItem()).getNamespace().equals("computercraft"));
            helper.assertTrue(computerDropped, "The computer should drop as an item");
            // Opening woke the guards inside
            var guards = helper.getLevel().getEntitiesOfClass(BunkerGuard.class,
                    new AABB(helper.absolutePos(new BlockPos(1, 1, 4))).minmax(new AABB(helper.absolutePos(new BlockPos(3, 2, 6)))));
            helper.assertTrue(guards.size() >= BunkerGuard.MIN_GUARDS && guards.size() <= BunkerGuard.MAX_GUARDS,
                    "Expected 2-3 guards inside, found " + guards.size());
            helper.assertTrue(guards.stream().allMatch(guard -> guard.isPersistenceRequired()), "Woken guards shouldn't despawn");
            guards.forEach(guard -> guard.discard());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void guardDropsSeaMetal(GameTestHelper helper) {
        var level = helper.getLevel();
        var table = level.getServer().reloadableRegistries().getLootTable(FedUpOnionsAdditions.BUNKER_GUARD.get().getDefaultLootTable());
        BunkerGuard guard = helper.spawn(FedUpOnionsAdditions.BUNKER_GUARD.get(), new BlockPos(1, 1, 1));
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, guard)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, guard.position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, level.damageSources().generic())
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        int nuggets = 0;
        for (int i = 0; i < 20; i++) {
            for (var stack : table.getRandomItems(params)) {
                if (stack.is(FedUpOnionsAdditions.SEA_METAL_NUGGET.get())) nuggets += stack.getCount();
            }
        }
        helper.assertTrue(nuggets >= 40, "Each guard should drop at least 2 Sea Metal Nuggets, got " + nuggets + " over 20 kills");
        helper.assertTrue(guard.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH) == 50, "Guards should be tanky");
        guard.discard();
        helper.succeed();
    }

    @GameTest(template = "empty_large")
    public static void sealedComputerIsUnbreakable(GameTestHelper helper) {
        build(helper, BunkerPuzzle.Kind.PASSWORD);
        BlockPos computer = helper.absolutePos(COMPUTER);
        helper.assertTrue(BunkerProtection.isProtected(helper.getLevel(), computer), "The bunker's computer should be protected");

        Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
        var event = new BlockEvent.BreakEvent(helper.getLevel(), computer, helper.getLevel().getBlockState(computer), survival);
        helper.assertTrue(NeoForge.EVENT_BUS.post(event).isCanceled(), "Players shouldn't be able to mine it");

        // Explosions skip it
        helper.getLevel().explode(null, computer.getX() + 0.5, computer.getY() + 0.5, computer.getZ() - 1.5, 4.0f, Level.ExplosionInteraction.TNT);
        helper.assertTrue(BunkerProtection.isComputer(helper.getBlockState(COMPUTER)), "TNT shouldn't break it");
        helper.assertBlockPresent(FedUpOnionsAdditions.BUNKER_LOCK.get(), LOCK);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void computerSeesTheClueFolder(GameTestHelper helper) {
        BunkerMount mount = new BunkerMount(BunkerPuzzle.generate(5, BunkerPuzzle.Kind.PASSWORD).files());
        List<String> root = new ArrayList<>();
        List<String> mail = new ArrayList<>();
        try {
            mount.list("", root);
            mount.list("mail", mail);
            helper.assertTrue(mount.getSize("readme.txt") > 0, "readme.txt should have text");
        } catch (Exception e) {
            helper.fail(e.toString());
        }
        helper.assertTrue(root.containsAll(List.of("readme.txt", "mail", "notes")), "Root has " + root);
        helper.assertTrue(!mail.isEmpty(), "mail has " + mail);
        helper.assertTrue(mount.isDirectory("mail") && !mount.isDirectory("readme.txt"), "Folders and files should be told apart");
        helper.succeed();
    }

    /** Decoy files must never hold a working answer, and every bunker gets some filler. */
    @GameTest(template = "empty")
    public static void redHerringsNeverOpenTheVault(GameTestHelper helper) {
        for (long seed = 1; seed <= 200; seed++) {
            BunkerPuzzle password = BunkerPuzzle.generate(seed, BunkerPuzzle.Kind.PASSWORD);
            for (String line : password.file("old_passwords").split("\n")) {
                helper.assertFalse(line.startsWith("- ") && password.isCorrect(line.substring(2)), "An old password works for seed " + seed);
            }
            BunkerPuzzle cipher = BunkerPuzzle.generate(seed, BunkerPuzzle.Kind.CIPHER);
            helper.assertFalse(BunkerPuzzle.decodesTo(cipher.file("old_code").trim(), cipher.answer()),
                    "old_code.enc decodes to the answer for seed " + seed);
            helper.assertTrue(password.files().size() >= 10 && cipher.files().size() >= 10, "Filler files missing for seed " + seed);
        }
        helper.succeed();
    }

    /** Clue files get random names, so knowing one bunker doesn't tell you which files matter in the next. */
    @GameTest(template = "empty")
    public static void clueFileNamesVary(GameTestHelper helper) {
        java.util.Set<String> photos = new java.util.HashSet<>(), codes = new java.util.HashSet<>();
        for (long seed = 1; seed <= 50; seed++) {
            photos.add(BunkerPuzzle.generate(seed, BunkerPuzzle.Kind.PASSWORD).pathOf("photos"));
            codes.add(BunkerPuzzle.generate(seed, BunkerPuzzle.Kind.CIPHER).pathOf("code"));
        }
        helper.assertTrue(photos.size() > 2 && codes.size() > 2, "Names should vary: " + photos + " " + codes);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fileBrowserShipsWithTheMod(GameTestHelper helper) {
        String browser = BunkerPuzzle.BROWSER;
        helper.assertTrue(browser.contains("VAULT-OS") && browser.contains("lock.unlock"), "vault.lua should be the file browser");
        helper.succeed();
    }
}
