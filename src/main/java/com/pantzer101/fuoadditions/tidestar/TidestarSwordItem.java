package com.pantzer101.fuoadditions.tidestar;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.joml.Vector3f;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * The Tidestar Sword's special ability, the Tidal Wave: right-click and a wave bursts out around you,
 * hurting nearby mobs and throwing them back. It recharges like the Starfall Bow's Star Shower.
 */
public class TidestarSwordItem extends SwordItem {
    public static final double RADIUS = 5.0;
    public static final float DAMAGE = 8.0f;
    public static final int COOLDOWN_TICKS = 10 * 20;
    /** Extra shove on top of a normal hit (vanilla hits use 0.4); was a full launch before. */
    public static final double KNOCKBACK = 0.5;

    public TidestarSwordItem(Tier tier, Properties properties) {
        super(tier, properties);
    }

    public static int cooldown(ItemStack stack) {
        return stack.getOrDefault(FedUpOnionsAdditions.TIDAL_WAVE_COOLDOWN.get(), 0);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (cooldown(stack) > 0) return InteractionResultHolder.pass(stack);
        if (level instanceof ServerLevel server) {
            wave(server, player);
            stack.set(FedUpOnionsAdditions.TIDAL_WAVE_COOLDOWN.get(), COOLDOWN_TICKS);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    /** Waves still rolling outward; each lives about half a second. */
    private static final List<Wave> ACTIVE = new ArrayList<>();
    private static final float SPEED = 0.6f; // blocks the crest moves per tick
    private static final DustParticleOptions FOAM = new DustParticleOptions(new Vector3f(0.85f, 1.0f, 1.0f), 1.4f);
    private static final DustParticleOptions CREST = new DustParticleOptions(new Vector3f(0.35f, 0.9f, 1.0f), 1.6f);
    private static final DustParticleOptions DEEP = new DustParticleOptions(new Vector3f(0.05f, 0.45f, 0.75f), 1.8f);

    private static final class Wave {
        final ServerLevel level;
        final Player player;
        final Vec3 center;
        final Set<Integer> hit = new HashSet<>();
        int age;

        Wave(ServerLevel level, Player player) {
            this.level = level;
            this.player = player;
            this.center = player.position();
        }
    }

    /** Starts a Tidal Wave: a burst at your feet, then a ring of water rolls outward, hitting mobs as it reaches them. */
    static void wave(ServerLevel level, Player player) {
        Wave wave = new Wave(level, player);
        Vec3 c = wave.center;
        // The burst: a fountain, a flash and a swirl of glowing sparks
        level.sendParticles(ParticleTypes.FLASH, c.x, c.y + 1.0, c.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 0.5, c.z, 120, 0.6, 0.8, 0.6, 0.6);
        level.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y + 1.0, c.z, 40, 0.5, 0.8, 0.5, 0.1);
        level.sendParticles(ParticleTypes.GLOW, c.x, c.y + 1.0, c.z, 30, 0.6, 0.9, 0.6, 0.15);
        level.sendParticles(ParticleTypes.NAUTILUS, c.x, c.y + 2.2, c.z, 40, 0.3, 0.3, 0.3, 1.0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.0f, 0.9f);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 1.0f, 0.8f);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.CONDUIT_ACTIVATE, SoundSource.PLAYERS, 0.6f, 1.6f);
        ACTIVE.add(wave);
        tickWave(wave); // the first ring goes out right away
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (ACTIVE.isEmpty() || !(event.getLevel() instanceof ServerLevel level)) return;
        ACTIVE.removeIf(wave -> wave.level == level && !tickWave(wave));
    }

    /** Moves the crest out one step; false once it's past the edge. */
    private static boolean tickWave(Wave wave) {
        wave.age++;
        double radius = Math.min(wave.age * SPEED, RADIUS);
        ServerLevel level = wave.level;
        Vec3 c = wave.center;

        // The crest: a ring of water, deep blue at the bottom fading to white foam on top, with spray and sparkles
        int count = (int) Math.ceil(radius * 14);
        double fade = 1.0 - radius / RADIUS * 0.6; // the wave shrinks as it spreads out
        for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count;
            double cos = Math.cos(angle), sin = Math.sin(angle);
            double x = c.x + cos * radius, z = c.z + sin * radius;
            level.sendParticles(DEEP, x, c.y + 0.2, z, 1, 0.05, 0.05, 0.05, 0);
            level.sendParticles(CREST, x - cos * 0.15, c.y + 0.2 + 0.6 * fade, z - sin * 0.15, 1, 0.05, 0.1, 0.05, 0);
            level.sendParticles(FOAM, x - cos * 0.3, c.y + 0.2 + 1.1 * fade, z - sin * 0.3, 1, 0.08, 0.05, 0.08, 0);
            level.sendParticles(ParticleTypes.SPLASH, x, c.y + 0.4, z, 3, 0.15, 0.2, 0.15, 0.25);
            if (i % 3 == 0) level.sendParticles(ParticleTypes.GLOW, x, c.y + 0.5 + 0.6 * fade, z, 1, 0.1, 0.2, 0.1, 0.02);
            if (i % 4 == 0) level.sendParticles(ParticleTypes.BUBBLE_POP, x, c.y + 0.8 * fade, z, 1, 0.1, 0.1, 0.1, 0.05);
        }
        if (wave.age % 2 == 0) {
            level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.5f, 1.2f + wave.age * 0.05f);
        }

        // Hit everything the crest has reached
        Player player = wave.player;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(radius + 1, 3, radius + 1),
                target -> !wave.hit.contains(target.getId()) && canHit(player, target)
                        && horizontalDistance(c, target.position()) <= radius + target.getBbWidth() / 2 && Math.abs(target.getY() - c.y) <= 3)) {
            wave.hit.add(target.getId());
            target.hurt(level.damageSources().playerAttack(player), DAMAGE);
            // A gentle shove on top of the normal hit knockback, enough for breathing room but not a launch
            target.knockback(KNOCKBACK, c.x - target.getX(), c.z - target.getZ());
            target.hurtMarked = true; // send the new velocity to players
            level.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY(0.5), target.getZ(), 40, target.getBbWidth() / 2, target.getBbHeight() / 3, target.getBbWidth() / 2, 0.4);
            level.sendParticles(ParticleTypes.GLOW, target.getX(), target.getY(0.6), target.getZ(), 8, target.getBbWidth() / 2, target.getBbHeight() / 3, target.getBbWidth() / 2, 0.1);
            level.sendParticles(CREST, target.getX(), target.getY(0.5), target.getZ(), 12, target.getBbWidth() / 2, target.getBbHeight() / 3, target.getBbWidth() / 2, 0);
        }
        return radius < RADIUS;
    }

    private static double horizontalDistance(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private static boolean canHit(Player player, LivingEntity target) {
        if (!target.isAlive() || target == player || target instanceof Player || target instanceof ArmorStand) return false;
        if (target.isAlliedTo(player)) return false;
        return !(target instanceof OwnableEntity pet && player.getUUID().equals(pet.getOwnerUUID()));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        int cooldown = cooldown(stack);
        if (level.isClientSide || cooldown <= 0 || level.getGameTime() % 5 != 0) return;
        cooldown = Math.max(0, cooldown - 5);
        if (cooldown > 0) {
            stack.set(FedUpOnionsAdditions.TIDAL_WAVE_COOLDOWN.get(), cooldown); // shown by StarfallClient's HUD line
            return;
        }
        stack.remove(FedUpOnionsAdditions.TIDAL_WAVE_COOLDOWN.get());
        if (entity instanceof Player player) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
            player.displayClientMessage(readyMessage(), true);
        }
    }

    /** "✦ Tidal Wave ✦ Ready!": when the recharge ends, and when you switch to a charged sword. */
    public static Component readyMessage() {
        return Component.translatable("item.fuoadditions.tidestar_sword.wave").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" "))
                .append(Component.translatable("message.fuoadditions.starfall_ready").withStyle(ChatFormatting.WHITE));
    }

    /** "✦ Tidal Wave ✦ ■■■■■■□□□□ 4s", drawn above the hotbar while the sword is held and recharging. */
    public static Component rechargeMessage(int cooldown) {
        int segments = 10;
        int total = Math.max(cooldown, COOLDOWN_TICKS);
        int filled = Math.round(segments * (1.0f - (float) cooldown / total));
        return Component.translatable("item.fuoadditions.tidestar_sword.wave").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" " + "■".repeat(filled)).withStyle(ChatFormatting.AQUA))
                .append(Component.literal("■".repeat(segments - filled)).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" " + (cooldown + 19) / 20 + "s").withStyle(ChatFormatting.GRAY));
    }

    /** The recharge counting down shouldn't make the sword bob in your hand every few ticks. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.fuoadditions.starfall_bow.full_draw").withStyle(ChatFormatting.GRAY)
                .append(Component.translatable("item.fuoadditions.tidestar_sword.wave").withStyle(ChatFormatting.GOLD)));
    }
}
