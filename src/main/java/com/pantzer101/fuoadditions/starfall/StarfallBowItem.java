package com.pantzer101.fuoadditions.starfall;

import java.util.List;

import com.pantzer101.fuoadditions.FedUpOnionsAdditions;
import com.pantzer101.fuoadditions.ServerConfig;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Starfall Bow: an endgame bow that fires arrows of starlight (no ammo needed).
 * A full-power shot calls down a star shower where it lands, then needs 10 seconds to recharge.
 *
 * <p>Visuals: a ring of sparkles closes in around the player while drawing, sparkles stream into the
 * arrow tip, and a burst plus a chime marks full charge. The recharge shows above the hotbar while it's held.
 */
public class StarfallBowItem extends BowItem {
    // Star Shower recharge time and arrow damage are in ServerConfig
    private static final float ARROW_SPEED = 4.0f;   // vanilla bow: 3.0

    public StarfallBowItem(Properties properties) {
        super(properties);
    }

    // ------------------------------------------------------------------ shooting

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        InteractionResultHolder<ItemStack> event = EventHooks.onArrowNock(stack, level, player, hand, true);
        if (event != null) return event;
        player.startUsingItem(hand); // no arrows needed
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        if (!(shooter instanceof Player player)) return;
        int charge = EventHooks.onArrowLoose(stack, level, player, getUseDuration(stack, shooter) - timeLeft, true);
        if (charge < 0) return;
        float power = getPowerForTime(charge);
        if (power < 0.1f) return;

        if (level instanceof ServerLevel server) {
            boolean full = power >= 1.0f;
            boolean shower = full && cooldown(stack) == 0;
            StarArrow arrow = new StarArrow(level, player, stack, shower);
            arrow.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0f, power * ARROW_SPEED, 0.5f);
            arrow.setBaseDamage(ServerConfig.ARROW_DAMAGE.get());
            arrow.setCritArrow(full);
            server.addFreshEntity(arrow);
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
            if (shower) stack.set(FedUpOnionsAdditions.STARFALL_COOLDOWN.get(), ServerConfig.showerCooldownTicks());

            // Burst of light at the bow
            Vec3 muzzle = player.getEyePosition().add(player.getLookAngle().scale(1.0)).subtract(0, 0.1, 0);
            server.sendParticles(FedUpOnionsAdditions.STAR_SPARKLE.get(), muzzle.x, muzzle.y, muzzle.z,
                    full ? 16 : 6, 0.1, 0.1, 0.1, full ? 0.12 : 0.05);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
                    1.0f, 1.0f / (level.getRandom().nextFloat() * 0.4f + 1.2f) + power * 0.5f);
            server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS,
                    0.8f, 1.2f + power * 0.6f);
            if (shower) {
                server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0f, 0.7f);
            }
        }
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    // ------------------------------------------------------------------ drawing visuals

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remainingUseDuration) {
        int used = getUseDuration(stack, user) - remainingUseDuration;
        if (level.isClientSide) {
            chargeParticles(level, user, used, cooldown(stack) == 0);
        } else if (used == MAX_DRAW_DURATION) {
            // Fully drawn
            level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5f, 1.6f);
            if (cooldown(stack) == 0) {
                level.playSound(null, user.getX(), user.getY(), user.getZ(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.8f);
            }
        }
    }

    /** A ring of sparkles that closes in as the bow draws, plus sparkles streaming into the arrow tip. */
    private static void chargeParticles(Level level, LivingEntity user, int used, boolean showerReady) {
        var sparkle = FedUpOnionsAdditions.STAR_SPARKLE.get();
        var random = level.getRandom();
        float power = getPowerForTime(used);

        double radius = 1.7 - power * 0.9;
        double spin = used * 0.3;
        int points = showerReady ? 4 : 3;
        for (int i = 0; i < points; i++) {
            double angle = spin + i * Mth.TWO_PI / points;
            double y = user.getY() + 0.2 + power * 1.0 + Math.sin(used * 0.25 + i) * 0.1;
            level.addParticle(sparkle, user.getX() + Math.cos(angle) * radius, y, user.getZ() + Math.sin(angle) * radius, 0, 0.01, 0);
        }

        Vec3 tip = user.getEyePosition().add(user.getLookAngle().scale(0.9)).subtract(0, 0.15, 0);
        if (used % 2 == 0) {
            Vec3 from = tip.add((random.nextDouble() - 0.5) * 1.2, (random.nextDouble() - 0.5) * 1.2, (random.nextDouble() - 0.5) * 1.2);
            Vec3 toward = tip.subtract(from).scale(0.18);
            level.addParticle(sparkle, from.x, from.y, from.z, toward.x, toward.y, toward.z);
        }
        if (used == MAX_DRAW_DURATION) {
            // Fully drawn: a ring bursts outward
            for (int i = 0; i < 24; i++) {
                double angle = i * Mth.TWO_PI / 24;
                level.addParticle(sparkle, user.getX(), user.getY() + 1.0, user.getZ(), Math.cos(angle) * 0.3, 0.02, Math.sin(angle) * 0.3);
            }
        } else if (power >= 1.0f && used % 3 == 0) {
            level.addParticle(sparkle, tip.x, tip.y, tip.z, 0, 0.02, 0);
        }
        // Fully drawn with the shower ready: mark where it will land (only the shooter sees it)
        if (power >= 1.0f && showerReady && used % 4 == 0 && user instanceof Player player && player.isLocalPlayer()) {
            Vec3 landing = landingSpot(level, user);
            if (landing != null) {
                for (int i = 0; i < 16; i++) {
                    double angle = i * Mth.TWO_PI / 16 + used * 0.05;
                    level.addParticle(sparkle, landing.x + Math.cos(angle) * 1.2, landing.y + 0.1, landing.z + Math.sin(angle) * 1.2, 0, 0.01, 0);
                }
            }
        }
    }

    /** Where a full-power shot would land, following the star arrow's flight (its gravity and drag); null if it flies too far. */
    private static Vec3 landingSpot(Level level, LivingEntity user) {
        Vec3 pos = new Vec3(user.getX(), user.getEyeY() - 0.1, user.getZ());
        Vec3 velocity = user.getLookAngle().scale(ARROW_SPEED);
        for (int tick = 0; tick < 200; tick++) {
            Vec3 next = pos.add(velocity);
            var hit = level.clip(new net.minecraft.world.level.ClipContext(pos, next, net.minecraft.world.level.ClipContext.Block.COLLIDER,
                    net.minecraft.world.level.ClipContext.Fluid.NONE, user));
            if (hit.getType() != net.minecraft.world.phys.HitResult.Type.MISS) return hit.getLocation();
            pos = next;
            velocity = velocity.scale(0.99).subtract(0, StarArrow.GRAVITY, 0);
        }
        return null;
    }

    // ------------------------------------------------------------------ star shower recharge

    public static int cooldown(ItemStack stack) {
        return stack.getOrDefault(FedUpOnionsAdditions.STARFALL_COOLDOWN.get(), 0);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        int cooldown = cooldown(stack);
        if (level.isClientSide || cooldown <= 0 || level.getGameTime() % 5 != 0) return;
        cooldown = Math.max(0, cooldown - 5);
        if (cooldown > 0) {
            stack.set(FedUpOnionsAdditions.STARFALL_COOLDOWN.get(), cooldown); // shown by StarfallClient's HUD line
            return;
        }
        stack.remove(FedUpOnionsAdditions.STARFALL_COOLDOWN.get());
        if (entity instanceof Player player) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.2f);
            player.displayClientMessage(readyMessage(), true);
        }
    }

    /** "✦ Star Shower ✦ Ready!": when the recharge ends, and when you pick up a charged bow. */
    static Component readyMessage() {
        return Component.translatable("item.fuoadditions.starfall_bow.shower").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" "))
                .append(Component.translatable("message.fuoadditions.starfall_ready").withStyle(ChatFormatting.WHITE));
    }

    /** The recharge counting down shouldn't make the bow bob in your hand every few ticks. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !ItemStack.isSameItem(oldStack, newStack);
    }

    /** "✦ Star Shower ✦ ■■■■■■□□□□ 4s", drawn above the hotbar while the bow is held and recharging. */
    static Component rechargeMessage(int cooldown) {
        int segments = 10;
        int total = Math.max(cooldown, ServerConfig.showerCooldownTicks()); // the setting may have been lowered mid-recharge
        int filled = Math.round(segments * (1.0f - (float) cooldown / total));
        return Component.translatable("message.fuoadditions.starfall_recharging").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(" " + "■".repeat(filled)).withStyle(ChatFormatting.AQUA))
                .append(Component.literal("■".repeat(segments - filled)).withStyle(ChatFormatting.DARK_GRAY))
                .append(Component.literal(" " + (cooldown + 19) / 20 + "s").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        // Kept short; the recharge shows above the hotbar while held
        tooltip.add(Component.translatable("item.fuoadditions.starfall_bow.full_draw").withStyle(ChatFormatting.GRAY)
                .append(Component.translatable("item.fuoadditions.starfall_bow.shower").withStyle(ChatFormatting.GOLD)));
    }
}
