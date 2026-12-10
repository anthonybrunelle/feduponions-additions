package com.pantzer101.fuoadditions.fileserver;

import com.pantzer101.fuoadditions.ServerConfig;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import dan200.computercraft.api.ComputerCraftAPI;
import dan200.computercraft.api.filesystem.WritableMount;
import dan200.computercraft.api.peripheral.IComputerAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The File Server: one shared folder for every computer on its wired network.
 * Its space is the total of its Hard Drives (1 MB each, up to 4). The files live in the world save
 * under the server's ID, so the server keeps them when it's broken and placed again.
 */
public class FileServerBlockEntity extends BlockEntity {
    public static final int MAX_DRIVES = 4;
    public static final String DEFAULT_NAME = "shared";
    private static final Pattern VALID_NAME = Pattern.compile("[a-z0-9_-]{1,24}");
    private static final String SAVE_DIR = "fuoadditions_fileserver";

    // saved, and carried on the item when broken
    private int serverId = -1;
    private int drives;
    private String name = DEFAULT_NAME;

    // not saved
    private WritableMount mount;
    private final Map<IComputerAccess, String> mounts = new HashMap<>();
    private final FileServerPeripheral peripheral = new FileServerPeripheral(this);

    public FileServerBlockEntity(BlockPos pos, BlockState state) {
        super(FedUpOnionsAdditions.FILE_SERVER_BLOCK_ENTITY.get(), pos, state);
    }

    public FileServerPeripheral peripheral() {
        return peripheral;
    }

    public int getDriveCount() {
        return drives;
    }

    public String getFolderName() {
        return name;
    }

    /** True once the server has files, drives or a custom name, so breaking it in creative should keep it. */
    public boolean hasStoredData() {
        return serverId >= 0 || drives > 0 || !DEFAULT_NAME.equals(name);
    }

    public long getCapacity() {
        return drives * ServerConfig.bytesPerDrive();
    }

    /** Bytes currently used by files on the server. */
    public synchronized long getUsedSpace() {
        WritableMount m = mount();
        if (m == null) return 0;
        try {
            return Math.max(0, m.getCapacity() - m.getRemainingSpace());
        } catch (IOException e) {
            return 0;
        }
    }

    public synchronized long getFreeSpace() {
        return Math.max(0, getCapacity() - getUsedSpace());
    }

    public synchronized List<Integer> getComputerIds() {
        List<Integer> ids = new ArrayList<>();
        for (IComputerAccess computer : mounts.keySet()) ids.add(computer.getID());
        return ids;
    }

    // ------------------------------------------------------------------ drives

    /** Adds one Hard Drive. Returns false if all bays are full. */
    public boolean insertDrive() {
        if (drives >= MAX_DRIVES) return false;
        drives++;
        changed();
        return true;
    }

    /** Space the files need beyond what would be left, or 0 if a drive can be removed safely. */
    public long bytesBlockingRemoval() {
        if (drives == 0) return 0;
        return Math.max(0, getUsedSpace() - (drives - 1) * ServerConfig.bytesPerDrive());
    }

    /** Removes one Hard Drive, but only if the files still fit in the space left. */
    public boolean removeDrive() {
        if (drives == 0 || bytesBlockingRemoval() > 0) return false;
        drives--;
        changed();
        return true;
    }

    /** Renames the folder (lowercase letters, numbers, _ and -, up to 24 characters). */
    public boolean setFolderName(String newName) {
        if (newName == null || !VALID_NAME.matcher(newName).matches()) return false;
        name = newName;
        changed();
        return true;
    }

    private void changed() {
        setChanged();
        remountAll();
        if (level != null && !level.isClientSide) {
            // Both halves show the drive count: the bottom's bays and the top's lights
            for (BlockPos pos : new BlockPos[] { worldPosition, worldPosition.above() }) {
                BlockState state = level.getBlockState(pos);
                if (state.getBlock() instanceof FileServerBlock && state.getValue(FileServerBlock.DRIVES) != drives) {
                    level.setBlock(pos, state.setValue(FileServerBlock.DRIVES, drives), Block.UPDATE_ALL);
                }
            }
        }
    }

    // ------------------------------------------------------------------ the shared folder

    /** The server's folder at its current size, or null with no drives (or on the client). */
    synchronized WritableMount mount() {
        if (drives == 0 || !(level instanceof ServerLevel serverLevel)) return null;
        if (mount != null && mount.getCapacity() == getCapacity()) return mount;
        if (serverId < 0) {
            serverId = ComputerCraftAPI.createUniqueNumberedSaveDir(serverLevel.getServer(), SAVE_DIR);
            setChanged();
        }
        mount = ComputerCraftAPI.createSaveDirMount(serverLevel.getServer(), SAVE_DIR + "/" + serverId, getCapacity());
        return mount;
    }

    synchronized void attach(IComputerAccess computer) {
        mounts.put(computer, mountOn(computer));
    }

    synchronized void detach(IComputerAccess computer) {
        String path = mounts.remove(computer);
        if (path != null) computer.unmount(path);
    }

    /** After a size or name change: re-attach the folder on every connected computer. */
    private synchronized void remountAll() {
        mount = null; // rebuilt at the new size
        for (Map.Entry<IComputerAccess, String> entry : mounts.entrySet()) {
            if (entry.getValue() != null) entry.getKey().unmount(entry.getValue());
            entry.setValue(mountOn(entry.getKey()));
        }
    }

    private String mountOn(IComputerAccess computer) {
        WritableMount m = mount();
        return m == null ? null : computer.mountWritable(name, m);
    }

    // ------------------------------------------------------------------ saving + item components

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("server_id", serverId);
        tag.putInt("drives", drives);
        tag.putString("name", name);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        serverId = tag.contains("server_id") ? tag.getInt("server_id") : -1;
        drives = Math.clamp(tag.getInt("drives"), 0, MAX_DRIVES);
        name = tag.contains("name") ? tag.getString("name") : DEFAULT_NAME;
        mount = null;
    }

    /** When broken: the dropped item remembers the files, drives and name. */
    @Override
    protected void collectImplicitComponents(DataComponentMap.Builder components) {
        super.collectImplicitComponents(components);
        if (serverId >= 0) components.set(FedUpOnionsAdditions.FILE_SERVER_ID.get(), serverId);
        if (drives > 0) components.set(FedUpOnionsAdditions.FILE_SERVER_DRIVES.get(), drives);
        if (!DEFAULT_NAME.equals(name)) components.set(FedUpOnionsAdditions.FILE_SERVER_NAME.get(), name);
    }

    /** When placed from an item: pick the files, drives and name back up. */
    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        serverId = input.getOrDefault(FedUpOnionsAdditions.FILE_SERVER_ID.get(), -1);
        drives = Math.clamp(input.getOrDefault(FedUpOnionsAdditions.FILE_SERVER_DRIVES.get(), 0), 0, MAX_DRIVES);
        name = input.getOrDefault(FedUpOnionsAdditions.FILE_SERVER_NAME.get(), DEFAULT_NAME);
        mount = null;
    }

    @Override
    public void removeComponentsFromTag(CompoundTag tag) {
        super.removeComponentsFromTag(tag);
        tag.remove("server_id");
        tag.remove("drives");
        tag.remove("name");
    }
}
