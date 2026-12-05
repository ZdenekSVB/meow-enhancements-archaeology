package dev.meow.archaeology.artifact;

import com.mojang.serialization.Codec;
import dev.meow.archaeology.MeowArchaeology;
import dev.meow.archaeology.mixin.MobAccessor;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;

/** Summoned helpers (Drowned Crown). They fight monsters, never players, and vanish when their time is up. */
public final class ArtifactAllies {
    /** Game time at which the ally disappears. Persistent, so allies saved in a chunk also vanish after a restart. */
    public static final AttachmentType<Long> ALLY_UNTIL = AttachmentRegistry.create(MeowArchaeology.id("ally_until"),
        builder -> builder.persistent(Codec.LONG));
    private static final Set<Mob> LIVE = Collections.newSetFromMap(new WeakHashMap<>());

    private ArtifactAllies() {
    }

    public static void initialize() {
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (entity instanceof Mob mob && mob.hasAttached(ALLY_UNTIL)) {
                if (expired(mob, level)) mob.discard();
                else befriend(mob, mob.getAttached(ALLY_UNTIL));
            }
        });
        ServerTickEvents.END_LEVEL_TICK.register(level -> {
            if (level.getGameTime() % 20 != 0 || LIVE.isEmpty()) return;
            LIVE.removeIf(mob -> {
                if (mob.isRemoved()) return true;
                if (mob.level() != level) return false;
                if (!expired(mob, level)) return false;
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE_POP, mob.getX(), mob.getY() + 1, mob.getZ(), 20, 0.3, 0.6, 0.3, 0.05);
                mob.discard();
                return true;
            });
        });
    }

    public static boolean isAlly(LivingEntity entity) {
        return entity.hasAttached(ALLY_UNTIL);
    }

    private static boolean expired(Mob mob, ServerLevel level) {
        Long until = mob.getAttached(ALLY_UNTIL);
        return until == null || level.getGameTime() >= until;
    }

    /** Turns a freshly spawned mob into an ally until {@code until} (game time). */
    public static void befriend(Mob mob, long until) {
        mob.setAttached(ALLY_UNTIL, until);
        var targets = ((MobAccessor) mob).meow_archaeology$targetSelector();
        targets.removeAllGoals(goal -> true);
        if (mob instanceof PathfinderMob pathfinder) targets.addGoal(1, new HurtByTargetGoal(pathfinder, Player.class));
        targets.addGoal(2, new NearestAttackableTargetGoal<>(mob, Monster.class, 5, true, false,
            (target, level) -> !isAlly(target) && !(target instanceof Creeper)));
        LIVE.add(mob);
    }
}
