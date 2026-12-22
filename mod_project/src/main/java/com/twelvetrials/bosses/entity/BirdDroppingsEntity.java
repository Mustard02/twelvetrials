package com.twelvetrials.bosses.entity;

import com.twelvetrials.bosses.registry.ModEntities;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * 疯狂大鸟转身尾部喷射的排泄物弹丸。
 * 命中后造成伤害并附带 3 秒缓慢 + 3 秒反胃，落地溅出白色糊状粒子。
 */
public class BirdDroppingsEntity extends ThrowableItemProjectile {

    public BirdDroppingsEntity(EntityType<? extends BirdDroppingsEntity> type, Level level) {
        super(type, level);
    }

    public BirdDroppingsEntity(Level level, LivingEntity shooter) {
        super(ModEntities.BIRD_DROPPINGS.get(), shooter, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.BIRD_DROPPINGS.get();
    }

    @Override
    protected float getGravity() {
        return 0.015F; // 高压喷射，近乎直线飞行便于玩家横向躲避
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.ITEM_SNOWBALL,
                    this.getX(), this.getY(), this.getZ(), 0.0, -0.02, 0.0);
        } else if (this.tickCount > 70) {
            this.discard();
        }
    }

    @Override
    protected boolean canHitEntity(Entity target) {
        if (target instanceof CrazyBirdEntity || target instanceof CrazyChickEntity || target instanceof CrazyEggEntity) {
            return false;
        }
        if (this.getOwner() instanceof CrazyBirdEntity bird && bird.isAllyMode() && target instanceof Player) {
            return false;
        }
        return super.canHitEntity(target);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target instanceof LivingEntity living) {
            living.hurt(this.damageSources().thrown(this, owner), 6.0F);
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0));
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SNOWBALL)),
                    this.getX(), this.getY(), this.getZ(),
                    14, 0.35, 0.15, 0.35, 0.08
            );
            sl.sendParticles(ParticleTypes.CLOUD,
                    this.getX(), this.getY() + 0.05, this.getZ(),
                    5, 0.3, 0.05, 0.3, 0.02);
            this.playSound(SoundEvents.SLIME_SQUISH_SMALL, 0.9F, 1.15F + this.random.nextFloat() * 0.25F);
            this.discard();
        }
    }
}
