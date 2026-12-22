package com.twelvetrials.bosses.entity;

import com.twelvetrials.bosses.registry.ModEntities;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.List;

/**
 * 疯狂大鸟产下的巨型斑点狂蛋：
 * 落地后有 10 秒（200 tick）孵化倒计时，最后 3 秒剧烈颤动预警；
 * 玩家可在倒计时结束前打碎它（6 HP）阻止孵化，否则孵出「狂躁小鸟」。
 */
public class CrazyEggEntity extends Mob implements GeoEntity {
    public static final int HATCH_TICKS = 200; // 10 秒
    private static final int URGENT_TICKS = 60; // 最后 3 秒剧烈颤动
    private static final int MAX_NEARBY_CHICKS = 6;

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.crazy_egg.idle");
    private static final RawAnimation ANIM_HATCHING = RawAnimation.begin().thenLoop("animation.crazy_egg.hatching");

    private static final EntityDataAccessor<Boolean> DATA_URGENT =
            SynchedEntityData.defineId(CrazyEggEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int ticksRemaining = HATCH_TICKS;
    private boolean allyMode = false;

    public boolean isAllyMode() {
        return this.allyMode;
    }

    public void setAllyMode(boolean allyMode) {
        this.allyMode = allyMode;
    }

    public CrazyEggEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        this.xpReward = 2;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_URGENT, false);
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false; // 被大鸟抛出落地时不摔碎
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) return;

        ticksRemaining--;
        boolean urgent = ticksRemaining <= URGENT_TICKS;
        if (urgent != this.entityData.get(DATA_URGENT)) {
            this.entityData.set(DATA_URGENT, urgent);
        }

        if (this.level() instanceof ServerLevel sl) {
            if (urgent) {
                if (ticksRemaining % 6 == 0) {
                    sl.sendParticles(
                            new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.EGG)),
                            this.getX(), this.getY() + 0.5, this.getZ(),
                            5, 0.25, 0.25, 0.25, 0.05
                    );
                    this.playSound(SoundEvents.TURTLE_EGG_CRACK, 1.0F, 1.25F + this.random.nextFloat() * 0.25F);
                }
            } else if (ticksRemaining % 20 == 0) {
                sl.sendParticles(ParticleTypes.CLOUD,
                        this.getX(), this.getY() + 0.65, this.getZ(),
                        2, 0.15, 0.1, 0.15, 0.01);
            }
        }

        if (ticksRemaining <= 0) {
            hatch();
        }
    }

    private void hatch() {
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.EGG)),
                    this.getX(), this.getY() + 0.4, this.getZ(),
                    18, 0.35, 0.3, 0.35, 0.1
            );
            this.playSound(SoundEvents.TURTLE_EGG_HATCH, 1.2F, 1.1F);

            List<CrazyChickEntity> nearby = sl.getEntitiesOfClass(
                    CrazyChickEntity.class, this.getBoundingBox().inflate(32.0));
            if (nearby.size() < MAX_NEARBY_CHICKS) {
                CrazyChickEntity chick = ModEntities.CRAZY_CHICK.get().create(sl);
                if (chick != null) {
                    chick.setAllyMode(this.allyMode);
                    chick.moveTo(this.getX(), this.getY() + 0.1, this.getZ(), this.random.nextFloat() * 360.0F, 0.0F);
                    chick.setDeltaMovement(0, 0.32, 0);
                    sl.addFreshEntity(chick);
                }
            }
        }
        this.discard();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.TURTLE_EGG_CRACK;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.TURTLE_EGG_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TicksRemaining", this.ticksRemaining);
        tag.putBoolean("AllyMode", this.allyMode);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("TicksRemaining")) {
            this.ticksRemaining = tag.getInt("TicksRemaining");
        }
        this.allyMode = tag.getBoolean("AllyMode");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "egg_ctrl", 2, state -> {
            if (this.entityData.get(DATA_URGENT)) {
                return state.setAndContinue(ANIM_HATCHING);
            }
            return state.setAndContinue(ANIM_IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
