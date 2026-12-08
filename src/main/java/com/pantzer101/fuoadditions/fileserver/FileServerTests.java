package com.pantzer101.fuoadditions.fileserver;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.Set;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import dan200.computercraft.api.filesystem.WritableMount;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Game tests for the File Server. Run with: gradlew runGameTestServer */
@GameTestHolder(FedUpOnionsAdditions.MODID)
@PrefixGameTestTemplate(false)
public class FileServerTests {
    private static final BlockPos POS = new BlockPos(1, 1, 1);

    /** Places both halves of a server, bottom at pos. */
    private static FileServerBlockEntity place(GameTestHelper helper, BlockPos pos) {
        BlockState lower = FedUpOnionsAdditions.FILE_SERVER.get().defaultBlockState();
        helper.setBlock(pos, lower);
        helper.setBlock(pos.above(), lower.setValue(FileServerBlock.HALF, DoubleBlockHalf.UPPER));
        return (FileServerBlockEntity) helper.getBlockEntity(pos);
    }

    private static List<ItemEntity> droppedServers(GameTestHelper helper, BlockPos pos) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(3),
                e -> e.getItem().is(FedUpOnionsAdditions.FILE_SERVER_ITEM.get()));
    }

    @GameTest(template = "empty")
    public static void breakingTopHalfDropsOneServer(GameTestHelper helper) {
        FileServerBlockEntity server = place(helper, POS);
        server.insertDrive();

        // Survival: break the top half; the bottom half goes too and drops the server with its data
        helper.getLevel().destroyBlock(helper.absolutePos(POS.above()), true);
        helper.assertBlockNotPresent(FedUpOnionsAdditions.FILE_SERVER.get(), POS);
        List<ItemEntity> drops = droppedServers(helper, POS);
        helper.assertTrue(drops.size() == 1, "Expected exactly one dropped server, got " + drops.size());
        helper.assertTrue(Integer.valueOf(1).equals(drops.get(0).getItem().get(FedUpOnionsAdditions.FILE_SERVER_DRIVES.get())),
                "The dropped server lost its drive");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeTopHalfBreakDoesNotDuplicate(GameTestHelper helper) {
        FileServerBlockEntity server = place(helper, POS);
        server.insertDrive();
        var creative = helper.makeMockPlayer(GameType.CREATIVE);

        BlockPos top = helper.absolutePos(POS.above());
        FedUpOnionsAdditions.FILE_SERVER.get().playerWillDestroy(helper.getLevel(), top, helper.getLevel().getBlockState(top), creative);
        helper.getLevel().destroyBlock(top, false); // creative breaks without drops
        helper.assertBlockNotPresent(FedUpOnionsAdditions.FILE_SERVER.get(), POS);
        helper.assertTrue(droppedServers(helper, POS).size() == 1, "Creative top-half break should drop exactly one server");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void topHalfIsTheSamePeripheral(GameTestHelper helper) {
        place(helper, POS);
        var bottom = helper.getLevel().getCapability(PeripheralCapability.get(), helper.absolutePos(POS), null);
        var top = helper.getLevel().getCapability(PeripheralCapability.get(), helper.absolutePos(POS.above()), null);
        helper.assertTrue(bottom != null && bottom == top, "Both halves should expose the same File Server peripheral");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void needsRoomForTopHalf(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.STONE); // the floor we click on, so the server goes at POS
        helper.setBlock(POS.above(), Blocks.STONE); // in the way of the top half
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack stack = new ItemStack(FedUpOnionsAdditions.FILE_SERVER_ITEM.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack);
        BlockPos floor = helper.absolutePos(POS.below());
        var context = new net.minecraft.world.item.context.BlockPlaceContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, stack,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor), net.minecraft.core.Direction.UP, floor, false));
        helper.assertTrue(FedUpOnionsAdditions.FILE_SERVER.get().getStateForPlacement(context) == null,
                "The server could be placed with a block in the way of its top half");
        helper.succeed();
    }

    private static void write(WritableMount mount, String path, byte[] data) throws IOException {
        try (SeekableByteChannel channel = mount.openFile(path,
                Set.of(StandardOpenOption.WRITE, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING))) {
            channel.write(ByteBuffer.wrap(data));
        }
    }

    private static String read(WritableMount mount, String path) throws IOException {
        try (SeekableByteChannel channel = mount.openForRead(path)) {
            ByteBuffer buffer = ByteBuffer.allocate((int) channel.size());
            channel.read(buffer);
            return new String(buffer.array(), StandardCharsets.UTF_8);
        }
    }

    @GameTest(template = "empty")
    public static void drivesAddSpace(GameTestHelper helper) {
        FileServerBlockEntity server = place(helper, POS);
        helper.assertTrue(server.getCapacity() == 0 && server.mount() == null, "A server with no drives should have no folder");

        server.insertDrive();
        server.insertDrive();
        helper.assertTrue(server.getCapacity() == 2_000_000, "Two drives should give 2 MB, got " + server.getCapacity());
        helper.assertTrue(server.getFreeSpace() == 2_000_000, "An empty server should be all free space");
        helper.assertBlockProperty(POS, FileServerBlock.DRIVES, 2);
        helper.assertBlockProperty(POS.above(), FileServerBlock.DRIVES, 2); // the top half's lights follow along

        server.insertDrive();
        server.insertDrive();
        helper.assertFalse(server.insertDrive(), "A fifth drive fit into a 4-bay server");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void driveRemovalWaitsUntilFilesFit(GameTestHelper helper) {
        FileServerBlockEntity server = place(helper, POS);
        server.insertDrive();
        server.insertDrive();
        try {
            write(server.mount(), "big.dat", new byte[1_500_000]);
        } catch (IOException e) {
            helper.fail("Couldn't write a test file: " + e.getMessage());
        }

        helper.assertTrue(server.bytesBlockingRemoval() >= 500_000, "1.5 MB of files should block shrinking to 1 MB");
        helper.assertFalse(server.removeDrive(), "A drive came out even though the files wouldn't fit");
        helper.assertTrue(server.getDriveCount() == 2, "Drive count changed after a blocked removal");

        try {
            server.mount().delete("big.dat");
        } catch (IOException e) {
            helper.fail("Couldn't delete the test file: " + e.getMessage());
        }
        helper.assertTrue(server.removeDrive(), "A drive couldn't be removed after deleting the files");
        helper.assertTrue(server.getCapacity() == 1_000_000, "Removing a drive should leave 1 MB");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenServerKeepsItsFiles(GameTestHelper helper) {
        FileServerBlockEntity server = place(helper, POS);
        server.insertDrive();
        helper.assertTrue(server.setFolderName("programs"), "A valid name was rejected");
        try {
            write(server.mount(), "hello.lua", "print('hi')".getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            helper.fail("Couldn't write a test file: " + e.getMessage());
        }

        // Break it: the loot table copies the server's data onto the dropped item
        BlockPos abs = helper.absolutePos(POS);
        List<ItemStack> drops = Block.getDrops(helper.getLevel().getBlockState(abs), helper.getLevel(), abs, server);
        helper.assertTrue(drops.size() == 1 && drops.get(0).is(FedUpOnionsAdditions.FILE_SERVER_ITEM.get()), "Expected one File Server item, got " + drops);
        ItemStack item = drops.get(0);
        helper.setBlock(POS, net.minecraft.world.level.block.Blocks.AIR);

        // Place it again somewhere else
        FileServerBlockEntity placed = place(helper, POS.east());
        placed.applyComponentsFromItemStack(item);
        helper.assertTrue(placed.getDriveCount() == 1, "The drive didn't come back");
        helper.assertTrue("programs".equals(placed.getFolderName()), "The folder name didn't come back");
        try {
            helper.assertTrue("print('hi')".equals(read(placed.mount(), "hello.lua")), "The file didn't come back");
        } catch (IOException e) {
            helper.fail("Couldn't read the file after re-placing: " + e.getMessage());
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeBreakDropsServerWithData(GameTestHelper helper) {
        var creative = helper.makeMockPlayer(GameType.CREATIVE);

        // An empty server drops nothing in creative, like CC computers
        place(helper, POS);
        BlockPos emptyAbs = helper.absolutePos(POS);
        FedUpOnionsAdditions.FILE_SERVER.get().playerWillDestroy(helper.getLevel(), emptyAbs, helper.getLevel().getBlockState(emptyAbs), creative);
        helper.assertItemEntityNotPresent(FedUpOnionsAdditions.FILE_SERVER_ITEM.get(), POS, 2);

        // A server with a drive drops itself, carrying its data
        BlockPos usedPos = POS.east();
        FileServerBlockEntity used = place(helper, usedPos);
        used.insertDrive();
        used.setFolderName("games");
        BlockPos usedAbs = helper.absolutePos(usedPos);
        FedUpOnionsAdditions.FILE_SERVER.get().playerWillDestroy(helper.getLevel(), usedAbs, helper.getLevel().getBlockState(usedAbs), creative);

        List<ItemEntity> drops = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(usedAbs).inflate(2));
        helper.assertTrue(drops.size() == 1, "Expected exactly one dropped server, got " + drops.size());
        ItemStack stack = drops.get(0).getItem();
        helper.assertTrue(Integer.valueOf(1).equals(stack.get(FedUpOnionsAdditions.FILE_SERVER_DRIVES.get())), "The drop lost its drive");
        helper.assertTrue("games".equals(stack.get(FedUpOnionsAdditions.FILE_SERVER_NAME.get())), "The drop lost its name");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void folderNamesAreChecked(GameTestHelper helper) {
        FileServerBlockEntity server = place(helper, POS);
        helper.assertFalse(server.setFolderName("Bad Name"), "Accepted a name with a space and capitals");
        helper.assertFalse(server.setFolderName(""), "Accepted an empty name");
        helper.assertFalse(server.setFolderName("a".repeat(25)), "Accepted a 25-character name");
        helper.assertTrue(server.setFolderName("logs_2"), "Rejected a valid name");
        helper.succeed();
    }
}
