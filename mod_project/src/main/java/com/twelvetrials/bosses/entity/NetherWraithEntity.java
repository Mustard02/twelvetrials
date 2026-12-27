package com.twelvetrials.bosses.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 冥火死灵 (Nether Wraith) — 幽冥骨皇专属召唤浮空死灵小怪
 *
 * 特点：
 *   - 独立 3D GeckoLib 模型（无浮空头顶名字标签，纯净小怪体验）。
 *   - 无重力浮空游弋，定期拖曳魂火尾迹俯冲斩击，命中附加 2 秒凋零。
 *   - 拥有 28 秒限时存在，且主人死亡时同步消散。
 */
public class NetherWraithEntity extends Monster implements GeoEntity {
    private static final RawAnimation ANIM_IDLE =
            RawAnimation.begin().thenLoop("animation.nether_wraith.idle");
    private static final RawAnimation ANIM_FLY =
            RawAnimation.begin().thenLoop("animation.nether_wraith.fly");
    private static final RawAnimation ANIM_CHARGE_ATTACK =
            RawAnimation.begin().thenPlay("animation.nether_wraith.charge_attack");

    private static final EntityDataAccessor<Boolean> DATA_CHARGING =
            SynchedEntityData.defineId(NetherWraithEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    @Nullable
    private UUID ownerUuid = null;
    private int lifeTicks = 20 * 28;
    private int swoopTimer = 0;
    private int swoopCooldown = 20;
    private boolean swoopHitDone = false;
    private Vec3 swoopDir = new Vec3(0.0D, 0.0D, 1.0D);

    public NetherWraithEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
        this.xpReward = 5;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 14.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.FOLLOW_RANGE, 40.0D)
                .add(Attributes.FLYING_SPEED, 0.42D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_CHARGING, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, NetherSovereignEntity.class, NetherWraithEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public boolean isCharging() {
        return this.entityData.get(DATA_CHARGING);
    }

    private void setCharging(boolean charging) {
        this.entityData.set(DATA_CHARGING, charging);
    }

    public void setOwner(@Nullable LivingEntity owner) {
        this.ownerUuid = owner != null ? owner.getUUID() : null;
    }

    @Nullable
    public UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    public void setLimitedLife(int ticks) {
        this.lifeTicks = ticks;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        if (super.isAlliedTo(entity)) {
            return true;
        }
        return entity instanceof NetherSovereignEntity || entity instanceof NetherWraithEntity;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof NetherSovereignEntity || source.getEntity() instanceof NetherWraithEntity) {
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.VEX_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VEX_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VEX_DEATH;
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isEffectiveAi() || this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            this.setDeltaMovement(this.getDeltaMovement().scale(0.88D));
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        this.fallDistance = 0.0F;

        if (this.level().isClientSide) {
            if (this.tickCount % 4 == 0) {
                this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5D) * 0.4D,
                        this.getY() + 0.4D + this.random.nextDouble() * 0.5D,
                        this.getZ() + (this.random.nextDouble() - 0.5D) * 0.4D,
                        0.0D, 0.02D, 0.0D);
            }
            return;
        }

        // 28 秒限时寿命或主人死亡时自动消散
        this.lifeTicks--;
        if (this.lifeTicks <= 0) {
            dissipate();
            return;
        }
        if (this.ownerUuid != null && this.tickCount > 5 && this.level() instanceof ServerLevel sl) {
            Entity owner = sl.getEntity(this.ownerUuid);
            if (owner == null || !owner.isAlive()) {
                dissipate();
                return;
            }
        }

        if (this.swoopCooldown > 0) {
            this.swoopCooldown--;
        }

        LivingEntity target = this.getTarget();
        if (target != null && (!target.isAlive()
                || (target instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            target = null;
            this.setTarget(null);
        }
        if (target == null) {
            Player nearest = this.level().getNearestPlayer(this, 36.0D);
            if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                this.setTarget(nearest);
                target = nearest;
            }
        }

        if (target == null) {
            setCharging(false);
            this.swoopTimer = 0;
            this.setDeltaMovement(this.getDeltaMovement().scale(0.85D).add(0.0D, Math.sin(this.tickCount * 0.12D) * 0.015D, 0.0D));
            return;
        }

        faceTarget(target);

        // 俯冲斩击阶段
        if (this.swoopTimer > 0) {
            this.swoopTimer--;
            if (this.swoopTimer > 4) {
                this.setDeltaMovement(this.swoopDir.scale(0.58D));
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.5D, this.getZ(), 2, 0.12, 0.12, 0.12, 0.02);
                    sl.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.5D, this.getZ(), 1, 0.1, 0.1, 0.1, 0.01);
                }
                if (!this.swoopHitDone && this.distanceToSqr(target) <= 2.1D * 2.1D) {
                    this.swoopHitDone = true;
                    float dmg = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    if (target.hurt(this.damageSources().mobAttack(this), dmg)) {
                        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 40, 0));
                    }
                    this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.9F, 1.35F);
                    // 命中后轻盈掠过上浮
                    this.setDeltaMovement(this.swoopDir.scale(-0.22D).add(0.0D, 0.22D, 0.0D));
                    this.swoopTimer = 4;
                }
            } else {
                this.setDeltaMovement(this.getDeltaMovement().scale(0.82D));
            }
            if (this.swoopTimer <= 0) {
                setCharging(false);
                this.swoopCooldown = 34 + this.random.nextInt(14);
            }
            return;
        }

        // 浮空追击与盘旋伺机俯冲
        Vec3 goal = target.getEyePosition().add(0.0D, 0.85D + Math.sin(this.tickCount * 0.15D) * 0.45D, 0.0D);
        Vec3 toGoal = goal.subtract(this.position());
        double distSq = this.distanceToSqr(target);

        if (distSq <= 6.5D * 6.5D && this.swoopCooldown <= 0) {
            Vec3 aim = target.position().add(0.0D, target.getBbHeight() * 0.55D, 0.0D).subtract(this.position());
            this.swoopDir = aim.lengthSqr() > 1e-4 ? aim.normalize() : this.getLookAngle();
            this.swoopTimer = 18;
            this.swoopHitDone = false;
            setCharging(true);
            this.playSound(SoundEvents.VEX_CHARGE, 0.95F, 1.12F);
            return;
        }

        if (toGoal.lengthSqr() > 0.04D) {
            double speed = distSq > 16.0D * 16.0D ? 0.40D : 0.28D;
            Vec3 desired = toGoal.normalize().scale(speed);
            this.setDeltaMovement(this.getDeltaMovement().lerp(desired, 0.22D));
        }
    }

    private void faceTarget(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(Mth.rotLerp(0.28F, this.getYRot(), yaw));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
    }

    private void dissipate() {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX(), this.getY() + 0.5D, this.getZ(), 12, 0.25, 0.3, 0.25, 0.04);
            sl.sendParticles(ParticleTypes.SOUL, this.getX(), this.getY() + 0.5D, this.getZ(), 6, 0.2, 0.25, 0.2, 0.03);
        }
        this.discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTicks", this.lifeTicks);
        if (this.ownerUuid != null) {
            tag.putUUID("Owner", this.ownerUuid);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("LifeTicks")) {
            this.lifeTicks = tag.getInt("LifeTicks");
        }
        if (tag.hasUUID("Owner")) {
            this.ownerUuid = tag.getUUID("Owner");
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            if (isCharging()) {
                return state.setAndContinue(ANIM_CHARGE_ATTACK);
            }
            if (state.isMoving() || this.getDeltaMovement().horizontalDistanceSqr() > 0.008D) {
                return state.setAndContinue(ANIM_FLY);
            }
            return state.setAndContinue(ANIM_IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
