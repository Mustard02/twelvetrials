package com.twelvetrials.bosses.entity;

import com.mojang.math.Axis;
import com.mojang.math.Transformation;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 雷鳞守卫者 (Thunder-Scale Guardian) — 无翼无腿 · 龙头鱼身 · 远古守卫者重做 Boss
 *
 * 尺寸：方案 B（全长约 11 格，判定箱 2.8 x 2.8，兼顾海面/神殿外围压迫感与近战/三叉戟手感）
 * 核心机制：
 *   - 两栖游弋：水中自在畅游（水下呼吸、不受水流推力），离开水面也可雷云浮游追击不卡地。
 *   - 雷电麻痹僵直：雷电技能命中造成 1.0 秒强力麻痹僵直（缓慢 VI + 虚弱 II + 挖掘疲劳 II + 瞬间定身），
 *     内置每目标 5.0 秒僵直免疫冷却防止无限连控。
 * 五大升级核心技能：
 *   1. 雷电龙息 (LIGHTNING_BREATH)：张口蓄电 0.65s 后从龙口持续喷吐 17 格可缓速扫射追踪的冰白雷电龙息流。
 *   2. 电鳗高压放电 (EEL_DISCHARGE)：蓄势后像深海电鳗一样向周身 360° 释放多道锯齿高压电弧（水下导电范围扩大至 11.5 格）。
 *   3. 天雷召临 (STORM_CALL)：仰首引雷，在玩家周围标记 3 处（二阶段 5 处）雷环并降下无破坏视觉落雷。
 *   4. 雷霆奔涌 (THUNDER_SURGE)：盘身蓄势后带电高速突刺冲撞（水下更迅猛），反风筝利器。
 *   5. 电弧扫尾 (TAIL_WHIP) + 连锁雷球 (CHAIN_ORB)：近身 360° 巨尾横扫击退 + 远程 3 枚追踪电球。
 */
public class ThunderScaleGuardianEntity extends Monster implements GeoEntity {
    public static final int STATE_SWIM = 0;
    public static final int STATE_LIGHTNING_BREATH = 1;
    public static final int STATE_STORM_CALL = 2;
    public static final int STATE_THUNDER_SURGE = 3;
    public static final int STATE_TAIL_WHIP = 4;
    public static final int STATE_CHAIN_ORB = 5;
    public static final int STATE_EEL_DISCHARGE = 6;
    public static final int STATE_STUNNED = 7;
    public static final int STATE_LIGHTNING_PYLONS = 8;
    public static final int STATE_MAELSTROM_PULL = 9;

    private static final int OVERLOAD_STUN_TICKS = 40;   // 2.0s 过载短路虚弱硬直
    private static final int PYLON_OVERLOAD_STUN_TICKS = 50; // 2.5s 导电雷柱逆向过载硬直
    private static final int PYLON_LIFE_TICKS = 240;     // 12.0s 导电雷柱存在时长
    private static final int SEA_MINE_LIFE_TICKS = 160;  // 8.0s 浮游雷矿倒计时
    private static final int SPEECH_COLOR_P1 = 0x3CE0FF;
    private static final int SPEECH_COLOR_P2 = 0x9B6BFF;

    private static final int STUN_DURATION_TICKS = 20;   // 1.0s 麻痹僵直
    private static final int STUN_IMMUNITY_TICKS = 100;  // 5.0s 防连控免疫冷却
    // 调整水下巡航速度以保证水下近战交锋与反制手感
    private static final double WATER_CRUISE_SPEED = 0.44D;
    private static final double WATER_P2_SPEED = 0.52D;
    private static final double AIR_CRUISE_SPEED = 0.34D;
    private static final double AIR_P2_SPEED = 0.42D;

    private static final RawAnimation ANIM_SWIM = RawAnimation.begin().thenLoop("animation.thunder_scale_guardian.swim");
    private static final RawAnimation ANIM_BREATH = RawAnimation.begin().thenPlay("animation.thunder_scale_guardian.lightning_breath");
    private static final RawAnimation ANIM_STORM = RawAnimation.begin().thenPlay("animation.thunder_scale_guardian.storm_call");
    private static final RawAnimation ANIM_SURGE = RawAnimation.begin().thenPlay("animation.thunder_scale_guardian.thunder_surge");
    private static final RawAnimation ANIM_TAIL = RawAnimation.begin().thenPlay("animation.thunder_scale_guardian.tail_whip");

    private static final EntityDataAccessor<Integer> DATA_ACTION_STATE =
            SynchedEntityData.defineId(ThunderScaleGuardianEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHASE_TWO =
            SynchedEntityData.defineId(ThunderScaleGuardianEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);

    private int actionTimer = 0;
    private int actionCooldown = 30;
    private int breathCooldown = 60;
    private int eelCooldown = 85;
    private int stormCooldown = 115;
    private int surgeCooldown = 95;
    private int orbCooldown = 55;
    private int tailCooldown = 40;
    private int pylonCooldown = 105;
    private int maelstromCooldown = 125;
    private int recoverySlowTicks = 0;
    private int stunDurationTicks = OVERLOAD_STUN_TICKS;
    private float stunDamageMult = 1.25F;
    private boolean actionFired = false;
    private boolean phaseTwoAnnounced = false;
    private float orbitAngle = 0.0F;

    private Vec3 lockedBeamDir = new Vec3(0, 0, -1);
    private Vec3 surgeDir = new Vec3(0, 0, -1);
    private final List<Vec3> stormTargets = new ArrayList<>();
    private final Set<UUID> hitThisAction = new HashSet<>();
    private final Map<UUID, Integer> breathHitTick = new HashMap<>();
    private final Map<UUID, Integer> stunImmunityUntil = new HashMap<>();
    private final List<ThunderOrb> activeOrbs = new ArrayList<>();
    private final List<LightningPylon> activePylons = new ArrayList<>();

    private static final class LightningPylon {
        final Vec3 pos;
        int life = PYLON_LIFE_TICKS;
        int hitsRemaining = 2;
        int hitIcd = 0;
        UUID coreDisplayUuid;
        UUID capDisplayUuid;

        LightningPylon(Vec3 pos, UUID coreDisplayUuid, UUID capDisplayUuid) {
            this.pos = pos;
            this.coreDisplayUuid = coreDisplayUuid;
            this.capDisplayUuid = capDisplayUuid;
        }
    }

    private static class ThunderOrb {
        Vec3 pos;
        Vec3 vel;
        int life;
        int age;

        ThunderOrb(Vec3 pos, Vec3 vel, int life) {
            this.pos = pos;
            this.vel = vel;
            this.life = life;
            this.age = 0;
        }
    }

    public ThunderScaleGuardianEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        this.setNoGravity(true);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(Attributes.FOLLOW_RANGE, 56.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ACTION_STATE, STATE_SWIM);
        this.entityData.define(DATA_PHASE_TWO, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public MobType getMobType() {
        return MobType.WATER;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    public int getActionState() {
        return this.entityData.get(DATA_ACTION_STATE);
    }

    private void setActionState(int state) {
        this.entityData.set(DATA_ACTION_STATE, state);
    }

    public boolean isPhaseTwo() {
        return this.entityData.get(DATA_PHASE_TWO);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        if (!isPhaseTwo()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) && this.getActionState() == STATE_STUNNED) {
            amount *= this.stunDamageMult;
        }
        return super.hurt(source, amount);
    }

    @Override
    public void travel(Vec3 travelVector) {
        if (this.isEffectiveAi() || this.isControlledByLocalInstance()) {
            this.move(MoverType.SELF, this.getDeltaMovement());
            // 水下阻力更低，保持丝滑高速游弋（约玩家疾跑 2 倍）
            double drag = this.isInWater() ? 0.93D : 0.88D;
            this.setDeltaMovement(this.getDeltaMovement().scale(drag));
        } else {
            super.travel(travelVector);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        float hpRatio = this.getHealth() / this.getMaxHealth();
        this.bossEvent.setProgress(hpRatio);

        if (!phaseTwoAnnounced && hpRatio <= 0.5F) {
            phaseTwoAnnounced = true;
            this.entityData.set(DATA_PHASE_TWO, true);
            this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
            this.bossEvent.setName(Component.literal("雷鳞守卫者 · 怒海狂雷"));
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 2.2F, 0.78F);
            broadcastNearby(Component.literal("⚡ 雷鳞守卫者引动怒海雷暴：「深海狂雷，万钧降临！」")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            emitSpeechBubble("怒海狂雷，听吾号令——万钧深渊，降临！", 85);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.8, this.getZ(),
                        45, 2.2, 1.5, 2.2, 0.25);
            }
        }

        if (actionCooldown > 0) actionCooldown--;
        if (breathCooldown > 0) breathCooldown--;
        if (eelCooldown > 0) eelCooldown--;
        if (stormCooldown > 0) stormCooldown--;
        if (surgeCooldown > 0) surgeCooldown--;
        if (orbCooldown > 0) orbCooldown--;
        if (tailCooldown > 0) tailCooldown--;
        if (pylonCooldown > 0) pylonCooldown--;
        if (maelstromCooldown > 0) maelstromCooldown--;
        if (recoverySlowTicks > 0) recoverySlowTicks--;

        // 常驻电弧尾迹 + 水下高速气泡流粒子
        if (this.tickCount % 4 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    this.getX(), this.getY() + 1.6, this.getZ(),
                    isPhaseTwo() ? 4 : 2, 1.4, 0.8, 1.4, 0.04);
            if (this.isInWater() && this.getDeltaMovement().lengthSqr() > 0.06D) {
                sl.sendParticles(ParticleTypes.BUBBLE,
                        this.getX(), this.getY() + 1.2, this.getZ(),
                        5, 1.3, 0.7, 1.3, 0.08);
            }
        }

        LivingEntity target = this.getTarget();
        tickActiveOrbs(target);
        tickLightningPylons();

        if (target == null || !target.isAlive() || (target instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            Player nearest = this.level().getNearestPlayer(this, 48.0D);
            if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                this.setTarget(nearest);
                target = nearest;
            } else {
                this.setTarget(null);
                if (getActionState() != STATE_SWIM && getActionState() != STATE_STUNNED) {
                    endAction(20);
                } else if (getActionState() == STATE_STUNNED) {
                    handleActiveAction(null);
                    return;
                }
                // 待机轻缓悬浮
                this.setDeltaMovement(this.getDeltaMovement().scale(0.85D));
                return;
            }
        }

        if (getActionState() != STATE_STUNNED) {
            faceTargetSmooth(target);
        }

        if (getActionState() != STATE_SWIM) {
            handleActiveAction(target);
            return;
        }

        // 两栖盘旋游动 AI（保持 9~12 格中距游弋，略高于目标方便展示龙身）
        steerOrbitTarget(target);

        if (actionCooldown > 0) {
            return;
        }

        chooseNextSkill(target, this.distanceToSqr(target));
    }

    /**
     * 加权候选池技能选择：收集当前距离与冷却均满足的全部技能按权重随机轮换，
     * 避免前序技能长期饿死天雷召临、雷霆奔涌或浮游雷矿等技能。
     */
    private void chooseNextSkill(LivingEntity target, double distSq) {
        List<Integer> candidates = new ArrayList<>();

        // 1. 电鳗式周身 360° 高压放电（水下导电范围更大、权重更高）
        double eelRangeSq = this.isInWater() ? 144.0D : 90.25D;
        if (eelCooldown <= 0 && distSq <= eelRangeSq) {
            candidates.add(STATE_EEL_DISCHARGE);
            if (this.isInWater()) {
                candidates.add(STATE_EEL_DISCHARGE);
            }
        }
        // 2. 近身 360° 电弧扫尾
        if (tailCooldown <= 0 && distSq <= 36.0D) {
            candidates.add(STATE_TAIL_WHIP);
            if (distSq <= 20.25D) {
                candidates.add(STATE_TAIL_WHIP);
            }
        }
        // 3. 嘴部持续喷吐雷电龙息（17 格可追踪龙息锥 + 麻痹僵直）
        if (breathCooldown <= 0 && distSq <= 360.0D) {
            candidates.add(STATE_LIGHTNING_BREATH);
            candidates.add(STATE_LIGHTNING_BREATH);
        }
        // 4. 天雷召临（落雷预警环 + 麻痹僵直）
        if (stormCooldown <= 0 && distSq <= 625.0D) {
            candidates.add(STATE_STORM_CALL);
            candidates.add(STATE_STORM_CALL);
        }
        // 5. 雷霆奔涌（高速带电冲刺反风筝，可撞墙/举盾反制触发过载短路硬直）
        if (surgeCooldown <= 0 && distSq >= 49.0D && distSq <= 676.0D) {
            candidates.add(STATE_THUNDER_SURGE);
            candidates.add(STATE_THUNDER_SURGE);
        }
        // 6. 连锁雷球 -> 浮游带电雷矿（3 枚可提前射爆的 8 秒雷矿）
        if (orbCooldown <= 0 && distSq <= 784.0D && activeOrbs.size() <= 3) {
            candidates.add(STATE_CHAIN_ORB);
            candidates.add(STATE_CHAIN_ORB);
        }
        // 7. 导电雷柱（召唤 3 根海晶金柱链接增幅雷电；击碎或引诱雷霆奔涌撞碎触发 2.5s 逆向过载硬直 +30% 承伤）
        if (pylonCooldown <= 0 && activePylons.isEmpty() && distSq <= 576.0D) {
            candidates.add(STATE_LIGHTNING_PYLONS);
            candidates.add(STATE_LIGHTNING_PYLONS);
            candidates.add(STATE_LIGHTNING_PYLONS);
        }
        // 8. 漩涡雷噬（2.2s 水雷漩涡牵引 -> 强力雷牙啃咬，可外逃或顺流举盾反制 2.0s 硬直）
        if (maelstromCooldown <= 0 && distSq <= 225.0D) {
            candidates.add(STATE_MAELSTROM_PULL);
            candidates.add(STATE_MAELSTROM_PULL);
        }

        if (candidates.isEmpty()) {
            return;
        }

        int chosen = candidates.get(this.random.nextInt(candidates.size()));
        switch (chosen) {
            case STATE_EEL_DISCHARGE -> {
                startAction(STATE_EEL_DISCHARGE);
                eelCooldown = isPhaseTwo() ? 115 : 155;
                emitSpeechBubble(
                        isPhaseTwo() ? "万伏怒流，荡尽海域——高压放电！" : "深渊雷鳞，周身导电——退避三舍！",
                        75
                );
            }
            case STATE_TAIL_WHIP -> {
                startAction(STATE_TAIL_WHIP);
                tailCooldown = isPhaseTwo() ? 75 : 105;
            }
            case STATE_LIGHTNING_BREATH -> {
                Vec3 mouth = getMouthPos();
                Vec3 aim = target.getEyePosition().subtract(mouth);
                lockedBeamDir = aim.lengthSqr() > 1e-4 ? aim.normalize() : this.getLookAngle();
                startAction(STATE_LIGHTNING_BREATH);
                breathCooldown = isPhaseTwo() ? 120 : 165;
            }
            case STATE_STORM_CALL -> {
                prepareStormTargets(target);
                startAction(STATE_STORM_CALL);
                stormCooldown = isPhaseTwo() ? 175 : 235;
                emitSpeechBubble(
                        isPhaseTwo() ? "狂澜覆天，五雷齐诛——无可遁逃！" : "苍穹借雷，归于沧溟——天雷召临！",
                        75
                );
            }
            case STATE_THUNDER_SURGE -> {
                Vec3 to = target.getEyePosition().subtract(this.getEyePosition());
                this.surgeDir = to.lengthSqr() > 1e-4 ? to.normalize() : this.getLookAngle();
                startAction(STATE_THUNDER_SURGE);
                surgeCooldown = isPhaseTwo() ? 140 : 185;
            }
            case STATE_CHAIN_ORB -> {
                startAction(STATE_CHAIN_ORB);
                orbCooldown = isPhaseTwo() ? 120 : 160;
            }
            case STATE_LIGHTNING_PYLONS -> {
                startAction(STATE_LIGHTNING_PYLONS);
                pylonCooldown = isPhaseTwo() ? 240 : 300;
            }
            case STATE_MAELSTROM_PULL -> {
                startAction(STATE_MAELSTROM_PULL);
                maelstromCooldown = isPhaseTwo() ? 175 : 230;
            }
        }
    }

    private void steerOrbitTarget(LivingEntity target) {
        boolean inWater = this.isInWater();
        double slowFactor = this.recoverySlowTicks > 0 ? 0.55D : 1.0D;
        // 适中的盘旋速度与轨道半径，让水下近战与反制交锋更有互动感
        orbitAngle += (inWater ? (isPhaseTwo() ? 0.056F : 0.046F) : (isPhaseTwo() ? 0.042F : 0.032F)) * (float) slowFactor;
        double desiredRadius = inWater ? 8.8D : 8.5D;
        double desiredY = target.getY() + (target.isInWater() ? 0.9D : 2.2D) + Math.sin(this.tickCount * 0.10D) * 0.75D;
        Vec3 goal = new Vec3(
                target.getX() + Math.cos(orbitAngle) * desiredRadius,
                desiredY,
                target.getZ() + Math.sin(orbitAngle) * desiredRadius
        );
        Vec3 diff = goal.subtract(this.position());
        double len = diff.length();
        if (len > 0.4D) {
            double maxSpeed = (inWater
                    ? (isPhaseTwo() ? WATER_P2_SPEED : WATER_CRUISE_SPEED)
                    : (isPhaseTwo() ? AIR_P2_SPEED : AIR_CRUISE_SPEED)) * slowFactor;
            double speed = Math.min(maxSpeed, len * (inWater ? 0.19D : 0.14D));
            Vec3 desiredVel = diff.normalize().scale(speed);
            double blend = inWater ? 0.30D : 0.24D;
            this.setDeltaMovement(this.getDeltaMovement().lerp(desiredVel, blend));
        }
    }

    private void faceTargetSmooth(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        float targetYaw = (float) (Mth.atan2(dz, dx) * (180.0D / Math.PI)) - 90.0F;
        this.setYRot(Mth.rotLerp(0.18F, this.getYRot(), targetYaw));
        this.yBodyRot = this.getYRot();
        this.yHeadRot = this.getYRot();
        this.getLookControl().setLookAt(target, 28.0F, 28.0F);
    }

    private void startAction(int state) {
        this.setActionState(state);
        this.actionTimer = 0;
        this.actionFired = false;
        this.hitThisAction.clear();
        this.breathHitTick.clear();
    }

    private void endAction(int cd) {
        int prevState = getActionState();
        this.setActionState(STATE_SWIM);
        this.actionTimer = 0;
        this.actionFired = false;
        this.hitThisAction.clear();
        this.breathHitTick.clear();
        this.actionCooldown = isPhaseTwo() ? Math.max(18, (int) (cd * 0.78F)) : cd;
        if (prevState != STATE_SWIM && prevState != STATE_STUNNED) {
            this.recoverySlowTicks = 14; // 技能后摇短暂缓游窗口，方便近战反打
        }
    }

    private void handleActiveAction(LivingEntity target) {
        actionTimer++;
        int state = getActionState();

        if (state == STATE_LIGHTNING_BREATH) {
            // 嘴部持续喷吐冰白雷电龙息！
            this.setDeltaMovement(this.getDeltaMovement().scale(0.76D));
            Vec3 mouth = getMouthPos();
            if (actionTimer == 1) {
                this.level().playSound(null, mouth.x, mouth.y, mouth.z,
                        SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.5F, 1.15F);
            }
            if (actionTimer <= 13) {
                // 张口吸气蓄能，锁定初始瞄准方向
                Vec3 aim = target.getEyePosition().subtract(mouth);
                if (aim.lengthSqr() > 1e-4) {
                    lockedBeamDir = lockedBeamDir.lerp(aim.normalize(), 0.25D).normalize();
                }
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, mouth.x, mouth.y, mouth.z,
                            9, 0.50, 0.50, 0.50, 0.10);
                    sl.sendParticles(ParticleTypes.END_ROD, mouth.x, mouth.y, mouth.z,
                            4, 0.30, 0.30, 0.30, 0.03);
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mouth.x, mouth.y, mouth.z,
                            3, 0.25, 0.25, 0.25, 0.02);
                }
            } else if (actionTimer <= 36) {
                // 持续 1.15s 喷吐雷电龙息锥，缓慢扫射追踪玩家（可横移/下潜躲避）
                Vec3 aim = target.getEyePosition().subtract(mouth);
                if (aim.lengthSqr() > 1e-4) {
                    lockedBeamDir = lockedBeamDir.lerp(aim.normalize(), isPhaseTwo() ? 0.10D : 0.075D).normalize();
                }
                if (actionTimer == 14 || actionTimer == 22 || actionTimer == 30) {
                    this.level().playSound(null, mouth.x, mouth.y, mouth.z,
                            SoundEvents.ENDER_DRAGON_SHOOT, SoundSource.HOSTILE, 1.5F, 1.25F);
                    this.level().playSound(null, mouth.x, mouth.y, mouth.z,
                            SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.1F, 1.45F);
                }
                fireDragonBreathTick(mouth);
            }
            if (actionTimer >= 40) {
                endAction(30);
            }
        } else if (state == STATE_EEL_DISCHARGE) {
            // 电鳗式 360° 周身高压放电！
            this.setDeltaMovement(this.getDeltaMovement().scale(0.74D));
            double dischargeRadius = this.isInWater() ? 11.5D : 8.5D;
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.7F, 1.45F);
            }
            if (actionTimer <= 12) {
                // 蓄电预警环 + 龙身缠绕电弧
                if (this.level() instanceof ServerLevel sl) {
                    double ringR = dischargeRadius * (actionTimer / 12.0D);
                    for (int i = 0; i < 20; i++) {
                        double a = (Math.PI * 2.0 * i) / 20.0 + actionTimer * 0.18;
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                this.getX() + Math.cos(a) * ringR, this.getY() + 1.4, this.getZ() + Math.sin(a) * ringR,
                                1, 0.06, 0.15, 0.06, 0.03);
                    }
                    sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.6, this.getZ(),
                            5, 1.8, 0.9, 1.8, 0.06);
                }
            } else if (actionTimer <= 28) {
                if (actionTimer == 13 || actionTimer == 22) {
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 2.0F, 1.25F);
                }
                if ((actionTimer - 13) % 3 == 0) {
                    performEelDischargePulse(dischargeRadius, actionTimer >= 22);
                }
            }
            if (actionTimer >= 34) {
                endAction(28);
            }
        } else if (state == STATE_STORM_CALL) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.72D));
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.8F, 0.62F);
            }
            // 0..18 tick 地面/水面发光预警雷环
            if (actionTimer < 20 && this.level() instanceof ServerLevel sl) {
                for (Vec3 pt : stormTargets) {
                    for (int i = 0; i < 10; i++) {
                        double a = (Math.PI * 2.0 * i) / 10.0 + actionTimer * 0.2;
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                                pt.x + Math.cos(a) * 2.3, pt.y + 0.25, pt.z + Math.sin(a) * 2.3,
                                1, 0.0, 0.08, 0.0, 0.02);
                    }
                    if (actionTimer % 4 == 0) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pt.x, pt.y + 0.3, pt.z, 2, 0.5, 0.1, 0.5, 0.01);
                    }
                }
            }
            if (actionTimer == 20 && !actionFired) {
                actionFired = true;
                triggerStormStrikes();
            }
            if (actionTimer >= 34) {
                endAction(30);
            }
        } else if (state == STATE_THUNDER_SURGE) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 1.8F, 0.78F);
            }
            if (actionTimer <= 10) {
                // 后退蓄势并更新方向
                Vec3 to = target.getEyePosition().subtract(this.getEyePosition());
                if (to.lengthSqr() > 1e-4) surgeDir = to.normalize();
                this.setDeltaMovement(surgeDir.scale(-0.22D));
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.4, this.getZ(),
                            6, 0.9, 0.6, 0.9, 0.08);
                }
            } else if (actionTimer <= 20) {
                // 高速带电冲刺！（水下突刺更加迅猛；撞墙或遭面向举盾格挡会触发过载短路硬直）
                double surgeSpd = this.isInWater()
                        ? (isPhaseTwo() ? 1.80D : 1.60D)
                        : (isPhaseTwo() ? 1.55D : 1.35D);
                this.setDeltaMovement(surgeDir.scale(surgeSpd));
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.4, this.getZ(),
                            10, 1.2, 0.8, 1.2, 0.12);
                    sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.2, this.getZ(),
                            3, 0.7, 0.5, 0.7, 0.04);
                }
                AABB hitBox = this.getBoundingBox().inflate(1.3D);
                for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                        e -> e != this && e.isAlive() && !hitThisAction.contains(e.getUUID()))) {
                    hitThisAction.add(victim.getUUID());
                    if (victim instanceof Player player && isPlayerBlockingFacingThis(player)) {
                        player.getUseItem().hurtAndBreak(6, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                        this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                                SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.5F, 0.85F);
                        enterOverloadStun(true);
                        return;
                    }
                    victim.hurt(this.damageSources().lightningBolt(), 10.0F);
                    victim.push(surgeDir.x * 0.9D, 0.38D, surgeDir.z * 0.9D);
                    victim.hurtMarked = true;
                    applyThunderStun(victim);
                }
                if (checkSurgePylonCrash()) {
                    return;
                }
                if ((actionTimer >= 12 && this.horizontalCollision) || isSolidBlockAhead(surgeDir)) {
                    enterOverloadStun(false);
                    return;
                }
            }
            if (actionTimer >= 26) {
                endAction(26);
            }
        } else if (state == STATE_STUNNED) {
            // 过载短路硬直：停止游动与冲势，持续爆出电弧与黑烟，承受 +25%/+30% 伤害
            this.setDeltaMovement(Vec3.ZERO);
            if (this.level() instanceof ServerLevel sl && actionTimer % 2 == 0) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5, this.getZ(),
                        8, 1.25, 0.85, 1.25, 0.08);
                sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.6, this.getZ(),
                        5, 1.0, 0.75, 1.0, 0.03);
            }
            if (actionTimer == 14 || actionTimer == 28) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 0.9F, 1.55F);
            }
            if (actionTimer >= this.stunDurationTicks) {
                endAction(24);
            }
        } else if (state == STATE_TAIL_WHIP) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.7D));
            if (actionTimer == 11 && !actionFired) {
                actionFired = true;
                performTailWhip();
            }
            if (actionTimer >= 22) {
                endAction(26);
            }
        } else if (state == STATE_CHAIN_ORB) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.8D));
            if (actionTimer == 10 && !actionFired) {
                actionFired = true;
                launchThunderOrbs(target);
            }
            if (actionTimer >= 18) {
                endAction(24);
            }
        } else if (state == STATE_LIGHTNING_PYLONS) {
            this.setDeltaMovement(this.getDeltaMovement().scale(0.75D));
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.BEACON_ACTIVATE, SoundSource.HOSTILE, 1.8F, 1.25F);
                emitSpeechBubble("海晶雷柱，列阵充能——雷霆威势将随柱倍增！", 80);
            }
            if (actionTimer < 16 && actionTimer % 3 == 0 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.6D, this.getZ(), 14, 1.6, 0.9, 1.6, 0.08);
                sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.8D, this.getZ(), 6, 1.2, 0.8, 1.2, 0.04);
            }
            if (actionTimer == 16 && !actionFired) {
                actionFired = true;
                summonLightningPylons(target);
            }
            if (actionTimer >= 28) {
                endAction(26);
            }
        } else if (state == STATE_MAELSTROM_PULL) {
            handleMaelstromPull(target);
        } else {
            endAction(20);
        }
    }

    private Vec3 getMouthPos() {
        Vec3 fwd = Vec3.directionFromRotation(0.0F, this.getYRot()).normalize();
        // 匹配 v4 两段昂扬拱颈的龙口前端位置
        return this.position().add(fwd.scale(3.35D)).add(0.0D, 2.05D, 0.0D);
    }

    /**
     * 嘴部持续喷吐冰白雷电龙息锥：兼具龙息喷流视觉、持续灼电伤害与雷电麻痹僵直
     */
    private void fireDragonBreathTick(Vec3 origin) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        double range = 17.0D;
        Vec3 dir = lockedBeamDir;
        // 计算垂直于喷吐方向的两个正交基向量以构造扩张龙息锥
        Vec3 upRef = Math.abs(dir.y) > 0.92 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 right = dir.cross(upRef).normalize();
        Vec3 up = right.cross(dir).normalize();

        for (double d = 0.7; d <= range; d += 0.75) {
            double progress = d / range;
            double coneR = 0.35D + progress * 1.85D;
            Vec3 center = origin.add(dir.scale(d));

            // 中心核心锯齿电弧
            double jx = (this.random.nextDouble() - 0.5) * 0.42;
            double jy = (this.random.nextDouble() - 0.5) * 0.42;
            double jz = (this.random.nextDouble() - 0.5) * 0.42;
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x + jx, center.y + jy, center.z + jz,
                    2, 0.08, 0.08, 0.08, 0.05);

            // 螺旋翻涌的冰白龙息雾流（海晶冰光 + 龙息粒子）
            double swirlA = d * 1.3 + this.tickCount * 0.65;
            Vec3 ringOff = right.scale(Math.cos(swirlA) * coneR * 0.65)
                    .add(up.scale(Math.sin(swirlA) * coneR * 0.65));
            Vec3 plume = center.add(ringOff);
            sl.sendParticles(ParticleTypes.END_ROD, plume.x, plume.y, plume.z, 1, 0.06, 0.06, 0.06, 0.02);
            if (((int) (d * 2)) % 2 == 0) {
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, plume.x, plume.y, plume.z, 1, 0.10, 0.10, 0.10, 0.03);
            }
            if (((int) (d * 2)) % 3 == 0) {
                sl.sendParticles(this.isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.CLOUD,
                        center.x, center.y, center.z, 1, coneR * 0.35, coneR * 0.35, coneR * 0.35, 0.02);
            }

            // 锥形龙息命中检测（每目标每 6 tick 结算一次持续吐息伤害，首次命中施加麻痹僵直）
            AABB box = new AABB(center, center).inflate(coneR * 0.72D);
            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != this && e.isAlive())) {
                int lastHit = breathHitTick.getOrDefault(victim.getUUID(), -9999);
                if (this.tickCount - lastHit >= 6) {
                    breathHitTick.put(victim.getUUID(), this.tickCount);
                    float dmg = (isPhaseTwo() ? 5.5F : 4.5F) * getPylonDamageMult();
                    victim.hurt(this.damageSources().lightningBolt(), dmg);
                    applyThunderStun(victim);
                }
            }
        }
    }

    /**
     * 电鳗式 360° 周身高压放电：从头身尾向四周放射锯齿闪电触须（水下范围与导电伤害提升）
     */
    private void performEelDischargePulse(double radius, boolean secondWave) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        Vec3 center = this.position().add(0.0D, 1.5D, 0.0D);
        int rays = isPhaseTwo() ? 12 : 9;
        for (int r = 0; r < rays; r++) {
            double yaw = (Math.PI * 2.0 * r) / rays + (this.random.nextDouble() - 0.5) * 0.35;
            double pitch = (this.random.nextDouble() - 0.5) * 0.55;
            Vec3 rayDir = new Vec3(Math.cos(yaw) * Math.cos(pitch), Math.sin(pitch), Math.sin(yaw) * Math.cos(pitch));
            Vec3 cur = center;
            int steps = (int) (radius / 0.85D);
            for (int s = 1; s <= steps; s++) {
                Vec3 next = center.add(rayDir.scale(s * 0.85D)).add(
                        (this.random.nextDouble() - 0.5) * 0.55,
                        (this.random.nextDouble() - 0.5) * 0.45,
                        (this.random.nextDouble() - 0.5) * 0.55
                );
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, next.x, next.y, next.z, 2, 0.05, 0.05, 0.05, 0.04);
                if (s % 3 == 0) {
                    sl.sendParticles(ParticleTypes.END_ROD, next.x, next.y, next.z, 1, 0.04, 0.04, 0.04, 0.01);
                }
                cur = next;
            }
            if (this.isInWater()) {
                sl.sendParticles(ParticleTypes.BUBBLE_POP, cur.x, cur.y, cur.z, 2, 0.25, 0.25, 0.25, 0.04);
            }
        }

        AABB field = new AABB(center, center).inflate(radius, 4.5D, radius);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, field,
                e -> e != this && e.isAlive())) {
            if (victim.distanceToSqr(center) > radius * radius) continue;
            if (!secondWave && !hitThisAction.contains(victim.getUUID())) {
                hitThisAction.add(victim.getUUID());
                float dmg = (isPhaseTwo() ? 10.0F : 8.5F) * (victim.isInWater() ? 1.25F : 1.0F) * getPylonDamageMult();
                victim.hurt(this.damageSources().lightningBolt(), dmg);
                applyThunderStun(victim);
                Vec3 push = victim.position().subtract(this.position());
                Vec3 flat = new Vec3(push.x, 0.0D, push.z);
                if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
                victim.push(flat.x * 0.65D, 0.25D, flat.z * 0.65D);
                victim.hurtMarked = true;
            } else if (secondWave && victim.distanceToSqr(center) <= (radius * 0.65D) * (radius * 0.65D)) {
                // 第二波持续留在近身范围内会受到余电电击
                victim.hurt(this.damageSources().lightningBolt(), 3.0F);
                applyThunderStun(victim);
            }
        }
    }

    private void prepareStormTargets(LivingEntity target) {
        stormTargets.clear();
        if (!(this.level() instanceof ServerLevel sl)) return;
        int count = isPhaseTwo() ? 5 : 3;
        // 第一发瞄准玩家脚下预测位，其余环形散布
        stormTargets.add(snapToSurface(sl, target.getX() + target.getDeltaMovement().x * 8.0, target.getZ() + target.getDeltaMovement().z * 8.0, target.getY()));
        for (int i = 1; i < count; i++) {
            double ang = (Math.PI * 2.0 * (i - 1)) / (count - 1) + this.random.nextDouble() * 0.6;
            double r = 3.8 + this.random.nextDouble() * 3.5;
            stormTargets.add(snapToSurface(sl, target.getX() + Math.cos(ang) * r, target.getZ() + Math.sin(ang) * r, target.getY()));
        }
    }

    private Vec3 snapToSurface(ServerLevel sl, double x, double z, double fallbackY) {
        int hy = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        double y = Math.abs(hy - fallbackY) <= 8.0 ? hy : fallbackY;
        return new Vec3(x, y, z);
    }

    private void triggerStormStrikes() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        for (Vec3 pt : stormTargets) {
            // 纯视觉落雷（绝不点燃方块或烧毁掉落物）
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt != null) {
                bolt.moveTo(pt.x, pt.y, pt.z);
                bolt.setVisualOnly(true);
                sl.addFreshEntity(bolt);
            }
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y + 0.6, pt.z, 24, 1.4, 0.8, 1.4, 0.16);
            AABB box = new AABB(pt.x - 2.6, pt.y - 1.5, pt.z - 2.6, pt.x + 2.6, pt.y + 3.5, pt.z + 2.6);
            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != this && e.isAlive())) {
                victim.hurt(this.damageSources().lightningBolt(), 10.0F * getPylonDamageMult());
                applyThunderStun(victim);
            }
        }
    }

    private void performTailWhip() {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.TRIDENT_RIPTIDE_2, SoundSource.HOSTILE, 1.6F, 0.72F);
        if (this.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 32; i++) {
                double a = (Math.PI * 2.0 * i) / 32.0;
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                        this.getX() + Math.cos(a) * 5.0, this.getY() + 1.2, this.getZ() + Math.sin(a) * 5.0,
                        2, 0.15, 0.2, 0.15, 0.08);
                sl.sendParticles(ParticleTypes.SPLASH,
                        this.getX() + Math.cos(a) * 4.2, this.getY() + 1.0, this.getZ() + Math.sin(a) * 4.2,
                        2, 0.2, 0.2, 0.2, 0.05);
            }
        }
        AABB box = this.getBoundingBox().inflate(4.4D, 1.6D, 4.4D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive())) {
            victim.hurt(this.damageSources().mobAttack(this), 9.0F);
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 flat = new Vec3(kb.x, 0, kb.z);
            if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
            victim.push(flat.x * 1.05D, 0.42D, flat.z * 1.05D);
            victim.hurtMarked = true;
        }
    }

    private boolean isPlayerBlockingFacingThis(Player player) {
        if (!player.isBlocking()) {
            return false;
        }
        Vec3 look = player.getViewVector(1.0F);
        Vec3 toBoss = this.getEyePosition().subtract(player.getEyePosition());
        Vec3 flatLook = new Vec3(look.x, 0.0D, look.z);
        Vec3 flatToBoss = new Vec3(toBoss.x, 0.0D, toBoss.z);
        if (flatLook.lengthSqr() < 1e-4 || flatToBoss.lengthSqr() < 1e-4) {
            return true;
        }
        return flatLook.normalize().dot(flatToBoss.normalize()) > 0.15D
                || look.normalize().dot(toBoss.normalize()) > 0.15D;
    }

    private boolean isSolidBlockAhead(Vec3 dir) {
        Vec3 center = this.position().add(0.0D, 1.35D, 0.0D);
        double[] probeDists = {1.75D, 2.30D};
        double[] yOffsets = {0.0D, 0.55D};
        for (double d : probeDists) {
            for (double yo : yOffsets) {
                Vec3 probe = center.add(dir.scale(d)).add(0.0D, yo, 0.0D);
                BlockPos bp = BlockPos.containing(probe);
                if (!this.level().getBlockState(bp).getCollisionShape(this.level(), bp).isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }

    private float getPylonDamageMult() {
        return this.activePylons.isEmpty() ? 1.0F : 1.20F;
    }

    private void summonLightningPylons(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        cleanupLightningPylons();

        int count = 3;
        double baseAngle = this.random.nextDouble() * Math.PI * 2.0D;
        Vec3 anchor = target != null ? this.position().lerp(target.position(), 0.35D) : this.position();
        for (int i = 0; i < count; i++) {
            double ang = baseAngle + (Math.PI * 2.0D * i) / count;
            double dist = 6.5D + this.random.nextDouble() * 2.5D;
            double px = anchor.x + Math.cos(ang) * dist;
            double pz = anchor.z + Math.sin(ang) * dist;
            double py = anchor.y + 0.5D;
            Vec3 pos = new Vec3(px, py, pz);

            UUID coreId = spawnPylonBlockDisplay(sl, pos, Blocks.SEA_LANTERN.defaultBlockState(),
                    new Transformation(new Vector3f(-0.32F, -0.2F, -0.32F), new Quaternionf(),
                            new Vector3f(0.64F, 2.1F, 0.64F), new Quaternionf()));
            UUID capId = spawnPylonBlockDisplay(sl, pos, Blocks.GOLD_BLOCK.defaultBlockState(),
                    new Transformation(new Vector3f(-0.46F, -0.45F, -0.46F), Axis.YP.rotationDegrees(45.0F),
                            new Vector3f(0.92F, 0.42F, 0.92F), new Quaternionf()));

            activePylons.add(new LightningPylon(pos, coreId, capId));
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, py + 1.0D, pz, 24, 0.55, 1.0, 0.55, 0.14);
            sl.sendParticles(ParticleTypes.END_ROD, px, py + 1.2D, pz, 12, 0.45, 0.85, 0.45, 0.06);
        }

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.5F, 1.35F);
        sendActionBarNearby(Component.literal("⚡ 3 根导电雷柱已展开！近战/射击击碎或引诱雷霆冲锋撞碎可引发 2.5s 逆向过载硬直！")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
    }

    private static UUID spawnPylonBlockDisplay(ServerLevel sl, Vec3 pos, BlockState state, Transformation trans) {
        Display.BlockDisplay display = EntityType.BLOCK_DISPLAY.create(sl);
        if (display == null) return null;
        display.setPos(pos.x, pos.y, pos.z);
        display.setNoGravity(true);
        display.setInvulnerable(true);
        display.noPhysics = true;
        CompoundTag tag = display.saveWithoutId(new CompoundTag());
        tag.put(Display.BlockDisplay.TAG_BLOCK_STATE, NbtUtils.writeBlockState(state));
        Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, trans)
                .result()
                .ifPresent(encoded -> tag.put(Display.TAG_TRANSFORMATION, encoded));
        tag.putFloat(Display.TAG_VIEW_RANGE, 1.6F);
        CompoundTag bright = new CompoundTag();
        bright.putInt("block", 15);
        bright.putInt("sky", 15);
        tag.put(Display.TAG_BRIGHTNESS, bright);
        display.load(tag);
        sl.addFreshEntity(display);
        return display.getUUID();
    }

    private void tickLightningPylons() {
        if (activePylons.isEmpty() || !(this.level() instanceof ServerLevel sl)) return;
        Vec3 bossCenter = this.position().add(0.0D, 1.5D, 0.0D);
        Iterator<LightningPylon> it = activePylons.iterator();
        while (it.hasNext()) {
            LightningPylon pylon = it.next();
            pylon.life--;
            if (pylon.hitIcd > 0) pylon.hitIcd--;

            Vec3 center = pylon.pos.add(0.0D, 0.95D, 0.0D);

            // 1. 导电电弧链接雷柱与 Boss
            if (this.tickCount % 4 == 0) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 3, 0.4, 0.85, 0.4, 0.04);
                for (int s = 1; s <= 7; s++) {
                    Vec3 pt = center.lerp(bossCenter, s / 7.0D).add(
                            (this.random.nextDouble() - 0.5D) * 0.25D,
                            (this.random.nextDouble() - 0.5D) * 0.25D,
                            (this.random.nextDouble() - 0.5D) * 0.25D);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 1, 0.03, 0.03, 0.03, 0.02);
                    if (s % 2 == 0) {
                        sl.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 1, 0.02, 0.02, 0.02, 0.0);
                    }
                }
            }

            // 2. 投射物 1 击击碎（1.4 格内）
            List<Projectile> projHits = sl.getEntitiesOfClass(Projectile.class,
                    new AABB(center, center).inflate(1.4D),
                    p -> p.isAlive() && p.getOwner() != this);
            if (!projHits.isEmpty()) {
                projHits.get(0).discard();
                shatterPylonAndOverload(sl, pylon, false);
                it.remove();
                continue;
            }

            // 3. 玩家近战挥砍击碎（3.5 格内面向雷柱，2 击击碎）
            if (pylon.hitIcd <= 0) {
                for (Player p : sl.getEntitiesOfClass(Player.class, new AABB(center, center).inflate(3.5D),
                        pl -> pl.isAlive() && !pl.isSpectator() && pl.swinging)) {
                    Vec3 toPylon = center.subtract(p.getEyePosition());
                    if (toPylon.lengthSqr() <= 3.5D * 3.5D && toPylon.lengthSqr() > 1e-4
                            && p.getViewVector(1.0F).normalize().dot(toPylon.normalize()) > 0.35D) {
                        pylon.hitsRemaining--;
                        pylon.hitIcd = 6;
                        sl.playSound(null, center.x, center.y, center.z,
                                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.4F, 1.35F);
                        sl.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 12, 0.4, 0.6, 0.4, 0.14);
                        break;
                    }
                }
                if (pylon.hitsRemaining <= 0) {
                    shatterPylonAndOverload(sl, pylon, false);
                    it.remove();
                    continue;
                }
            }

            if (pylon.life <= 0) {
                discardPylonDisplays(sl, pylon);
                it.remove();
            }
        }
    }

    private boolean checkSurgePylonCrash() {
        if (activePylons.isEmpty() || !(this.level() instanceof ServerLevel sl)) return false;
        Vec3 bossCenter = this.position().add(0.0D, 1.3D, 0.0D);
        Iterator<LightningPylon> it = activePylons.iterator();
        while (it.hasNext()) {
            LightningPylon pylon = it.next();
            Vec3 center = pylon.pos.add(0.0D, 0.95D, 0.0D);
            if (center.distanceToSqr(bossCenter) <= 2.8D * 2.8D) {
                shatterPylonAndOverload(sl, pylon, true);
                it.remove();
                return true;
            }
        }
        return false;
    }

    private void shatterPylonAndOverload(ServerLevel sl, LightningPylon pylon, boolean surgeCrash) {
        Vec3 center = pylon.pos.add(0.0D, 0.95D, 0.0D);
        Vec3 bossCenter = this.position().add(0.0D, 1.5D, 0.0D);
        discardPylonDisplays(sl, pylon);

        sl.playSound(null, center.x, center.y, center.z,
                SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.8F, 0.85F);
        sl.playSound(null, center.x, center.y, center.z,
                SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.8F, 1.5F);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y, center.z, 36, 0.9, 1.2, 0.9, 0.22);
        sl.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 20, 0.7, 1.0, 0.7, 0.14);

        // 逆向过载电弧回传轰击 Boss
        for (int s = 0; s <= 12; s++) {
            Vec3 pt = center.lerp(bossCenter, s / 12.0D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 3, 0.15, 0.15, 0.15, 0.06);
            sl.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 2, 0.1, 0.1, 0.1, 0.03);
        }

        this.stunDurationTicks = PYLON_OVERLOAD_STUN_TICKS; // 2.5s
        this.stunDamageMult = 1.30F;                        // +30% 承伤
        startAction(STATE_STUNNED);
        this.setDeltaMovement(Vec3.ZERO);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, bossCenter.x, bossCenter.y, bossCenter.z, 40, 1.6, 1.1, 1.6, 0.2);

        sendActionBarNearby(Component.literal(
                surgeCrash
                        ? "⚡ 引诱雷霆冲锋撞碎雷柱！逆向过载硬直 2.5s（承受伤害 +30%）！"
                        : "⚡ 导电雷柱击碎引发逆向过载！雷鳞守卫者硬直 2.5s（承受伤害 +30%）！"
        ).withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        emitSpeechBubble("雷柱逆流……！竟敢反震吾之龙鳞！", 80);
    }

    private static void discardPylonDisplays(ServerLevel sl, LightningPylon pylon) {
        if (pylon.coreDisplayUuid != null) {
            Entity e = sl.getEntity(pylon.coreDisplayUuid);
            if (e != null) e.discard();
            pylon.coreDisplayUuid = null;
        }
        if (pylon.capDisplayUuid != null) {
            Entity e = sl.getEntity(pylon.capDisplayUuid);
            if (e != null) e.discard();
            pylon.capDisplayUuid = null;
        }
    }

    private void cleanupLightningPylons() {
        if (this.level() instanceof ServerLevel sl) {
            for (LightningPylon pylon : activePylons) {
                discardPylonDisplays(sl, pylon);
            }
        }
        activePylons.clear();
    }

    private void handleMaelstromPull(LivingEntity target) {
        this.setDeltaMovement(this.getDeltaMovement().scale(0.70D));
        Vec3 center = this.position().add(0.0D, 1.4D, 0.0D);

        if (actionTimer == 1) {
            this.level().playSound(null, center.x, center.y, center.z,
                    SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.HOSTILE, 1.8F, 0.68F);
            emitSpeechBubble("涡流卷海——尽数坠入雷霆之口吧！", 80);
            sendActionBarNearby(Component.literal("⚡ 雷鳞守卫者掀起漩涡吸力！远离漩涡或顺势正面举盾格挡雷牙啃咬！")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
        }

        // Ticks 1..44 (2.2s): 持续旋涡吸力牵引 <= 14 格内玩家
        if (actionTimer <= 44) {
            if (this.level() instanceof ServerLevel sl && actionTimer % 2 == 0) {
                double ringR = 12.0D - (actionTimer / 44.0D) * 8.5D;
                for (int i = 0; i < 16; i++) {
                    double a = (Math.PI * 2.0D * i) / 16.0D + actionTimer * 0.25D;
                    double px = center.x + Math.cos(a) * ringR;
                    double pz = center.z + Math.sin(a) * ringR;
                    sl.sendParticles(this.isInWater() ? ParticleTypes.BUBBLE : ParticleTypes.SPLASH,
                            px, center.y, pz, 2, 0.15, 0.25, 0.15, 0.04);
                    if (i % 2 == 0) {
                        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, px, center.y + 0.3D, pz, 1, 0.1, 0.15, 0.1, 0.03);
                    }
                }
                if (actionTimer >= 36) {
                    Vec3 mouth = getMouthPos();
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mouth.x, mouth.y, mouth.z, 6, 0.45, 0.45, 0.45, 0.04);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, mouth.x, mouth.y, mouth.z, 8, 0.55, 0.55, 0.55, 0.08);
                }
            }
            if (actionTimer == 36) {
                this.level().playSound(null, center.x, center.y, center.z,
                        SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.5F, 1.25F);
            }

            AABB pullBox = new AABB(center, center).inflate(14.0D, 8.0D, 14.0D);
            for (Player p : this.level().getEntitiesOfClass(Player.class, pullBox,
                    pl -> pl.isAlive() && !pl.isCreative() && !pl.isSpectator())) {
                Vec3 toBoss = center.subtract(p.position().add(0.0D, 0.8D, 0.0D));
                double dist = toBoss.length();
                if (dist > 2.2D && dist <= 14.0D) {
                    double strength = p.isInWater() ? 0.095D : 0.075D;
                    Vec3 pull = toBoss.normalize().scale(strength);
                    p.push(pull.x, pull.y * 0.55D, pull.z);
                    p.hurtMarked = true;
                }
            }
            return;
        }

        // Tick 45: 强力雷牙啃咬（正面举盾格挡触发 2.0s 硬直）
        if (actionTimer == 45 && !actionFired) {
            actionFired = true;
            Vec3 mouth = getMouthPos();
            this.level().playSound(null, mouth.x, mouth.y, mouth.z,
                    SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.8F, 0.92F);
            this.level().playSound(null, mouth.x, mouth.y, mouth.z,
                    SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 1.6F, 0.72F);

            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, mouth.x, mouth.y, mouth.z, 32, 1.4, 1.0, 1.4, 0.18);
                sl.sendParticles(ParticleTypes.END_ROD, mouth.x, mouth.y, mouth.z, 16, 1.1, 0.9, 1.1, 0.10);
            }

            AABB biteBox = new AABB(mouth, mouth).inflate(4.6D, 3.0D, 4.6D);
            boolean blocked = false;
            float dmg = (isPhaseTwo() ? 16.0F : 13.0F) * getPylonDamageMult();
            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, biteBox,
                    e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                if (victim instanceof Player player && isPlayerBlockingFacingThis(player)) {
                    player.getUseItem().hurtAndBreak(6, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                    this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.6F, 0.85F);
                    blocked = true;
                    continue;
                }
                victim.hurt(this.damageSources().lightningBolt(), dmg);
                applyThunderStun(victim);
                Vec3 away = victim.position().subtract(this.position());
                Vec3 flat = new Vec3(away.x, 0.0D, away.z);
                if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
                victim.push(flat.x * 0.95D, 0.35D, flat.z * 0.95D);
                victim.hurtMarked = true;
            }
            if (blocked) {
                enterOverloadStun(true);
                return;
            }
        }

        if (actionTimer >= 56) {
            endAction(30);
        }
    }

    private void enterOverloadStun(boolean shielded) {
        this.stunDurationTicks = OVERLOAD_STUN_TICKS;
        this.stunDamageMult = 1.25F;
        startAction(STATE_STUNNED);
        this.setDeltaMovement(Vec3.ZERO);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.7F, 0.72F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.4F, 1.65F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, this.getX(), this.getY() + 1.5, this.getZ(),
                    34, 1.5, 1.0, 1.5, 0.18);
            sl.sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY() + 1.5, this.getZ(),
                    20, 1.2, 0.9, 1.2, 0.06);
        }
        sendActionBarNearby(Component.literal(
                shielded
                        ? "⚡ 精准格挡引发雷鳞过载短路！虚弱硬直 2.0s（承受伤害 +25%）"
                        : "⚡ 猛烈撞击引发雷鳞过载短路！虚弱硬直 2.0s（承受伤害 +25%）"
        ).withStyle(ChatFormatting.YELLOW));
        emitSpeechBubble(
                shielded ? "鳞甲电流逆流……凡铁竟能阻吾雷潮？！" : "雷脉过载短路……深渊岂会折于顽石！",
                75
        );
    }

    private void launchThunderOrbs(LivingEntity target) {
        Vec3 mouth = getMouthPos();
        Vec3 baseDir = target.getEyePosition().subtract(mouth);
        if (baseDir.lengthSqr() < 1e-4) baseDir = this.getLookAngle();
        baseDir = baseDir.normalize();

        this.level().playSound(null, mouth.x, mouth.y, mouth.z,
                SoundEvents.TRIDENT_THROW, SoundSource.HOSTILE, 1.5F, 0.75F);
        for (int i = -1; i <= 1; i++) {
            double yawOff = i * 0.42D;
            double cos = Math.cos(yawOff), sin = Math.sin(yawOff);
            Vec3 dir = new Vec3(baseDir.x * cos - baseDir.z * sin, baseDir.y * 0.65D, baseDir.x * sin + baseDir.z * cos).normalize();
            activeOrbs.add(new ThunderOrb(mouth, dir.scale(0.32D), SEA_MINE_LIFE_TICKS));
        }
        sendActionBarNearby(Component.literal("⚡ 浮游带电雷矿已部署！用弓箭或三叉戟可提前安全击爆")
                .withStyle(ChatFormatting.AQUA));
    }

    private void tickActiveOrbs(LivingEntity target) {
        if (activeOrbs.isEmpty() || !(this.level() instanceof ServerLevel sl)) return;
        Iterator<ThunderOrb> it = activeOrbs.iterator();
        while (it.hasNext()) {
            ThunderOrb orb = it.next();
            orb.life--;
            orb.age++;

            // 缓慢浮游追踪（给玩家留出瞄准射击的博弈空间）
            if (target != null && target.isAlive()) {
                Vec3 desired = target.getEyePosition().subtract(orb.pos);
                if (desired.lengthSqr() > 1e-4) {
                    orb.vel = orb.vel.scale(0.93D).add(desired.normalize().scale(0.022D));
                    double maxSpd = isPhaseTwo() ? 0.24D : 0.19D;
                    double sp = orb.vel.length();
                    if (sp > maxSpd) orb.vel = orb.vel.normalize().scale(maxSpd);
                }
            } else {
                orb.vel = orb.vel.scale(0.95D);
            }

            Vec3 nextPos = orb.pos.add(orb.vel.x, orb.vel.y + Math.sin((this.tickCount + orb.age) * 0.18D) * 0.015D, orb.vel.z);
            BlockPos nextBp = BlockPos.containing(nextPos);
            if (!sl.getBlockState(nextBp).getCollisionShape(sl, nextBp).isEmpty()) {
                // 轻触障碍物时反弹减速，防止在海底神殿狭处无故消散
                orb.vel = orb.vel.scale(-0.45D);
            } else {
                orb.pos = nextPos;
            }

            // 脉动带电雷矿视觉（临近引爆时脉动加速并发出提示音）
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, orb.pos.x, orb.pos.y, orb.pos.z, 3, 0.22, 0.22, 0.22, 0.03);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, orb.pos.x, orb.pos.y, orb.pos.z, 1, 0.08, 0.08, 0.08, 0.01);
            int pulseInterval = orb.life <= 40 ? 4 : 10;
            if (orb.age % pulseInterval == 0) {
                double ringR = orb.life <= 40 ? 0.85D : 0.65D;
                for (int i = 0; i < 8; i++) {
                    double a = (Math.PI * 2.0 * i) / 8.0 + orb.age * 0.2D;
                    sl.sendParticles(ParticleTypes.END_ROD,
                            orb.pos.x + Math.cos(a) * ringR, orb.pos.y, orb.pos.z + Math.sin(a) * ringR,
                            1, 0.02, 0.02, 0.02, 0.0);
                }
                if (orb.life <= 40) {
                    sl.playSound(null, orb.pos.x, orb.pos.y, orb.pos.z,
                            SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.HOSTILE, 0.65F, 1.55F + (40 - orb.life) * 0.012F);
                }
            }

            // 反制判定：玩家箭矢 / 三叉戟等弹射物命中 1.25 格内可安全击爆雷矿！
            AABB projBox = new AABB(orb.pos, orb.pos).inflate(1.25D);
            List<Projectile> hitProjectiles = sl.getEntitiesOfClass(Projectile.class, projBox,
                    p -> p.isAlive() && p.getOwner() != this);
            if (!hitProjectiles.isEmpty()) {
                Projectile breaker = hitProjectiles.get(0);
                sl.playSound(null, orb.pos.x, orb.pos.y, orb.pos.z,
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.5F, 1.35F);
                sl.playSound(null, orb.pos.x, orb.pos.y, orb.pos.z,
                        SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.75F, 1.45F);
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, orb.pos.x, orb.pos.y, orb.pos.z, 22, 0.45, 0.45, 0.45, 0.14);
                sl.sendParticles(ParticleTypes.END_ROD, orb.pos.x, orb.pos.y, orb.pos.z, 10, 0.35, 0.35, 0.35, 0.08);
                if (breaker.getOwner() instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("✦ 精准击爆浮游雷矿！安全泄放高压电荷")
                            .withStyle(ChatFormatting.GREEN), true);
                }
                it.remove();
                continue;
            }

            // 接触目标或倒计时耗尽 -> 2.8 格导电震荡引爆！
            AABB contactBox = new AABB(orb.pos, orb.pos).inflate(1.05D);
            boolean contacted = !sl.getEntitiesOfClass(LivingEntity.class, contactBox,
                    e -> e != this && e.isAlive()).isEmpty();
            if (contacted || orb.life <= 0) {
                detonateSeaMine(sl, orb.pos);
                it.remove();
            }
        }
    }

    private void detonateSeaMine(ServerLevel sl, Vec3 pos) {
        double blastRadius = 2.8D;
        sl.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 1.25F, 1.4F);
        sl.playSound(null, pos.x, pos.y, pos.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.75F, 1.45F);
        sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 36, 1.2, 1.2, 1.2, 0.18);
        sl.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 14, 0.9, 0.9, 0.9, 0.08);
        for (int i = 0; i < 18; i++) {
            double a = (Math.PI * 2.0 * i) / 18.0;
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    pos.x + Math.cos(a) * blastRadius, pos.y, pos.z + Math.sin(a) * blastRadius,
                    1, 0.06, 0.15, 0.06, 0.04);
        }
        if (sl.isWaterAt(BlockPos.containing(pos))) {
            sl.sendParticles(ParticleTypes.BUBBLE_POP, pos.x, pos.y, pos.z, 20, 1.3, 1.0, 1.3, 0.10);
        }

        AABB blastBox = new AABB(pos, pos).inflate(blastRadius);
        for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class, blastBox,
                e -> e != this && e.isAlive())) {
            Vec3 victimCenter = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
            if (victimCenter.distanceToSqr(pos) > blastRadius * blastRadius) {
                continue;
            }
            float dmg = (isPhaseTwo() ? 8.5F : 7.5F) * (victim.isInWater() ? 1.2F : 1.0F);
            victim.hurt(this.damageSources().lightningBolt(), dmg);
            applyThunderStun(victim);
            Vec3 away = victimCenter.subtract(pos);
            Vec3 flat = new Vec3(away.x, 0.0D, away.z);
            if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
            victim.push(flat.x * 0.55D, 0.22D, flat.z * 0.55D);
            victim.hurtMarked = true;
        }
    }

    /**
     * 核心特色：雷电麻痹僵直（1.0s）+ 5.0s 防无限连控免疫冷却
     */
    private void applyThunderStun(LivingEntity victim) {
        int immuneUntil = stunImmunityUntil.getOrDefault(victim.getUUID(), -9999);
        if (this.tickCount < immuneUntil) {
            return;
        }
        stunImmunityUntil.put(victim.getUUID(), this.tickCount + STUN_IMMUNITY_TICKS);

        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STUN_DURATION_TICKS, 5));
        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, STUN_DURATION_TICKS, 1));
        victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, STUN_DURATION_TICKS, 1));
        Vec3 dm = victim.getDeltaMovement();
        victim.setDeltaMovement(0.0D, Math.min(0.0D, dm.y), 0.0D);
        victim.hurtMarked = true;

        this.level().playSound(null, victim.getX(), victim.getY(), victim.getZ(),
                SoundEvents.TRIDENT_THUNDER, SoundSource.HOSTILE, 0.85F, 1.55F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, victim.getX(), victim.getY() + 1.0, victim.getZ(),
                    18, 0.45, 0.7, 0.45, 0.14);
        }
        if (victim instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.literal("⚡ 遭到雷电麻痹僵直！(1.0s)").withStyle(ChatFormatting.AQUA), true);
        }
    }

    private int getSpeechBorderColor() {
        return isPhaseTwo() ? SPEECH_COLOR_P2 : SPEECH_COLOR_P1;
    }

    private void emitSpeechBubble(String text, int durationTicks) {
        ModNetwork.sendSpeechBubble(this, text, getSpeechBorderColor(), durationTicks);
    }

    private void sendActionBarNearby(Component msg) {
        if (this.level().isClientSide()) return;
        for (ServerPlayer player : this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0D))) {
            player.displayClientMessage(msg, true);
        }
    }

    private void broadcastNearby(Component msg) {
        for (ServerPlayer player : this.bossEvent.getPlayers()) {
            player.sendSystemMessage(msg);
        }
    }

    @Override
    public void die(DamageSource source) {
        activeOrbs.clear();
        cleanupLightningPylons();
        super.die(source);
        if (!this.level().isClientSide()) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.ELDER_GUARDIAN_DEATH, SoundSource.HOSTILE, 1.6F, 0.78F);
            // 必掉雷鳞风暴核 + 海晶砂粒
            this.spawnAtLocation(new ItemStack(ModItems.THUNDER_SCALE_CORE.get()));
            this.spawnAtLocation(new ItemStack(Items.PRISMARINE_CRYSTALS, 4 + this.random.nextInt(4)));
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide()) {
            cleanupLightningPylons();
        }
        super.remove(reason);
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
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            int act = getActionState();
            if (act == STATE_STUNNED) {
                // 过载短路硬直无独立动画片段，安全回退游弋/待机姿态
                return state.setAndContinue(ANIM_SWIM);
            }
            if (act == STATE_LIGHTNING_BREATH || act == STATE_MAELSTROM_PULL) {
                return state.setAndContinue(ANIM_BREATH);
            }
            if (act == STATE_STORM_CALL || act == STATE_EEL_DISCHARGE || act == STATE_LIGHTNING_PYLONS) {
                return state.setAndContinue(ANIM_STORM);
            }
            if (act == STATE_THUNDER_SURGE) {
                return state.setAndContinue(ANIM_SURGE);
            }
            if (act == STATE_TAIL_WHIP) {
                return state.setAndContinue(ANIM_TAIL);
            }
            return state.setAndContinue(ANIM_SWIM);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
