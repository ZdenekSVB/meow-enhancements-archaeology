package dev.meow.archaeology.artifact;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.BubbleColumnUpParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.hurtingprojectile.WitherSkull;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What each artifact does when used. Every method runs on the server and says whether the ability fired. */
public final class ArtifactAbilities {
    /** Players protected from fall damage after a scarab dash, until this game time. */
    private static final Map<UUID, Long> DASHING = new ConcurrentHashMap<>();

    private ArtifactAbilities() {
    }

    public static void initialize() {
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            if (!source.is(DamageTypeTags.IS_FALL)) return true;
            Long until = DASHING.get(entity.getUUID());
            if (until == null) return true;
            DASHING.remove(entity.getUUID());
            return entity.level().getGameTime() > until;
        });
        ArtifactAllies.initialize();
    }

    public static boolean activate(Artifact artifact, ServerLevel level, ServerPlayer player) {
        return switch (artifact) {
            case SCARAB_AMULET -> dash(level, player);
            case SUN_DISK -> sunFlare(level, player);
            case TIDE_SHELL -> wave(level, player);
            case DROWNED_CROWN -> summonDrowned(level, player);
            case PILGRIM_LANTERN -> flare(level, player);
            case ANCESTOR_CHRONICLE -> recall(player);
            case WITHERED_BONE -> witherSkull(level, player);
            case NETHER_HEART -> fireRing(level, player);
            case SHULKER_PEARL -> levitate(level, player);
            case VOID_EYE -> blink(level, player);
        };
    }

    private static boolean dash(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = Vec3.directionFromRotation(0, player.getYRot());
        Vec3 push = flat.normalize().scale(1.6);
        player.setDeltaMovement(push.x, 0.35, push.z);
        player.syncVelocity = true;
        player.resetFallDistance();
        DASHING.put(player.getUUID(), level.getGameTime() + 80);
        effects(level, player, ParticleTypes.CLOUD, 12, SoundEvents.BREEZE_JUMP);
        return true;
    }

    private static boolean sunFlare(ServerLevel level, ServerPlayer player) {
        for (LivingEntity undead : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8),
            e -> e != player && e.isAlive() && e.is(EntityTypeTags.UNDEAD) && !ArtifactAllies.isAlly(e))) {
            undead.igniteForSeconds(8);
            undead.hurtServer(level, level.damageSources().indirectMagic(player, player), 4);
        }
        player.heal(8);
        ring(level, player, ParticleTypes.END_ROD, 8);
        effects(level, player, ParticleTypes.END_ROD, 40, SoundEvents.BEACON_ACTIVATE);
        return true;
    }

    private static boolean wave(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        for (Mob mob : inFront(level, player, 7)) {
            Vec3 away = mob.position().subtract(player.position()).normalize().scale(1.4);
            mob.setDeltaMovement(away.x, 0.45, away.z);
            mob.syncVelocity = true;
        }
        player.clearFire();
        for (int i = 1; i <= 6; i++) {
            Vec3 at = player.getEyePosition().add(look.scale(i));
            level.sendParticles(ParticleTypes.SPLASH, at.x, at.y - 0.5, at.z, 20, 0.6, 0.4, 0.6, 0.2);
        }
        effects(level, player, ParticleTypes.BUBBLE, 10, SoundEvents.PLAYER_SPLASH_HIGH_SPEED);
        return true;
    }

    private static boolean summonDrowned(ServerLevel level, ServerPlayer player) {
        long until = level.getGameTime() + 30 * 20;
        int spawned = 0;
        for (int i = 0; i < 2; i++) {
            var drowned = EntityTypes.DROWNED.create(level, EntitySpawnReason.MOB_SUMMONED);
            if (drowned == null) continue;
            double angle = player.getYRot() * Math.PI / 180 + (i == 0 ? Math.PI / 2 : -Math.PI / 2);
            drowned.snapTo(player.getX() - Math.sin(angle) * 1.5, player.getY(), player.getZ() + Math.cos(angle) * 1.5, player.getYRot(), 0);
            drowned.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
            drowned.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.TURTLE_HELMET));
            for (EquipmentSlot slot : EquipmentSlot.values()) drowned.setDropChance(slot, 0);
            drowned.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30 * 20 + 40, 0, false, false));
            ArtifactAllies.befriend(drowned, until);
            level.addFreshEntity(drowned);
            level.sendParticles(new BubbleColumnUpParticleOptions(0.5f), drowned.getX(), drowned.getY() + 0.5, drowned.getZ(), 30, 0.3, 0.6, 0.3, 0.1);
            spawned++;
        }
        if (spawned > 0) effects(level, player, ParticleTypes.NAUTILUS, 20, SoundEvents.CONDUIT_ACTIVATE);
        return spawned > 0;
    }

    private static boolean flare(ServerLevel level, ServerPlayer player) {
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(24),
            e -> e != player && e.isAlive())) {
            entity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 10 * 20, 0, false, false), player);
        }
        effects(level, player, ParticleTypes.FIREWORK, 30, SoundEvents.AMETHYST_BLOCK_CHIME);
        return true;
    }

    private static boolean recall(ServerPlayer player) {
        var target = player.findRespawnPositionAndUseSpawnBlock(false, TeleportTransition.DO_NOTHING);
        player.level().playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.8f);
        var moved = player.teleport(target);
        if (moved != null) {
            moved.resetFallDistance();
            moved.level().playSound(null, moved.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1.2f);
        }
        return moved != null;
    }

    private static boolean witherSkull(ServerLevel level, ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        var skull = new WitherSkull(level, player, look);
        Vec3 from = player.getEyePosition().add(look);
        skull.setPos(from.x, from.y - 0.1, from.z);
        skull.setOwner(player);
        level.addFreshEntity(skull);
        level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.7f, 1.2f);
        return true;
    }

    private static boolean fireRing(ServerLevel level, ServerPlayer player) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(6), e -> e.isAlive() && !ArtifactAllies.isAlly(e))) {
            mob.igniteForSeconds(6);
            mob.hurtServer(level, level.damageSources().indirectMagic(player, player), 4);
        }
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 30 * 20, 0));
        ring(level, player, ParticleTypes.FLAME, 6);
        effects(level, player, ParticleTypes.LAVA, 8, SoundEvents.BLAZE_SHOOT.value());
        return true;
    }

    private static boolean levitate(ServerLevel level, ServerPlayer player) {
        var targets = inFront(level, player, 8);
        for (Mob mob : targets) mob.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 3 * 20, 1), player);
        effects(level, player, ParticleTypes.END_ROD, 16, SoundEvents.SHULKER_SHOOT);
        return true;
    }

    private static boolean blink(ServerLevel level, ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        var hit = level.clip(new ClipContext(eye, eye.add(look.scale(16)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double reach = hit.getType() == HitResult.Type.MISS ? 16 : hit.getLocation().distanceTo(eye) - 1;
        Vec3 from = player.position();
        for (double distance = Math.min(16, reach); distance >= 3; distance -= 1) {
            Vec3 to = eye.add(look.scale(distance));
            if (player.randomTeleport(to.x, to.y - player.getEyeHeight(), to.z, true, BlockTags.CONSUMABLE_DOES_NOT_TELEPORT_TO)) {
                player.resetFallDistance();
                level.playSound(null, from.x, from.y, from.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1, 1);
                return true;
            }
        }
        return false;
    }

    /** Mobs (never players) within {@code range} in a cone in front of the player. */
    private static java.util.List<Mob> inFront(ServerLevel level, ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        return level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range), mob -> {
            if (!mob.isAlive() || ArtifactAllies.isAlly(mob)) return false;
            Vec3 to = mob.getBoundingBox().getCenter().subtract(eye);
            return to.length() <= range && to.normalize().dot(look) > 0.5;
        });
    }

    private static void ring(ServerLevel level, ServerPlayer player, ParticleOptions particle, double radius) {
        for (int i = 0; i < 48; i++) {
            double angle = i * Math.PI * 2 / 48;
            level.sendParticles(particle, player.getX() + Math.cos(angle) * radius, player.getY() + 0.3,
                player.getZ() + Math.sin(angle) * radius, 1, 0, 0.1, 0, 0.01);
        }
    }

    private static void effects(ServerLevel level, ServerPlayer player, ParticleOptions particle, int count, SoundEvent sound) {
        level.sendParticles(particle, player.getX(), player.getY() + 1, player.getZ(), count, 0.4, 0.5, 0.4, 0.05);
        level.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1, 1);
    }
}
