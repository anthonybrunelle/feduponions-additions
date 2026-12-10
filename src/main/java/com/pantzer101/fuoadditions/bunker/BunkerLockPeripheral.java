package com.pantzer101.fuoadditions.bunker;

import java.util.Map;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import dan200.computercraft.api.lua.IArguments;
import dan200.computercraft.api.lua.LuaException;
import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IComputerAccess;
import dan200.computercraft.api.peripheral.IPeripheral;
import dan200.computercraft.api.peripheral.PeripheralCapability;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Lua API for a bunker's Vault Lock. Peripheral type: "bunker_lock".
 * A computer next to the lock also gets a read-only /bunker folder with the clue files,
 * and a /startup folder with the VAULT-OS file browser, which runs on boot.
 *
 * <pre>
 * local lock = peripheral.find("bunker_lock")
 * lock.unlock("password")    -- right: the bunker opens; wrong: an error
 * </pre>
 */
public class BunkerLockPeripheral implements IPeripheral {
    private final BunkerLockBlockEntity lock;

    BunkerLockPeripheral(BunkerLockBlockEntity lock) {
        this.lock = lock;
    }

    public static void registerCapability(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(PeripheralCapability.get(), FedUpOnionsAdditions.BUNKER_LOCK_BLOCK_ENTITY.get(),
                (lock, side) -> lock.peripheral());
    }

    @Override
    public String getType() {
        return "bunker_lock";
    }

    @Override
    public void attach(IComputerAccess computer) {
        computer.mount("bunker", new BunkerMount(lock.puzzle().files()));
        // CraftOS runs every program in /startup on boot, so the file browser opens by itself
        computer.mount("startup", new BunkerMount(Map.of("vault.lua", BunkerPuzzle.BROWSER)));
        // Whoever hooked the computer up gets "Hacker Voice" (attach can run off the server thread)
        if (lock.getLevel() instanceof net.minecraft.server.level.ServerLevel server) {
            server.getServer().execute(() -> com.pantzer101.fuoadditions.ModAdvancements.awardNearby(server, lock.getBlockPos(), 8,
                    com.pantzer101.fuoadditions.ModAdvancements.BUNKER_CONNECT));
        }
    }

    @Override
    public boolean equals(IPeripheral other) {
        return other instanceof BunkerLockPeripheral o && o.lock == lock;
    }

    @Override
    public Object getTarget() {
        return lock;
    }

    @LuaFunction(mainThread = true)
    public final boolean unlock(IArguments args) throws LuaException {
        lock.tryUnlock(args.getStringCoerced(0));
        return true;
    }
}
