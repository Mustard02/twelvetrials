package com.twelvetrials.bosses.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Colossal falling doom skull summoned after Nether Sovereign's 3s invincible chant.
 * Fixes the v0.4.1 despawn bug cleanly with an explicit `postBlastTicks` counter!
 */
public class GiantDoomSkullEntity extends Entity {
    public static final double BLAST_RADIUS = 26.0D;

    private static final EntityDataAccessor<Float> DATA_TARGET_Y =
            SynchedEntityData.defineId(GiantDoomSkullEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DATA_DETONATED =
            SynchedEntityData.defineId(GiantDoomSkullEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_AGE_SYNC =
            SynchedEntityData.defineId(GiantDoomSkullEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_FADE =
            SynchedEntityData.defineId(GiantDoomSkullEntity.class, EntityDataSerializers.FLOAT);

    @Nullable
    private UUID ownerUuid;
    private int ageTicks = 0;
    private int postBlastTicks = 0;
    private boolean detonated = false;

    public GiantDoomSkullEntity(EntityType<? extends GiantDoomSkullEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public void configure(LivingEntity owner, double targetY) {
        this.ownerUuid = owner.getUUID();
        this.entityData.set(DATA_TARGET_Y, (float) targetY);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_TARGET_Y, 64.0F);
        this.entityData.define(DATA_DETONATED, false);
        this.entityData.define(DATA_AGE_SYNC, 0);
        this.entityData.define(DATA_FADE, 1.0F);
    }

    public float getTargetY() { return this.entityData.get(DATA_TARGET_Y); }
    public boolean isDetonated() { return this.entityData.get(DATA_DETONATED); }
    public int getSyncedAge() { return this.entityData.get(DATA_AGE_SYNC); }
    public float getFadeAlpha() { return this.entityData.get(DATA_FADE); }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160.0D * 160.0D;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return this.getBoundingBox().inflate(12.0D, 20.0D, 12.0D);
    }

    @Override
    public void tick() {
        super.tick();
        this.ageTicks++;

        if (this.level().isClientSide) {
            if (!this.isDetonated() && this.ageTicks % 2 == 0) {
                for (int i = 0; i < 4; i++) {
                    this.level().addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                            this.getX() + (this.random.nextDouble() - 0.5) * 6.5,
                            this.getY() + 1.5 + this.random.nextDouble() * 5.0,
                            this.getZ() + (this.random.nextDouble() - 0.5) * 6.5,
                            0.0, 0.08, 0.0);
                }
            }
            return;
        }

        this.entityData.set(DATA_AGE_SYNC, this.ageTicks);
        double targetY = this.getTargetY();

        if (!this.detonated) {
            if (this.ageTicks > 15) {
                double progress = (this.ageTicks - 15) / 35.0D;
                double fallSpeed = Math.min(1.35D, 0.18D + progress * progress * 1.15D);
                this.setPos(this.getX(), Math.max(targetY + 0.5D, this.getY() - fallSpeed), this.getZ());
            }

            if (this.level() instanceof ServerLevel sl) {
                double baseA = this.ageTicks * 0.55D;
                for (int i = 0; i < 4; i++) {
                    double a = baseA + i * (Math.PI * 0.5D);
                    double ox = Math.cos(a) * 3.8D;
                    double oz = Math.sin(a) * 3.8D;
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, this.getX() + ox, this.getY() + 3.0, this.getZ() + oz, 2, 0.2, 0.2, 0.2, 0.03);
                    sl.sendParticles(ParticleTypes.FLAME, this.getX() - ox, this.getY() + 3.0, this.getZ() - oz, 2, 0.2, 0.2, 0.2, 0.03);
                }
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY() + 5.8, this.getZ(), 6, 2.0, 0.6, 2.0, 0.03);
                sl.sendParticles(ParticleTypes.LAVA, this.getX(), this.getY() + 1.2, this.getZ(), 3, 2.2, 0.2, 2.2, 0.02);
            }

            if (this.getY() <= targetY + 0.7D || this.ageTicks >= 75) {
                this.detonated = true;
                this.postBlastTicks = 0;
                this.entityData.set(DATA_DETONATED, true);
                this.detonate(targetY);
            }
        } else {
            // FIXED: Explicit post-blast fade-out counter — cleanly discards after 16 ticks (0.8s)!
            this.postBlastTicks++;
            float fade = Math.max(0.0F, 1.0F - (this.postBlastTicks / 16.0F));
            this.entityData.set(DATA_FADE, fade);
            if (this.postBlastTicks >= 16) {
                this.discard();
            }
        }
    }

    private void detonate(double groundY) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        Vec3 center = new Vec3(this.getX(), groundY + 0.5D, this.getZ());

        sl.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.5F, 0.5F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.DRAGON_FIREBALL_EXPLODE, SoundSource.HOSTILE, 4.5F, 0.6F);
        sl.playSound(null, center.x, center.y, center.z, SoundEvents.WITHER_DEATH, SoundSource.HOSTILE, 3.0F, 0.8F);

        sl.sendParticles(ParticleTypes.FLASH, center.x, center.y + 2.0, center.z, 5, 0.0, 0.0, 0.0, 0.0);
        sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y + 1.2, center.z, 12, 5.0, 1.5, 5.0, 0.0);

        for (double h = 0.0D; h <= 24.0D; h += 1.2D) {
            double spread = 2.4D + h * 0.16D;
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y + h, center.z, 12, spread, 0.5, spread, 0.08);
            sl.sendParticles(ParticleTypes.FLAME, center.x, center.y + h, center.z, 10, spread * 0.85, 0.5, spread * 0.85, 0.06);
            sl.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y + h, center.z, 5, spread, 0.5, spread, 0.04);
        }

        for (double r : new double[]{6.0, 13.0, 19.5, BLAST_RADIUS}) {
            int pts = (int) (r * 4.5);
            for (int i = 0; i < pts; i++) {
                double a = (Math.PI * 2.0 / pts) * i;
                double px = center.x + Math.cos(a) * r;
                double pz = center.z + Math.sin(a) * r;
                sl.sendParticles(r >= BLAST_RADIUS ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME,
                        px, center.y + 0.4, pz, 2, 0.2, 0.3, 0.2, 0.05);
                if (i % 4 == 0) {
                    sl.sendParticles(ParticleTypes.LAVA, px, center.y + 0.6, pz, 1, 0.25, 0.7, 0.25, 0.12);
                }
            }
        }

        Entity owner = this.ownerUuid != null ? sl.getEntity(this.ownerUuid) : null;
        AABB search = new AABB(
                center.x - BLAST_RADIUS, center.y - 5.0D, center.z - BLAST_RADIUS,
                center.x + BLAST_RADIUS, center.y + 12.0D, center.z + BLAST_RADIUS);
        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, search,
                en -> en.isAlive() && !(en instanceof NetherSovereignEntity))) {
            double flatDist = Math.hypot(e.getX() - center.x, e.getZ() - center.z);
            if (flatDist > BLAST_RADIUS) continue;
            float falloff = 1.0F - (float) (flatDist / BLAST_RADIUS);
            float dmg = 18.0F + 30.0F * falloff;
            e.hurt(owner != null ? sl.damageSources().indirectMagic(this, owner) : sl.damageSources().magic(), dmg);
            e.setSecondsOnFire(6);
            e.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
            Vec3 away = new Vec3(e.getX() - center.x, 0.0D, e.getZ() - center.z);
            if (away.lengthSqr() > 0.01D) {
                Vec3 n = away.normalize();
                e.knockback(2.0D * (0.4D + 0.6D * falloff), -n.x, -n.z);
            }
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.entityData.set(DATA_TARGET_Y, tag.getFloat("TargetY"));
        this.detonated = tag.getBoolean("Detonated");
        this.postBlastTicks = tag.getInt("PostBlast");
        this.entityData.set(DATA_DETONATED, this.detonated);
        if (tag.hasUUID("Owner")) this.ownerUuid = tag.getUUID("Owner");
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("TargetY", this.entityData.get(DATA_TARGET_Y));
        tag.putBoolean("Detonated", this.detonated);
        tag.putInt("PostBlast", this.postBlastTicks);
        if (this.ownerUuid != null) tag.putUUID("Owner", this.ownerUuid);
    }
}
