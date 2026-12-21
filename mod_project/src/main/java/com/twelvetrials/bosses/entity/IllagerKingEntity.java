package com.twelvetrials.bosses.entity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.AbstractIllager;
import net.minecraft.world.entity.monster.Evoker;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 灾厄之王 (Illager King) — 指挥官型 Boss
 *
 * 设计核心（按玩家要求）：
 *   副本难度集中在「小怪兵种协同配合」而非灾厄之王本体的数值碾压。
 *   本体血量与单次伤害适中（200 HP / 6 护甲 / 7 基础攻击），
 *   但只要身边存在存活的灾厄精锐护卫，就会触发「王旗号令」为全军提供速度/力量/抗性/小幅回血，
 *   并在兵力不足时吹响号角补充协同小队（弩手 + 斧手 + 巫医/唤魔者）。
 *   先瓦解辅助与小怪阵型，灾厄之王本身即可顺畅击败。
 */
public class IllagerKingEntity extends Monster implements GeoEntity {
    public static final int STATE_IDLE = 0;
    public static final int STATE_HALBERD_SLAM = 1;
    public static final int STATE_SWEEP_SPIN = 2;
    public static final int STATE_RALLY_ROAR = 3;
    public static final int STATE_LEAP_SLAM = 4;
    public static final int STATE_EMERALD_WAVE = 5;

    public static final String TAG_TRIAL_OWNER = "twelvetrials_trial_owner";

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.illager_king.idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("animation.illager_king.walk");
    private static final RawAnimation ANIM_SLAM = RawAnimation.begin().thenPlay("animation.illager_king.halberd_slam");
    private static final RawAnimation ANIM_SWEEP = RawAnimation.begin().thenPlay("animation.illager_king.sweep_spin");
    private static final RawAnimation ANIM_RALLY = RawAnimation.begin().thenPlay("animation.illager_king.rally_roar");
    private static final RawAnimation ANIM_LEAP_SLAM = RawAnimation.begin().thenPlay("animation.illager_king.leap_slam");
    private static final RawAnimation ANIM_EMERALD_WAVE = RawAnimation.begin().thenPlay("animation.illager_king.emerald_wave");

    private static final EntityDataAccessor<Integer> DATA_ACTION_STATE =
            SynchedEntityData.defineId(IllagerKingEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);

    private int actionTimer = 0;
    private int actionCooldown = 28;
    private int rallyCooldown = 90; // 首次进场约 4.5s 后号令全军
    private int leapCooldown = 110;
    private int waveCooldown = 80;
    private int guardHintCooldown = 0;
    private boolean actionFired = false;
    private boolean leapLaunched = false;
    private Vec3 leapTargetDir = new Vec3(0, 0, 1);
    private Vec3 waveOrigin = Vec3.ZERO;
    private Vec3 waveDir = new Vec3(0, 0, 1);
    private int waveTicks = 0;
    private final Set<UUID> waveHitIds = new HashSet<>();
    private UUID trialOwnerUuid = null;

    public IllagerKingEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 65;
        this.setMaxUpStep(1.1F);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                // 适中的本体强度，重点在于小怪协同与王旗光环增益
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ACTION_STATE, STATE_IDLE);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AbstractIllager.class, Ravager.class, Witch.class, Vex.class, IllagerKingEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, TrialSentinelEntity.class, true));
    }

    public int getActionState() {
        return this.entityData.get(DATA_ACTION_STATE);
    }

    private void setActionState(int state) {
        this.entityData.set(DATA_ACTION_STATE, state);
    }

    public void setTrialOwnerUuid(UUID uuid) {
        this.trialOwnerUuid = uuid;
        if (uuid != null) {
            this.getPersistentData().putString(TAG_TRIAL_OWNER, uuid.toString());
        }
    }

    public UUID getTrialOwnerUuid() {
        if (this.trialOwnerUuid == null && this.getPersistentData().hasUUID(TAG_TRIAL_OWNER)) {
            this.trialOwnerUuid = this.getPersistentData().getUUID(TAG_TRIAL_OWNER);
        } else if (this.trialOwnerUuid == null && this.getPersistentData().contains(TAG_TRIAL_OWNER)) {
            try {
                this.trialOwnerUuid = UUID.fromString(this.getPersistentData().getString(TAG_TRIAL_OWNER));
            } catch (IllegalArgumentException ignored) {
            }
        }
        return this.trialOwnerUuid;
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        if (super.isAlliedTo(entity)) {
            return true;
        }
        return isRaidAlly(entity);
    }

    public static boolean isRaidAlly(Entity entity) {
        return entity instanceof AbstractIllager
                || entity instanceof Ravager
                || entity instanceof Witch
                || entity instanceof Vex
                || entity instanceof IllagerKingEntity;
    }

    private List<Mob> getNearbyAllies(double radius) {
        AABB box = this.getBoundingBox().inflate(radius);
        return this.level().getEntitiesOfClass(Mob.class, box,
                mob -> mob != this && mob.isAlive() && isRaidAlly(mob) && !(mob instanceof Vex));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() != null && isRaidAlly(source.getEntity())) {
            return false;
        }
        // 王旗护卫：身边存活 3 名及以上灾厄精锐时，获得 75% 减伤（仅受 25% 伤害），强化「先拆小怪阵型」的核心玩法
        if (!this.level().isClientSide() && amount > 1.0F && !source.isCreativePlayer()) {
            int aliveGuards = getNearbyAllies(18.0D).size();
            if (aliveGuards >= 3) {
                amount *= 0.25F;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 2.1, this.getZ(),
                            3, 0.55, 0.45, 0.55, 0.02);
                    if (guardHintCooldown <= 0 && source.getEntity() instanceof ServerPlayer player) {
                        player.displayClientMessage(
                                Component.literal("王旗护卫生效（身边精锐 ≥ 3）：灾厄之王受到伤害降低 75%！")
                                        .withStyle(ChatFormatting.YELLOW), true);
                        guardHintCooldown = 140;
                    }
                }
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
        this.bossEvent.setName(this.getDisplayName());

        if (actionCooldown > 0) actionCooldown--;
        if (rallyCooldown > 0) rallyCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (waveCooldown > 0) waveCooldown--;
        if (guardHintCooldown > 0) guardHintCooldown--;

        // 持续推进中的「裂地翡翠斩」剑气震波
        if (waveTicks > 0) {
            tickEmeraldWave();
        }

        // 王旗常驻微弱祖母绿光辉粒子
        if (this.tickCount % 8 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 3.4, this.getZ(),
                    1, 0.35, 0.25, 0.35, 0.0);
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            // 优先锁定最近的玩家或守望者
            Player nearestPlayer = this.level().getNearestPlayer(this, 36.0D);
            if (nearestPlayer != null && !nearestPlayer.isCreative() && !nearestPlayer.isSpectator()) {
                this.setTarget(nearestPlayer);
            } else {
                List<TrialSentinelEntity> sentinels = this.level().getEntitiesOfClass(
                        TrialSentinelEntity.class, this.getBoundingBox().inflate(32.0D), LivingEntity::isAlive);
                if (!sentinels.isEmpty()) {
                    this.setTarget(sentinels.get(0));
                }
            }
            target = this.getTarget();
        }

        if (target == null || !target.isAlive()) {
            if (getActionState() != STATE_IDLE) {
                setActionState(STATE_IDLE);
                actionTimer = 0;
            }
            return;
        }

        // 执行当前动作状态
        if (getActionState() != STATE_IDLE) {
            handleActiveAction(target);
            return;
        }

        double distSq = this.distanceToSqr(target);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // 适中的追击移动（与护卫阵型保持协调）
        if (distSq > 9.0D) {
            this.getNavigation().moveTo(target, 1.02D);
        } else {
            this.getNavigation().stop();
        }

        if (actionCooldown > 0) {
            return;
        }

        // 1. 核心机制：王旗号令（增益附近小队 + 兵力不足时吹号增援）
        int nearbyAllies = getNearbyAllies(26.0D).size();
        boolean needReinforce = nearbyAllies < (isLowHealth() ? 5 : 4);
        if (rallyCooldown <= 0 && (nearbyAllies > 0 || needReinforce)) {
            startAction(STATE_RALLY_ROAR);
            rallyCooldown = isLowHealth() ? 220 : 280; // 11s / 14s
            return;
        }

        // 2. 中远距技能：王权践踏（跳劈防风筝）& 裂地翡翠斩（直线可走位震波）
        if (distSq >= 30.0D && distSq <= 256.0D && leapCooldown <= 0 && this.random.nextFloat() < 0.55F) {
            Vec3 to = target.position().subtract(this.position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            this.leapTargetDir = flat.lengthSqr() > 1e-4 ? flat.normalize() : new Vec3(0, 0, 1);
            this.leapLaunched = false;
            startAction(STATE_LEAP_SLAM);
            leapCooldown = 210; // ~10.5s
            return;
        }
        if (distSq >= 20.0D && distSq <= 225.0D && waveCooldown <= 0) {
            Vec3 to = target.position().subtract(this.position());
            Vec3 flat = new Vec3(to.x, 0, to.z);
            this.waveDir = flat.lengthSqr() > 1e-4 ? flat.normalize() : new Vec3(0, 0, 1);
            startAction(STATE_EMERALD_WAVE);
            waveCooldown = 190; // ~9.5s
            return;
        }

        // 3. 近身攻击（适中伤害与前摇，给玩家清晰闪避与反击窗口）
        if (distSq <= 16.0D) {
            if (this.random.nextFloat() < 0.42F) {
                startAction(STATE_SWEEP_SPIN);
            } else {
                startAction(STATE_HALBERD_SLAM);
            }
        } else if (distSq <= 25.0D && this.random.nextFloat() < 0.35F) {
            startAction(STATE_HALBERD_SLAM);
        }
    }

    private boolean isLowHealth() {
        return this.getHealth() <= this.getMaxHealth() * 0.5F;
    }

    private void startAction(int state) {
        this.setActionState(state);
        this.actionTimer = 0;
        this.actionFired = false;
        this.getNavigation().stop();
    }

    private void handleActiveAction(LivingEntity target) {
        this.actionTimer++;
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);

        int state = getActionState();
        if (state == STATE_HALBERD_SLAM) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.VINDICATOR_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.72F);
            }
            if (actionTimer == 13 && !actionFired) {
                actionFired = true;
                performHalberdSlam();
            }
            if (actionTimer >= 26) {
                endAction(32);
            }
        } else if (state == STATE_SWEEP_SPIN) {
            if (actionTimer == 10 && !actionFired) {
                actionFired = true;
                performSweepSpin();
            }
            if (actionTimer >= 22) {
                endAction(30);
            }
        } else if (state == STATE_RALLY_ROAR) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.RAID_HORN.get(), SoundSource.HOSTILE, 1.8F, 1.0F);
                broadcastNearby(Component.literal("灾厄之王高举王旗：「全军列阵，踏平圣裔！」")
                        .withStyle(ChatFormatting.GREEN));
            }
            if (actionTimer == 14 && !actionFired) {
                actionFired = true;
                performRallyRoar();
            }
            if (actionTimer >= 32) {
                endAction(24);
            }
        } else if (state == STATE_LEAP_SLAM) {
            // 0-5 tick 下蹲蓄力提醒
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.9F, 0.85F);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 0.3, this.getZ(), 10, 0.6, 0.2, 0.6, 0.05);
                }
            }
            if (actionTimer == 6 && !leapLaunched) {
                leapLaunched = true;
                double dist = Math.min(11.0D, Math.sqrt(this.distanceToSqr(target)));
                double horiz = Mth.clamp(dist * 0.115D, 0.55D, 1.15D);
                this.setDeltaMovement(leapTargetDir.x * horiz, 0.50D, leapTargetDir.z * horiz);
                this.hurtMarked = true;
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.6F);
            }
            if (actionTimer >= 16 && !actionFired && (this.onGround() || actionTimer >= 19)) {
                actionFired = true;
                performLeapSlamImpact();
            }
            if (actionTimer >= 27) {
                endAction(28);
            }
        } else if (state == STATE_EMERALD_WAVE) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.2F, 0.85F);
            }
            if (actionTimer <= 10 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        this.getX() + waveDir.x * 1.1, this.getY() + 1.8, this.getZ() + waveDir.z * 1.1,
                        2, 0.25, 0.3, 0.25, 0.02);
            }
            if (actionTimer == 12 && !actionFired) {
                actionFired = true;
                this.waveOrigin = this.position().add(waveDir.scale(1.6D));
                this.waveTicks = 9; // 前进约 14.4 格
                this.waveHitIds.clear();
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, 0.58F);
            }
            if (actionTimer >= 23) {
                endAction(26);
            }
        } else {
            endAction(20);
        }
    }

    private void performHalberdSlam() {
        Vec3 look = this.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1e-4) flat = new Vec3(0, 0, 1);
        flat = flat.normalize();
        Vec3 impact = this.position().add(flat.scale(2.4D));

        this.level().playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 1.4F, 0.65F);
        this.level().playSound(null, impact.x, impact.y, impact.z,
                SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.55F, 0.85F);

        if (this.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 20; i++) {
                double a = (Math.PI * 2.0 * i) / 20.0;
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        impact.x + Math.cos(a) * 2.2, this.getY() + 0.25, impact.z + Math.sin(a) * 2.2,
                        1, 0.1, 0.08, 0.1, 0.05);
                sl.sendParticles(ParticleTypes.CLOUD,
                        impact.x + Math.cos(a) * 1.4, this.getY() + 0.2, impact.z + Math.sin(a) * 1.4,
                        1, 0.05, 0.05, 0.05, 0.03);
            }
        }

        AABB hitBox = new AABB(impact, impact).inflate(2.7D, 2.0D, 2.7D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> e != this && e.isAlive() && !isRaidAlly(e))) {
            // 适中伤害（10 点），重在击退打乱走位
            victim.hurt(this.damageSources().mobAttack(this), 10.0F);
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 kbFlat = new Vec3(kb.x, 0, kb.z);
            if (kbFlat.lengthSqr() > 1e-4) kbFlat = kbFlat.normalize();
            victim.push(kbFlat.x * 0.65D, 0.28D, kbFlat.z * 0.65D);
            victim.hurtMarked = true;
        }
    }

    private void performSweepSpin() {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5F, 0.68F);
        if (this.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 24; i++) {
                double a = (Math.PI * 2.0 * i) / 24.0;
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK,
                        this.getX() + Math.cos(a) * 2.8, this.getY() + 1.25, this.getZ() + Math.sin(a) * 2.8,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        }
        AABB hitBox = this.getBoundingBox().inflate(3.4D, 1.2D, 3.4D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> e != this && e.isAlive() && !isRaidAlly(e))) {
            // 适中伤害（8 点）
            victim.hurt(this.damageSources().mobAttack(this), 8.0F);
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 kbFlat = new Vec3(kb.x, 0, kb.z);
            if (kbFlat.lengthSqr() > 1e-4) kbFlat = kbFlat.normalize();
            victim.push(kbFlat.x * 0.55D, 0.22D, kbFlat.z * 0.55D);
            victim.hurtMarked = true;
        }
    }

    private void performRallyRoar() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }

        // 光环扩散粒子
        for (int i = 0; i < 36; i++) {
            double a = (Math.PI * 2.0 * i) / 36.0;
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    this.getX() + Math.cos(a) * 3.0, this.getY() + 1.4, this.getZ() + Math.sin(a) * 3.0,
                    1, Math.cos(a) * 0.35, 0.12, Math.sin(a) * 0.35, 0.18);
        }

        // 强化周围所有存活灾厄单位（核心协同压力）
        List<Mob> allies = getNearbyAllies(28.0D);
        boolean hasSupport = false;
        for (Mob ally : allies) {
            ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            ally.heal(isLowHealth() ? 6.0F : 4.0F);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    ally.getX(), ally.getY() + 1.5, ally.getZ(),
                    5, 0.35, 0.35, 0.35, 0.04);
            if (ally instanceof Witch || ally instanceof Evoker) {
                hasSupport = true;
            }
        }

        // 兵力不足时吹号增援协同小队
        int threshold = isLowHealth() ? 5 : 4;
        if (allies.size() < threshold) {
            int count = Math.min(3, threshold - allies.size() + 1);
            for (int i = 0; i < count; i++) {
                double angle = this.random.nextDouble() * Math.PI * 2.0;
                double dist = 7.0 + this.random.nextDouble() * 4.0;
                double sx = this.getX() + Math.cos(angle) * dist;
                double sz = this.getZ() + Math.sin(angle) * dist;
                int sy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(sx), Mth.floor(sz));
                BlockPos pos = new BlockPos(Mth.floor(sx), sy, Mth.floor(sz));

                Mob reinforcement;
                if (i == 0 && !hasSupport && this.random.nextFloat() < 0.7F) {
                    reinforcement = this.random.nextBoolean()
                            ? EntityType.WITCH.create(sl)
                            : EntityType.EVOKER.create(sl);
                    hasSupport = true;
                } else if (i % 2 == 0) {
                    Vindicator vind = EntityType.VINDICATOR.create(sl);
                    if (vind != null) {
                        vind.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                    }
                    reinforcement = vind;
                } else {
                    Pillager pill = EntityType.PILLAGER.create(sl);
                    if (pill != null) {
                        pill.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                    }
                    reinforcement = pill;
                }

                if (reinforcement != null) {
                    reinforcement.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.random.nextFloat() * 360F, 0);
                    reinforcement.finalizeSpawn(sl, sl.getCurrentDifficultyAt(pos), MobSpawnType.REINFORCEMENT, null, null);
                    reinforcement.setPersistenceRequired();
                    UUID owner = getTrialOwnerUuid();
                    if (owner != null) {
                        reinforcement.getPersistentData().putString(TAG_TRIAL_OWNER, owner.toString());
                    }
                    reinforcement.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 0));
                    reinforcement.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                    if (this.getTarget() != null) {
                        reinforcement.setTarget(this.getTarget());
                    }
                    sl.addFreshEntity(reinforcement);
                    sl.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            12, 0.4, 0.6, 0.4, 0.04);
                }
            }
        }
    }

    private void performLeapSlamImpact() {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.85F, 0.72F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.RAVAGER_STEP, SoundSource.HOSTILE, 1.6F, 0.58F);
        if (this.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 28; i++) {
                double a = (Math.PI * 2.0 * i) / 28.0;
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        this.getX() + Math.cos(a) * 3.6, this.getY() + 0.25, this.getZ() + Math.sin(a) * 3.6,
                        1, 0.12, 0.1, 0.12, 0.05);
                sl.sendParticles(ParticleTypes.CLOUD,
                        this.getX() + Math.cos(a) * 2.4, this.getY() + 0.2, this.getZ() + Math.sin(a) * 2.4,
                        1, 0.1, 0.08, 0.1, 0.04);
            }
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    this.getX(), this.getY() + 0.8, this.getZ(), 18, 1.2, 0.4, 1.2, 0.14);
        }
        AABB box = this.getBoundingBox().inflate(3.8D, 1.8D, 3.8D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !isRaidAlly(e))) {
            victim.hurt(this.damageSources().mobAttack(this), 9.0F);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 kbFlat = new Vec3(kb.x, 0, kb.z);
            if (kbFlat.lengthSqr() > 1e-4) kbFlat = kbFlat.normalize();
            victim.push(kbFlat.x * 0.72D, 0.36D, kbFlat.z * 0.72D);
            victim.hurtMarked = true;
        }
    }

    private void tickEmeraldWave() {
        int step = 9 - waveTicks;
        waveTicks--;
        double dist = step * 1.65D;
        Vec3 center = waveOrigin.add(waveDir.scale(dist));
        double gy = center.y;
        if (this.level() instanceof ServerLevel sl) {
            int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(center.x), Mth.floor(center.z));
            if (Math.abs(surfY - center.y) <= 3.0) {
                gy = surfY;
            }
            Vec3 side = new Vec3(-waveDir.z, 0, waveDir.x);
            for (double off = -1.6; off <= 1.6; off += 0.64) {
                Vec3 pt = new Vec3(center.x, gy, center.z).add(side.scale(off));
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pt.x, pt.y + 0.75, pt.z, 2, 0.1, 0.35, 0.1, 0.04);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pt.x, pt.y + 0.35, pt.z, 1, 0.08, 0.12, 0.08, 0.02);
            }
            sl.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, gy + 0.9, center.z, 1, 0.25, 0.1, 0.25, 0.0);
        }
        AABB box = new AABB(center.x - 1.9, gy - 0.5, center.z - 1.9, center.x + 1.9, gy + 2.2, center.z + 1.9);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !isRaidAlly(e) && !waveHitIds.contains(e.getUUID()))) {
            waveHitIds.add(victim.getUUID());
            victim.hurt(this.damageSources().mobAttack(this), 8.0F);
            victim.push(waveDir.x * 0.45D, 0.24D, waveDir.z * 0.45D);
            victim.hurtMarked = true;
        }
    }

    private void endAction(int cooldown) {
        this.setActionState(STATE_IDLE);
        this.actionTimer = 0;
        this.actionFired = false;
        this.actionCooldown = cooldown;
    }

    private void broadcastNearby(Component msg) {
        for (ServerPlayer player : this.bossEvent.getPlayers()) {
            player.sendSystemMessage(msg);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide()) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.4F, 0.6F);
            // 仅掉落少量战利品；试炼信物「希波吕忒的战神腰带」由存活的圣裔守望者 NPC 亲手交付
            int emeralds = 4 + this.random.nextInt(3);
            this.spawnAtLocation(new ItemStack(Items.EMERALD, emeralds));
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("RallyCooldown", rallyCooldown);
        UUID owner = getTrialOwnerUuid();
        if (owner != null) {
            tag.putString(TAG_TRIAL_OWNER, owner.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        rallyCooldown = tag.getInt("RallyCooldown");
        if (tag.contains(TAG_TRIAL_OWNER)) {
            try {
                this.trialOwnerUuid = UUID.fromString(tag.getString(TAG_TRIAL_OWNER));
                this.getPersistentData().putString(TAG_TRIAL_OWNER, tag.getString(TAG_TRIAL_OWNER));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            int act = getActionState();
            if (act == STATE_HALBERD_SLAM) {
                return state.setAndContinue(ANIM_SLAM);
            }
            if (act == STATE_SWEEP_SPIN) {
                return state.setAndContinue(ANIM_SWEEP);
            }
            if (act == STATE_RALLY_ROAR) {
                return state.setAndContinue(ANIM_RALLY);
            }
            if (act == STATE_LEAP_SLAM) {
                return state.setAndContinue(ANIM_LEAP_SLAM);
            }
            if (act == STATE_EMERALD_WAVE) {
                return state.setAndContinue(ANIM_EMERALD_WAVE);
            }
            if (state.isMoving()) {
                return state.setAndContinue(ANIM_WALK);
            }
            return state.setAndContinue(ANIM_IDLE);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
