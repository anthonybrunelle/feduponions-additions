package com.pantzer101.fuoadditions.fileserver;

import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Lua API for the File Server. Peripheral type: "file_server".
 * Every computer connected to it gets the shared folder, named /shared unless renamed.
 *
 * <pre>
 * local server = peripheral.find("file_server")
 * server.getName()          -- "shared"
 * server.setName("logs")    -- the folder becomes /logs on every computer
 * server.getCapacity()      -- bytes (1,000,000 per Hard Drive)
 * server.getFreeSpace()
 * server.getDriveCount()    -- 0 to 4
 * server.getComputers()     -- IDs of the computers using it
 * </pre>
 */
public class FileServerPeripheral implements IPeripheral {
    private final FileServerBlockEntity server;

    FileServerPeripheral(FileServerBlockEntity server) {
        this.server = server;
    }

    /** Both halves of the server expose the same peripheral, so computers and modems can touch either one. */
    public static void registerCapability(RegisterCapabilitiesEvent event) {
        event.registerBlock(PeripheralCapability.get(), (level, pos, state, blockEntity, side) -> {
            FileServerBlockEntity server = FileServerBlock.serverAt(level, pos, state);
            return server == null ? null : server.peripheral();
        }, FedUpOnionsAdditions.FILE_SERVER.get());
    }

    @Override
    public String getType() {
        return "file_server";
    }

    @Override
    public void attach(IComputerAccess computer) {
        server.attach(computer);
    }

    @Override
    public void detach(IComputerAccess computer) {
        server.detach(computer);
    }

    @Override
    public boolean equals(IPeripheral other) {
        return other instanceof FileServerPeripheral o && o.server == server;
    }

    @Override
    public Object getTarget() {
        return server;
    }

    @LuaFunction(mainThread = true)
    public final String getName() {
        return server.getFolderName();
    }

    @LuaFunction(mainThread = true)
    public final void setName(String name) throws LuaException {
        if (!server.setFolderName(name)) {
            throw new LuaException("Names can use lowercase letters, numbers, _ and -, up to 24 characters");
        }
    }

    @LuaFunction(mainThread = true)
    public final long getCapacity() {
        return server.getCapacity();
    }

    @LuaFunction(mainThread = true)
    public final long getFreeSpace() {
        return server.getFreeSpace();
    }

    @LuaFunction(mainThread = true)
    public final int getDriveCount() {
        return server.getDriveCount();
    }

    @LuaFunction(mainThread = true)
    public final List<Integer> getComputers() {
        return server.getComputerIds();
    }
}
