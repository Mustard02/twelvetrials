package com.twelvetrials.bosses.entity;

import com.mojang.math.Axis;
import com.mojang.math.Transformation;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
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
import net.minecraft.sounds.SoundEvent;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.AxeItem;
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
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 深渊监守者 (Abyssal Warden) — 第一阶段收官 Boss（远古城市堕落守门勇者）
 *
 * 核心机制：
 *   1. 防御双壁：
 *      - 近战「双刃十字招架」(STATE_MELEE_PARRY -> STATE_PARRY_COUNTER)：正面 140° 常规近战完全格挡并瞬发横扫反击；
 *        绕背（>70°）或使用斧头 / 重击（damage >= 14）可直接破架陷入 1.5s 硬直。
 *      - 远程「幽匿音壁格挡」(STATE_RANGED_DEFLECT / 被动)：>=7.5 格的正面投射物被青色音壁震碎（16t ICD）；
 *        硬直期间、裂胸回声炮后摇期或绕后射击可稳定命中。
 *   2. 六大技能加权候选池：
 *      - 双骨刃交叉重斩（正面举盾打断）
 *      - 巨爪裂地拍击（可跳跃躲避的青色回声震荡环，二阶段两连波）
 *      - 心跳锁定·盲眼突袭（点名疾跑/嘈杂玩家，雪球/潜行可引偏，撞墙或举盾硬直 2s + 承伤 +25%，二阶段二连突刺）
 *      - 裂胸回声炮（1.3s 地面直线预警带 -> 穿透方块魂青音波炮 + 远程脆弱后摇）
 *      - 幽匿尖啸骨茧（2/3 个 8HP 10s 倒计时骨茧，近战挥击或投射物提前敲碎，否则引爆音波 + 4s 黑暗）
 *      - 幽匿噬魂（反风筝回血，近战重击立刻打断）
 *   3. <=50% HP 永久锁入二阶段「深渊监守者 · 断刃狂潮」（紫色血条 + 战吼觉醒）。
 */
public class AbyssalWardenEntity extends Monster implements GeoEntity {
    public static final int STATE_IDLE = 0;
    public static final int STATE_BLADE_CROSS_SLASH = 1;
    public static final int STATE_CLAW_SLAM = 2;
    public static final int STATE_BLIND_DASH = 3;
    public static final int STATE_ECHO_BEAM = 4;
    public static final int STATE_SUMMON_COCOONS = 5;
    public static final int STATE_SCULK_SIPHON = 6;
    public static final int STATE_MELEE_PARRY = 7;
    public static final int STATE_PARRY_COUNTER = 8;
    public static final int STATE_RANGED_DEFLECT = 9;
    public static final int STATE_STUNNED = 10;
    public static final int STATE_PHASE2_ROAR = 11;
    public static final int STATE_BONE_SPIKE_ERUPTION = 12;

    private static final int BUBBLE_BORDER_P1 = 0x38D4F0;
    private static final int BUBBLE_BORDER_P2 = 0x9A6BFF;

    private static final double PARRY_FRONT_COS = Math.cos(Math.toRadians(70.0D));   // 正面 140° 扇形
    private static final double DEFLECT_FRONT_COS = Math.cos(Math.toRadians(80.0D)); // 正面 160° 音壁
    private static final double RANGED_DEFLECT_MIN_DIST_SQ = 7.5D * 7.5D;

    private static final int PARRY_STANCE_TICKS = 32; // 1.6s
    private static final int PARRY_BREAK_STUN_TICKS = 30;
    private static final int DASH_STUN_TICKS = 40;    // 2.0s
    private static final int ECHO_TELEGRAPH_TICKS = 26; // 1.3s
    private static final int ECHO_RECOVERY_START = 34;

    private static final DustParticleOptions CYAN_DUST =
            new DustParticleOptions(new Vector3f(0.22F, 0.83F, 0.94F), 1.45F);
    private static final DustParticleOptions VIOLET_DUST =
            new DustParticleOptions(new Vector3f(0.60F, 0.42F, 1.00F), 1.55F);
    private static final DustParticleOptions OBSIDIAN_DUST =
            new DustParticleOptions(new Vector3f(0.10F, 0.12F, 0.18F), 1.60F);
    private static final BlockParticleOption BONE_BLOCK_PARTICLE =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BONE_BLOCK.defaultBlockState());
    private static final BlockParticleOption DEEPSLATE_PARTICLE =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState());

    private static final RawAnimation ANIM_IDLE =
            RawAnimation.begin().thenLoop("animation.abyssal_warden.idle");
    private static final RawAnimation ANIM_WALK =
            RawAnimation.begin().thenLoop("animation.abyssal_warden.walk");
    private static final RawAnimation ANIM_BLADE_CROSS_SLASH =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.blade_cross_slash");
    private static final RawAnimation ANIM_CLAW_SLAM =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.claw_slam");
    private static final RawAnimation ANIM_BLIND_DASH =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.blind_dash");
    private static final RawAnimation ANIM_ECHO_BEAM =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.echo_beam");
    private static final RawAnimation ANIM_SUMMON_COCOONS =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.summon_cocoons");
    private static final RawAnimation ANIM_MELEE_PARRY =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.melee_parry");
    private static final RawAnimation ANIM_PARRY_COUNTER =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.parry_counter");
    private static final RawAnimation ANIM_RANGED_DEFLECT =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.ranged_deflect");
    private static final RawAnimation ANIM_STUNNED =
            RawAnimation.begin().thenLoop("animation.abyssal_warden.stunned");
    private static final RawAnimation ANIM_PHASE2_ROAR =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.phase2_roar");
    private static final RawAnimation ANIM_BONE_SPIKE_ERUPTION =
            RawAnimation.begin().thenPlay("animation.abyssal_warden.bone_spike_eruption");

    private static final EntityDataAccessor<Integer> DATA_ACTION_STATE =
            SynchedEntityData.defineId(AbyssalWardenEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHASE_TWO =
            SynchedEntityData.defineId(AbyssalWardenEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.NOTCHED_10);

    private int actionTimer = 0;
    private int actionCooldown = 24;
    private int stunDuration = DASH_STUN_TICKS;
    private int lastSkillState = STATE_IDLE;

    // 技能冷却
    private int slashCooldown = 20;
    private int clawCooldown = 50;
    private int dashCooldown = 95;
    private int beamCooldown = 110;
    private int cocoonCooldown = 140;
    private int siphonCooldown = 120;
    private int parryCooldown = 75;
    private int spikeEruptionCooldown = 130;
    private int deflectIcd = 0;
    private int deflectBubbleCooldown = 0;
    private int ticksSinceMeleeHit = 0;

    // 盲眼突袭状态
    private Vec3 dashDir = new Vec3(0.0D, 0.0D, 1.0D);
    private int dashChainCount = 0;
    private int dashPhaseTick = 0;
    private boolean dashMoving = false;
    private final Set<UUID> dashHitIds = new HashSet<>();

    // 裂胸回声炮状态
    private Vec3 beamOrigin = Vec3.ZERO;
    private Vec3 beamDir = new Vec3(0.0D, 0.0D, 1.0D);
    private boolean beamFired = false;

    // 「深渊骨狱 · 跃空砸地」状态
    private Vec3 spikeLeapDir = new Vec3(0.0D, 0.0D, 1.0D);
    private double spikeLeapTargetDist = 6.0D;
    private boolean spikeLaunched = false;
    private boolean spikeImpacted = false;
    private int spikeImpactTick = 0;
    private int spikeFinalRingTick = 0;
    private final List<ScheduledSpikeRing> scheduledSpikeRings = new ArrayList<>();
    private final List<ActiveBoneSpike> activeBoneSpikes = new ArrayList<>();

    // 扩散震荡环 & 自包含回声骨茧
    private final List<ShockwaveRing> activeShockwaves = new ArrayList<>();
    private final List<EchoCocoon> activeCocoons = new ArrayList<>();

    private boolean introSpoken = false;

    private static final class SpikePoint {
        final Vec3 pos;
        final double radialX;
        final double radialZ;

        SpikePoint(Vec3 pos, double radialX, double radialZ) {
            this.pos = pos;
            this.radialX = radialX;
            this.radialZ = radialZ;
        }
    }

    private static final class ScheduledSpikeRing {
        final int telegraphStartTick;
        final int eruptAtTick;
        final List<SpikePoint> points;
        boolean erupted = false;

        ScheduledSpikeRing(int telegraphStartTick, int eruptAtTick, List<SpikePoint> points) {
            this.telegraphStartTick = telegraphStartTick;
            this.eruptAtTick = eruptAtTick;
            this.points = points;
        }
    }

    private static final class ActiveBoneSpike {
        final UUID entityUuid;
        final BlockState blockState;
        final Transformation eruptedTrans;
        final Transformation retractedTrans;
        int age = 0;
        final int retractStartAge;
        final int maxAge;

        ActiveBoneSpike(UUID entityUuid, BlockState blockState,
                        Transformation eruptedTrans, Transformation retractedTrans,
                        int retractStartAge, int maxAge) {
            this.entityUuid = entityUuid;
            this.blockState = blockState;
            this.eruptedTrans = eruptedTrans;
            this.retractedTrans = retractedTrans;
            this.retractStartAge = retractStartAge;
            this.maxAge = maxAge;
        }
    }

    private static final class ShockwaveRing {
        final Vec3 origin;
        double radius;
        final double maxRadius;
        final double speed;
        final float damage;
        final boolean violet;
        final Set<UUID> hitIds = new HashSet<>();

        ShockwaveRing(Vec3 origin, double maxRadius, double speed, float damage, boolean violet) {
            this.origin = origin;
            this.radius = 1.4D;
            this.maxRadius = maxRadius;
            this.speed = speed;
            this.damage = damage;
            this.violet = violet;
        }
    }

    private static final class EchoCocoon {
        final Vec3 pos;
        float hp = 8.0F;
        int ticksLeft = 200; // 10s
        int hitIcd = 0;

        EchoCocoon(Vec3 pos) {
            this.pos = pos;
        }
    }

    public AbyssalWardenEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 120;
        this.setMaxUpStep(1.25F);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 380.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.27D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ACTION_STATE, STATE_IDLE);
        this.entityData.define(DATA_PHASE_TWO, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 18.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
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

    private int getSpeechBorderRgb() {
        return isPhaseTwo() ? BUBBLE_BORDER_P2 : BUBBLE_BORDER_P1;
    }

    private DustParticleOptions getAccentDust() {
        return isPhaseTwo() ? VIOLET_DUST : CYAN_DUST;
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        if (!isPhaseTwo()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effectInstance) {
        if (effectInstance.getEffect() == MobEffects.DARKNESS) {
            return false;
        }
        return super.canBeAffected(effectInstance);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WARDEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WARDEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    private Vec3 getHorizontalFacing() {
        float rad = this.yBodyRot * Mth.DEG_TO_RAD;
        Vec3 forward = new Vec3(-Mth.sin(rad), 0.0D, Mth.cos(rad));
        return forward.lengthSqr() > 1e-4 ? forward.normalize() : new Vec3(0.0D, 0.0D, 1.0D);
    }

    private boolean isWithinFrontCone(Vec3 targetPos, double minCos) {
        Vec3 toTarget = targetPos.subtract(this.position());
        Vec3 flat = new Vec3(toTarget.x, 0.0D, toTarget.z);
        if (flat.lengthSqr() < 1e-4) {
            return true;
        }
        return getHorizontalFacing().dot(flat.normalize()) >= minCos;
    }

    private boolean isHeadOnShieldBlock(Player player) {
        if (!player.isBlocking()) {
            return false;
        }
        Vec3 toWarden = this.position().subtract(player.position());
        Vec3 toWardenFlat = new Vec3(toWarden.x, 0.0D, toWarden.z);
        if (toWardenFlat.lengthSqr() < 1e-4) {
            return true;
        }
        Vec3 look = player.getViewVector(1.0F);
        Vec3 lookFlat = new Vec3(look.x, 0.0D, look.z);
        if (lookFlat.lengthSqr() < 1e-4) {
            return false;
        }
        return lookFlat.normalize().dot(toWardenFlat.normalize()) > 0.1D;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }

        if (!this.level().isClientSide()) {
            int state = getActionState();

            // 1. 远程「幽匿音壁格挡」：来自 >= 7.5 格且位于正面扇形的投射物被青色音壁震碎
            if (source.getDirectEntity() instanceof Projectile projectile) {
                boolean vulnerableToRanged = (state == STATE_STUNNED)
                        || (state == STATE_ECHO_BEAM && actionTimer >= ECHO_RECOVERY_START);
                if (!vulnerableToRanged && deflectIcd <= 0) {
                    Entity shooter = source.getEntity();
                    double distSq = shooter != null ? this.distanceToSqr(shooter) : this.distanceToSqr(projectile);
                    Vec3 incomingSourcePos = shooter != null
                            ? shooter.position()
                            : projectile.position().subtract(projectile.getDeltaMovement().scale(3.0D));

                    if (distSq >= RANGED_DEFLECT_MIN_DIST_SQ && isWithinFrontCone(incomingSourcePos, DEFLECT_FRONT_COS)) {
                        triggerRangedSonicDeflect(projectile, incomingSourcePos);
                        return false;
                    }
                }
            }

            // 2. 近战「双刃十字招架」判定
            boolean isDirectMelee = !source.isIndirect() && source.getDirectEntity() instanceof LivingEntity;
            if (state == STATE_MELEE_PARRY && isDirectMelee && actionTimer >= 2 && actionTimer <= PARRY_STANCE_TICKS) {
                LivingEntity attacker = (LivingEntity) source.getDirectEntity();
                boolean fromFront = isWithinFrontCone(attacker.position(), PARRY_FRONT_COS);
                boolean isAxe = attacker.getMainHandItem().getItem() instanceof AxeItem;
                boolean isHeavyBreak = isAxe || amount >= 14.0F;

                if (!fromFront || isHeavyBreak) {
                    // 绕背攻击 OR 斧头/高伤重击 -> 破架硬直 30t，且照常吃满伤害
                    String reason = !fromFront ? "parry_backstab" : "parry_heavy_break";
                    enterStunned(PARRY_BREAK_STUN_TICKS, reason);
                } else {
                    // 正面常规近战 -> 完美招架，爆出金石火花并瞬发横扫反击
                    triggerParryCounter(attacker);
                    return false;
                }
            }
        }

        float finalAmount = amount;
        boolean stunned = getActionState() == STATE_STUNNED;
        if (stunned) {
            finalAmount *= 1.25F;
        }

        boolean didHurt = super.hurt(source, finalAmount);
        if (!didHurt || this.level().isClientSide()) {
            return didHurt;
        }

        if (stunned && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT,
                    this.getX(), this.getY() + 2.1D, this.getZ(),
                    7, 0.55D, 0.55D, 0.55D, 0.14D);
        }

        boolean isDirectMelee = !source.isIndirect() && source.getDirectEntity() instanceof LivingEntity;
        if (isDirectMelee) {
            this.ticksSinceMeleeHit = 0;

            // 近战重击立刻打断「幽匿噬魂」反风筝回血
            if (getActionState() == STATE_SCULK_SIPHON) {
                this.siphonCooldown = isPhaseTwo() ? 200 : 240;
                enterStunned(24, "siphon_interrupt");
            }
        }

        return true;
    }

    private void triggerRangedSonicDeflect(Projectile projectile, Vec3 sourcePos) {
        this.deflectIcd = 16;
        projectile.discard();

        Vec3 dir = sourcePos.subtract(this.position());
        Vec3 flatDir = new Vec3(dir.x, 0.0D, dir.z);
        if (flatDir.lengthSqr() > 1e-4) {
            flatDir = flatDir.normalize();
        } else {
            flatDir = getHorizontalFacing();
        }

        this.level().playSound(null, this.getX(), this.getY() + 1.8D, this.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE, 1.5F, 1.35F);
        this.level().playSound(null, this.getX(), this.getY() + 1.8D, this.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.2F, 1.15F);

        if (this.level() instanceof ServerLevel sl) {
            Vec3 side = new Vec3(-flatDir.z, 0.0D, flatDir.x);
            Vec3 shieldCenter = this.position().add(flatDir.scale(1.65D)).add(0.0D, 1.9D, 0.0D);
            for (int i = -6; i <= 6; i++) {
                double t = i / 6.0D;
                double arcX = t * 1.65D;
                double arcDepth = (1.0D - t * t) * 0.45D;
                for (double dy = -0.85D; dy <= 0.85D; dy += 0.425D) {
                    Vec3 pt = shieldCenter.add(side.scale(arcX)).add(flatDir.scale(arcDepth)).add(0.0D, dy, 0.0D);
                    sl.sendParticles(CYAN_DUST, pt.x, pt.y, pt.z, 1, 0.04D, 0.04D, 0.04D, 0.0D);
                }
            }
            sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP,
                    shieldCenter.x, shieldCenter.y, shieldCenter.z, 10, 0.55D, 0.55D, 0.55D, 0.06D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    shieldCenter.x, shieldCenter.y, shieldCenter.z, 12, 0.6D, 0.6D, 0.6D, 0.12D);
        }

        if (getActionState() == STATE_IDLE) {
            startAction(STATE_RANGED_DEFLECT);
        }

        if (deflectBubbleCooldown <= 0) {
            deflectBubbleCooldown = 140;
            ModNetwork.sendSpeechBubble(this, "「盲目的箭雨……幽匿音壁会将其尽数震碎！」", getSpeechBorderRgb(), 70);
        }
    }

    private void triggerParryCounter(LivingEntity attacker) {
        this.ticksSinceMeleeHit = 0;
        this.getLookControl().setLookAt(attacker, 90.0F, 90.0F);
        Vec3 toAttacker = attacker.position().subtract(this.position());
        if (toAttacker.horizontalDistanceSqr() > 1e-4) {
            float yaw = (float) (Mth.atan2(toAttacker.z, toAttacker.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }

        this.level().playSound(null, this.getX(), this.getY() + 1.8D, this.getZ(),
                SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 1.35F, 1.45F);
        this.level().playSound(null, this.getX(), this.getY() + 1.8D, this.getZ(),
                SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.4F, 0.85F);

        if (this.level() instanceof ServerLevel sl) {
            Vec3 sparkPos = this.position().add(getHorizontalFacing().scale(1.4D)).add(0.0D, 1.9D, 0.0D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, sparkPos.x, sparkPos.y, sparkPos.z, 22, 0.5D, 0.5D, 0.5D, 0.18D);
            sl.sendParticles(ParticleTypes.CRIT, sparkPos.x, sparkPos.y, sparkPos.z, 14, 0.45D, 0.45D, 0.45D, 0.2D);
            sl.sendParticles(getAccentDust(), sparkPos.x, sparkPos.y, sparkPos.z, 16, 0.55D, 0.55D, 0.55D, 0.0D);
        }

        ModNetwork.sendSpeechBubble(this, "「破绽尽露——承受双刃反斩！」", getSpeechBorderRgb(), 70);
        startAction(STATE_PARRY_COUNTER);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (actionCooldown > 0) actionCooldown--;
        if (slashCooldown > 0) slashCooldown--;
        if (clawCooldown > 0) clawCooldown--;
        if (dashCooldown > 0) dashCooldown--;
        if (beamCooldown > 0) beamCooldown--;
        if (cocoonCooldown > 0) cocoonCooldown--;
        if (siphonCooldown > 0) siphonCooldown--;
        if (parryCooldown > 0) parryCooldown--;
        if (spikeEruptionCooldown > 0) spikeEruptionCooldown--;
        if (deflectIcd > 0) deflectIcd--;
        if (deflectBubbleCooldown > 0) deflectBubbleCooldown--;

        // 永久二阶段判定（<= 50% HP）
        if (!isPhaseTwo() && this.getHealth() <= this.getMaxHealth() * 0.5F && this.isAlive()) {
            enterPhaseTwo();
        }

        // 推进活跃的震荡环、回声骨茧与 3D 骨刺展示实体
        if (!activeShockwaves.isEmpty()) {
            tickShockwaves();
        }
        if (!activeCocoons.isEmpty()) {
            tickEchoCocoons();
        }
        if (!activeBoneSpikes.isEmpty()) {
            tickActiveBoneSpikes();
        }

        // 常驻幽匿骑士氛围粒子
        if (this.tickCount % 7 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SCULK_SOUL,
                    this.getX(), this.getY() + 2.2D, this.getZ(),
                    isPhaseTwo() ? 2 : 1, 0.55D, 0.85D, 0.55D, 0.015D);
            if (isPhaseTwo()) {
                sl.sendParticles(VIOLET_DUST,
                        this.getX(), this.getY() + 2.0D, this.getZ(),
                        2, 0.7D, 0.85D, 0.7D, 0.0D);
            }
        }

        // 硬直、二阶段战吼与跃空骨狱必须完整执行（避免半空丢目标滞空）
        int state = getActionState();
        if (state == STATE_STUNNED || state == STATE_PHASE2_ROAR || state == STATE_BONE_SPIKE_ERUPTION) {
            handleActiveAction(this.getTarget());
            return;
        }

        LivingEntity target = updateTarget();
        if (target == null || !target.isAlive()) {
            if (state != STATE_IDLE) {
                setActionState(STATE_IDLE);
                actionTimer = 0;
            }
            return;
        }

        if (!introSpoken && this.distanceToSqr(target) <= 28.0D * 28.0D) {
            introSpoken = true;
            ModNetwork.sendSpeechBubble(this, "「……脚步声？门后的古神尚未安眠，闯入者止步于此。」", BUBBLE_BORDER_P1, 90);
        }

        this.ticksSinceMeleeHit++;

        if (state != STATE_IDLE) {
            handleActiveAction(target);
            return;
        }

        double distSq = this.distanceToSqr(target);
        this.getLookControl().setLookAt(target, 32.0F, 32.0F);

        if (distSq > 11.5D) {
            this.getNavigation().moveTo(target, isPhaseTwo() ? 1.15D : 1.03D);
        } else {
            this.getNavigation().stop();
        }

        if (actionCooldown > 0) {
            return;
        }

        chooseNextSkill(target, distSq);
    }

    private LivingEntity updateTarget() {
        LivingEntity current = this.getTarget();
        if (current != null && (!current.isAlive()
                || (current instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            current = null;
            this.setTarget(null);
        }
        if (current == null) {
            Player nearest = this.level().getNearestPlayer(this, 44.0D);
            if (nearest != null && !nearest.isCreative() && !nearest.isSpectator()) {
                this.setTarget(nearest);
                return nearest;
            }
        }
        return current;
    }

    private void chooseNextSkill(LivingEntity target, double distSq) {
        List<Integer> pool = new ArrayList<>();

        // 反风筝检查：10 格内无玩家 OR 连续 6s (120t) 未受近战命中，且血量 < 95%
        boolean playerWithin10 = !this.level().getEntitiesOfClass(Player.class,
                this.getBoundingBox().inflate(10.0D),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator()).isEmpty();
        if (siphonCooldown <= 0
                && this.getHealth() < this.getMaxHealth() * 0.95F
                && (!playerWithin10 || ticksSinceMeleeHit >= 120)) {
            addWeighted(pool, STATE_SCULK_SIPHON, !playerWithin10 ? 6 : 4);
        }

        // 1. 双骨刃交叉重斩（近身核心）
        if (slashCooldown <= 0 && distSq <= 28.0D) {
            addWeighted(pool, STATE_BLADE_CROSS_SLASH, distSq <= 16.0D ? 5 : 3);
        }

        // 2. 近战「双刃十字招架」（近距离博弈架势）
        if (parryCooldown <= 0 && distSq <= 42.0D) {
            addWeighted(pool, STATE_MELEE_PARRY, isPhaseTwo() ? 4 : 3);
        }

        // 3. 巨爪裂地拍击（中近距离可跳跃震荡波）
        if (clawCooldown <= 0 && distSq <= 169.0D) {
            addWeighted(pool, STATE_CLAW_SLAM, distSq <= 81.0D ? 4 : 3);
        }

        // 4. 心跳锁定·盲眼突袭（中远距突进）
        if (dashCooldown <= 0 && distSq >= 25.0D && distSq <= 484.0D) {
            addWeighted(pool, STATE_BLIND_DASH, distSq >= 64.0D ? 5 : 3);
        }

        // 5. 裂胸回声炮（中远距穿透光束）
        if (beamCooldown <= 0 && distSq >= 25.0D && distSq <= 400.0D) {
            addWeighted(pool, STATE_ECHO_BEAM, isPhaseTwo() ? 4 : 3);
        }

        // 6. 幽匿尖啸骨茧（召唤交互机制）
        if (cocoonCooldown <= 0 && activeCocoons.isEmpty() && distSq <= 324.0D) {
            addWeighted(pool, STATE_SUMMON_COCOONS, isPhaseTwo() ? 4 : 3);
        }

        // 7. 深渊骨狱 · 跃空砸地（招牌跃空双刃砸地 + 3D 骨刺环阵，二阶段权重更高）
        if (spikeEruptionCooldown <= 0 && distSq <= 324.0D) {
            addWeighted(pool, STATE_BONE_SPIKE_ERUPTION, isPhaseTwo() ? 5 : 4);
        }

        if (pool.isEmpty()) {
            if (distSq <= 24.0D) {
                startBladeCrossSlash();
            }
            return;
        }

        int chosen = pickWeightedWithAntiRepeat(pool);
        this.lastSkillState = chosen;

        switch (chosen) {
            case STATE_BLADE_CROSS_SLASH -> startBladeCrossSlash();
            case STATE_CLAW_SLAM -> startClawSlam();
            case STATE_BLIND_DASH -> startBlindDash(target);
            case STATE_ECHO_BEAM -> startEchoBeam(target);
            case STATE_SUMMON_COCOONS -> startSummonCocoons();
            case STATE_SCULK_SIPHON -> startSculkSiphon();
            case STATE_MELEE_PARRY -> startMeleeParry();
            case STATE_BONE_SPIKE_ERUPTION -> startBoneSpikeEruption(target);
            default -> startBladeCrossSlash();
        }
    }

    private void addWeighted(List<Integer> pool, int state, int weight) {
        for (int i = 0; i < weight; i++) {
            pool.add(state);
        }
    }

    private int pickWeightedWithAntiRepeat(List<Integer> pool) {
        boolean hasAlt = false;
        for (int c : pool) {
            if (c != this.lastSkillState) {
                hasAlt = true;
                break;
            }
        }
        if (!hasAlt) {
            return pool.get(this.random.nextInt(pool.size()));
        }
        List<Integer> filtered = new ArrayList<>(pool.size());
        boolean keptOne = false;
        for (int c : pool) {
            if (c == this.lastSkillState) {
                if (!keptOne) {
                    filtered.add(c);
                    keptOne = true;
                }
            } else {
                filtered.add(c);
            }
        }
        return filtered.get(this.random.nextInt(filtered.size()));
    }

    private void startAction(int state) {
        this.setActionState(state);
        this.actionTimer = 0;
        this.getNavigation().stop();
    }

    private void endAction(int cooldown) {
        this.setActionState(STATE_IDLE);
        this.actionTimer = 0;
        this.actionCooldown = cooldown;
    }

    private void startBladeCrossSlash() {
        startAction(STATE_BLADE_CROSS_SLASH);
        this.slashCooldown = isPhaseTwo() ? 45 : 65;
    }

    private void startClawSlam() {
        startAction(STATE_CLAW_SLAM);
        this.clawCooldown = isPhaseTwo() ? 95 : 130;
    }

    private void startBlindDash(LivingEntity fallbackTarget) {
        this.dashChainCount = 0;
        this.dashPhaseTick = 0;
        this.dashMoving = false;
        this.dashHitIds.clear();
        acquireBlindDashAim(fallbackTarget, true);
        startAction(STATE_BLIND_DASH);
        this.dashCooldown = isPhaseTwo() ? 145 : 190;
    }

    private void startEchoBeam(LivingEntity target) {
        this.beamFired = false;
        updateEchoBeamAim(target);
        startAction(STATE_ECHO_BEAM);
        this.beamCooldown = isPhaseTwo() ? 160 : 210;
    }

    private void startSummonCocoons() {
        startAction(STATE_SUMMON_COCOONS);
        this.cocoonCooldown = isPhaseTwo() ? 240 : 300;
    }

    private void startSculkSiphon() {
        startAction(STATE_SCULK_SIPHON);
        this.siphonCooldown = isPhaseTwo() ? 180 : 230;
    }

    private void startMeleeParry() {
        startAction(STATE_MELEE_PARRY);
        this.parryCooldown = isPhaseTwo() ? 115 : 155;
    }

    private void startBoneSpikeEruption(LivingEntity target) {
        this.spikeLaunched = false;
        this.spikeImpacted = false;
        this.spikeImpactTick = 0;
        this.spikeFinalRingTick = 0;
        this.scheduledSpikeRings.clear();
        if (target != null && target.isAlive()) {
            Vec3 to = target.position().subtract(this.position());
            Vec3 flat = new Vec3(to.x, 0.0D, to.z);
            this.spikeLeapTargetDist = Mth.clamp(flat.length(), 2.0D, 12.0D);
            this.spikeLeapDir = flat.lengthSqr() > 1e-4 ? flat.normalize() : getHorizontalFacing();
        } else {
            this.spikeLeapTargetDist = 4.0D;
            this.spikeLeapDir = getHorizontalFacing();
        }
        startAction(STATE_BONE_SPIKE_ERUPTION);
        this.spikeEruptionCooldown = isPhaseTwo() ? 165 : 220;
    }

    private void enterPhaseTwo() {
        this.entityData.set(DATA_PHASE_TWO, true);
        this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
        this.bossEvent.setName(Component.literal("深渊监守者 · 断刃狂潮"));
        this.actionCooldown = 14;
        this.scheduledSpikeRings.clear();

        startAction(STATE_PHASE2_ROAR);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2.0F, 0.72F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 1.8F, 0.65F);

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SONIC_BOOM,
                    this.getX(), this.getY() + 2.0D, this.getZ(), 1, 0.0D, 0.0D, 0.0D, 0.0D);
            sl.sendParticles(VIOLET_DUST,
                    this.getX(), this.getY() + 1.8D, this.getZ(), 42, 1.6D, 1.2D, 1.6D, 0.0D);
            sl.sendParticles(ParticleTypes.SCULK_SOUL,
                    this.getX(), this.getY() + 1.5D, this.getZ(), 28, 1.4D, 1.0D, 1.4D, 0.08D);
        }

        String line = "「……誓言已碎。既然你们执意唤醒深渊——那就陪我一同沉沦吧！」";
        broadcastNearby(Component.literal("【深渊监守者 · 断刃狂潮】" + line).withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        ModNetwork.sendSpeechBubble(this, line, BUBBLE_BORDER_P2, 90);
    }

    private void enterStunned(int durationTicks, String reason) {
        this.stunDuration = durationTicks;
        this.setActionState(STATE_STUNNED);
        this.actionTimer = 0;
        this.dashMoving = false;
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        this.hurtMarked = true;

        this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.4F, 0.9F);
        this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 1.15F);

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT,
                    this.getX(), this.getY() + 2.5D, this.getZ(), 20, 0.75D, 0.55D, 0.75D, 0.18D);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    this.getX(), this.getY() + 2.2D, this.getZ(), 16, 0.65D, 0.55D, 0.65D, 0.14D);
        }

        switch (reason) {
            case "wall_crash" -> {
                broadcastActionBarNearby(Component.literal("盲眼突袭撞墙失衡！深渊监守者晕眩 2 秒（承伤 +25%）！")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                ModNetwork.sendSpeechBubble(this, "「呃啊……！这面石壁……竟拦住了我的残刃！」", getSpeechBorderRgb(), 75);
            }
            case "shield_dash" -> {
                broadcastActionBarNearby(Component.literal("正面铁盾挡下盲眼突袭！深渊监守者晕眩 2 秒（承伤 +25%）！")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                ModNetwork.sendSpeechBubble(this, "「好沉重的盾……竟能硬接我的冲锋！」", getSpeechBorderRgb(), 75);
            }
            case "shield_cross" -> {
                broadcastActionBarNearby(Component.literal("精准格挡双骨刃重十字斩！深渊监守者陷入硬直（承伤 +25%）！")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                ModNetwork.sendSpeechBubble(this, "「唔……双刃竟被正面架开！」", getSpeechBorderRgb(), 70);
            }
            case "parry_heavy_break" -> {
                broadcastActionBarNearby(Component.literal("重击/战斧震碎十字招架！深渊监守者破架硬直（承伤 +25%）！")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                ModNetwork.sendSpeechBubble(this, "「力量如此刚猛……我的骨刃架不住了！」", getSpeechBorderRgb(), 70);
            }
            case "parry_backstab" -> {
                broadcastActionBarNearby(Component.literal("绕背破除十字招架！深渊监守者失衡硬直（承伤 +25%）！")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                ModNetwork.sendSpeechBubble(this, "「背后……无声的脚步……！」", getSpeechBorderRgb(), 70);
            }
            case "siphon_interrupt" -> {
                broadcastActionBarNearby(Component.literal("近战打断幽匿噬魂！深渊监守者回血终止并陷入硬直！")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                ModNetwork.sendSpeechBubble(this, "「休想斩断我与深渊的脉络……！」", getSpeechBorderRgb(), 70);
            }
            default -> {
            }
        }
    }

    private void handleActiveAction(LivingEntity target) {
        this.actionTimer++;
        int state = getActionState();

        if (state == STATE_STUNNED) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            if (this.level() instanceof ServerLevel sl && actionTimer % 4 == 0) {
                double a = actionTimer * 0.55D;
                sl.sendParticles(ParticleTypes.CRIT,
                        this.getX() + Math.cos(a) * 0.85D,
                        this.getY() + 3.2D,
                        this.getZ() + Math.sin(a) * 0.85D,
                        2, 0.06D, 0.06D, 0.06D, 0.02D);
                sl.sendParticles(ParticleTypes.SMOKE,
                        this.getX() - Math.cos(a) * 0.75D,
                        this.getY() + 3.0D,
                        this.getZ() - Math.sin(a) * 0.75D,
                        2, 0.08D, 0.08D, 0.08D, 0.01D);
            }
            if (actionTimer >= stunDuration) {
                endAction(isPhaseTwo() ? 16 : 22);
            }
            return;
        }

        if (state == STATE_PHASE2_ROAR) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            if (actionTimer == 14 && this.level() instanceof ServerLevel sl) {
                // 战吼震退贴脸敌人
                for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class,
                        this.getBoundingBox().inflate(5.5D),
                        e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                    Vec3 kb = victim.position().subtract(this.position());
                    Vec3 flat = new Vec3(kb.x, 0.0D, kb.z);
                    if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
                    victim.push(flat.x * 1.1D, 0.35D, flat.z * 1.1D);
                    victim.hurtMarked = true;
                }
                sl.sendParticles(VIOLET_DUST, this.getX(), this.getY() + 1.5D, this.getZ(), 36, 2.2D, 0.6D, 2.2D, 0.0D);
            }
            if (actionTimer >= 36) {
                endAction(14);
            }
            return;
        }

        if (state == STATE_RANGED_DEFLECT) {
            if (target != null && target.isAlive()) {
                this.getLookControl().setLookAt(target, 45.0F, 30.0F);
            }
            if (actionTimer >= 12) {
                endAction(isPhaseTwo() ? 8 : 12);
            }
            return;
        }

        if (state == STATE_MELEE_PARRY) {
            if (target != null && target.isAlive()) {
                this.getLookControl().setLookAt(target, 40.0F, 30.0F);
            }
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY() + 1.8D, this.getZ(),
                        SoundEvents.ANVIL_PLACE, SoundSource.HOSTILE, 0.9F, 1.65F);
                ModNetwork.sendSpeechBubble(this, "「双刃交叉——正面来犯者，皆成刀下亡魂。」", getSpeechBorderRgb(), 70);
            }
            if (actionTimer % 3 == 0 && this.level() instanceof ServerLevel sl) {
                Vec3 fwd = getHorizontalFacing();
                Vec3 side = new Vec3(-fwd.z, 0.0D, fwd.x);
                Vec3 center = this.position().add(fwd.scale(1.25D)).add(0.0D, 1.95D, 0.0D);
                for (int i = -3; i <= 3; i++) {
                    double t = i * 0.28D;
                    Vec3 p1 = center.add(side.scale(t)).add(0.0D, t, 0.0D);
                    Vec3 p2 = center.add(side.scale(t)).add(0.0D, -t, 0.0D);
                    sl.sendParticles(getAccentDust(), p1.x, p1.y, p1.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                    sl.sendParticles(getAccentDust(), p2.x, p2.y, p2.z, 1, 0.02D, 0.02D, 0.02D, 0.0D);
                }
            }
            if (actionTimer >= PARRY_STANCE_TICKS) {
                endAction(isPhaseTwo() ? 14 : 20);
            }
            return;
        }

        if (state == STATE_PARRY_COUNTER) {
            if (actionTimer == 6) {
                performParryCounterSlash();
            }
            if (actionTimer >= 18) {
                endAction(isPhaseTwo() ? 14 : 20);
            }
            return;
        }

        if (state == STATE_BLADE_CROSS_SLASH) {
            if (target != null && target.isAlive() && actionTimer <= 22) {
                this.getLookControl().setLookAt(target, 35.0F, 30.0F);
            }
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY() + 1.8D, this.getZ(),
                        SoundEvents.WARDEN_ANGRY, SoundSource.HOSTILE, 0.9F, 1.1F);
            }
            if (actionTimer == 9) {
                performBladeSlashHit(4.6D, isPhaseTwo() ? 11.0F : 9.0F, false);
            } else if (actionTimer == 17) {
                performBladeSlashHit(4.6D, isPhaseTwo() ? 11.0F : 9.0F, false);
            } else if (actionTimer == 26) {
                performBladeSlashHit(5.2D, isPhaseTwo() ? 16.0F : 13.5F, true);
                if (getActionState() == STATE_STUNNED) {
                    return;
                }
            }
            if (actionTimer >= 34) {
                endAction(isPhaseTwo() ? 18 : 26);
            }
            return;
        }

        if (state == STATE_CLAW_SLAM) {
            if (target != null && target.isAlive() && actionTimer <= 10) {
                this.getLookControl().setLookAt(target, 32.0F, 30.0F);
            }
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.WARDEN_ANGRY, SoundSource.HOSTILE, 1.15F, 0.8F);
                ModNetwork.sendSpeechBubble(this,
                        isPhaseTwo() ? "「双爪崩地——听这接连不断的深渊震响！」" : "「跪伏于回声之下吧！」",
                        getSpeechBorderRgb(), 75);
            }
            if (actionTimer == 13) {
                performClawSlamWave(false);
            }
            if (isPhaseTwo() && actionTimer == 26) {
                performClawSlamWave(true);
            }
            int endTick = isPhaseTwo() ? 38 : 28;
            if (actionTimer >= endTick) {
                endAction(isPhaseTwo() ? 18 : 26);
            }
            return;
        }

        if (state == STATE_BLIND_DASH) {
            handleBlindDash(target);
            return;
        }

        if (state == STATE_ECHO_BEAM) {
            handleEchoBeam(target);
            return;
        }

        if (state == STATE_SUMMON_COCOONS) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 1.6F, 0.78F);
                ModNetwork.sendSpeechBubble(this, "「苏醒吧，沉眠于古城石砖下的尖啸骨茧！」", getSpeechBorderRgb(), 80);
            }
            if (actionTimer < 16 && actionTimer % 3 == 0 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(getAccentDust(), this.getX(), this.getY() + 0.5D, this.getZ(), 14, 1.2D, 0.3D, 1.2D, 0.0D);
                sl.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 1.0D, this.getZ(), 6, 0.8D, 0.5D, 0.8D, 0.05D);
            }
            if (actionTimer == 16) {
                spawnEchoCocoons();
            }
            if (actionTimer >= 28) {
                endAction(isPhaseTwo() ? 20 : 28);
            }
            return;
        }

        if (state == STATE_SCULK_SIPHON) {
            handleSculkSiphon();
            return;
        }

        if (state == STATE_BONE_SPIKE_ERUPTION) {
            handleBoneSpikeEruption(target);
        }
    }

    private void performParryCounterSlash() {
        this.level().playSound(null, this.getX(), this.getY() + 1.6D, this.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, 0.62F);
        this.level().playSound(null, this.getX(), this.getY() + 1.6D, this.getZ(),
                SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1.2F, 0.9F);

        Vec3 fwd = getHorizontalFacing();
        if (this.level() instanceof ServerLevel sl) {
            for (int i = -6; i <= 6; i++) {
                double ang = Math.toRadians(i * 12.0D);
                Vec3 d = rotateHorizontal(fwd, ang);
                Vec3 pt = this.position().add(d.scale(3.4D)).add(0.0D, 1.7D, 0.0D);
                sl.sendParticles(getAccentDust(), pt.x, pt.y, pt.z, 2, 0.12D, 0.12D, 0.12D, 0.0D);
                if (i % 3 == 0) {
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, pt.x, pt.y, pt.z, 1, 0.15D, 0.1D, 0.15D, 0.0D);
                }
            }
        }

        double minCos = Math.cos(Math.toRadians(85.0D));
        float dmg = isPhaseTwo() ? 15.0F : 13.0F;
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(4.8D, 1.8D, 4.8D),
                e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            if (!isWithinFrontCone(victim.position(), minCos)) {
                continue;
            }
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 flat = new Vec3(kb.x, 0.0D, kb.z);
            if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
            victim.hurt(this.damageSources().mobAttack(this), dmg);
            victim.push(flat.x * 1.15D, 0.38D, flat.z * 1.15D);
            victim.hurtMarked = true;
            this.ticksSinceMeleeHit = 0;
        }
    }

    private void performBladeSlashHit(double range, float damage, boolean heavyCross) {
        this.level().playSound(null, this.getX(), this.getY() + 1.6D, this.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, heavyCross ? 1.7F : 1.3F, heavyCross ? 0.58F : 0.82F);
        if (heavyCross) {
            this.level().playSound(null, this.getX(), this.getY() + 1.6D, this.getZ(),
                    SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1.3F, 0.85F);
        }

        Vec3 fwd = getHorizontalFacing();
        if (this.level() instanceof ServerLevel sl) {
            int steps = heavyCross ? 8 : 5;
            for (int i = -steps; i <= steps; i++) {
                double ang = Math.toRadians(i * 10.0D);
                Vec3 d = rotateHorizontal(fwd, ang);
                Vec3 pt = this.position().add(d.scale(range * 0.72D)).add(0.0D, 1.65D, 0.0D);
                sl.sendParticles(getAccentDust(), pt.x, pt.y, pt.z, heavyCross ? 2 : 1, 0.1D, 0.18D, 0.1D, 0.0D);
                if (i % 3 == 0) {
                    sl.sendParticles(ParticleTypes.SWEEP_ATTACK, pt.x, pt.y, pt.z, 1, 0.2D, 0.15D, 0.2D, 0.0D);
                }
            }
        }

        boolean blockedHeavy = false;
        double minCos = Math.cos(Math.toRadians(75.0D));
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(range, 1.8D, range),
                e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            if (!isWithinFrontCone(victim.position(), minCos)) {
                continue;
            }
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 flat = new Vec3(kb.x, 0.0D, kb.z);
            if (flat.lengthSqr() > 1e-4) flat = flat.normalize();

            if (victim instanceof Player player && isHeadOnShieldBlock(player)) {
                player.getUseItem().hurtAndBreak(heavyCross ? 6 : 3, player,
                        p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.5F, heavyCross ? 0.8F : 1.0F);
                player.push(flat.x * (heavyCross ? 0.45D : 0.25D), 0.12D, flat.z * (heavyCross ? 0.45D : 0.25D));
                player.hurtMarked = true;
                this.ticksSinceMeleeHit = 0;
                if (heavyCross) {
                    blockedHeavy = true;
                }
                continue;
            }

            victim.hurt(this.damageSources().mobAttack(this), damage);
            victim.push(flat.x * (heavyCross ? 0.95D : 0.45D), heavyCross ? 0.34D : 0.18D, flat.z * (heavyCross ? 0.95D : 0.45D));
            victim.hurtMarked = true;
            this.ticksSinceMeleeHit = 0;
        }

        if (blockedHeavy) {
            enterStunned(36, "shield_cross");
        }
    }

    private void performClawSlamWave(boolean secondWave) {
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.WARDEN_ATTACK_IMPACT, SoundSource.HOSTILE, 1.6F, secondWave ? 0.65F : 0.78F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.9F, 0.72F);

        Vec3 origin = new Vec3(this.getX(), this.getY(), this.getZ());
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(secondWave ? VIOLET_DUST : CYAN_DUST,
                    origin.x, origin.y + 0.3D, origin.z, 28, 1.3D, 0.2D, 1.3D, 0.0D);
            sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP,
                    origin.x, origin.y + 0.4D, origin.z, 18, 1.2D, 0.25D, 1.2D, 0.08D);
        }

        activeShockwaves.add(new ShockwaveRing(
                origin,
                isPhaseTwo() ? 14.5D : 12.5D,
                isPhaseTwo() ? 0.68D : 0.58D,
                isPhaseTwo() ? 11.5F : 10.0F,
                secondWave || isPhaseTwo()));
    }

    private void tickShockwaves() {
        Iterator<ShockwaveRing> it = activeShockwaves.iterator();
        while (it.hasNext()) {
            ShockwaveRing ring = it.next();
            ring.radius += ring.speed;
            if (ring.radius > ring.maxRadius) {
                it.remove();
                continue;
            }

            if (this.level() instanceof ServerLevel sl) {
                int points = Math.max(20, (int) (ring.radius * 5.0D));
                DustParticleOptions dust = ring.violet ? VIOLET_DUST : CYAN_DUST;
                for (int i = 0; i < points; i++) {
                    double a = (Math.PI * 2.0D * i) / points;
                    double px = ring.origin.x + Math.cos(a) * ring.radius;
                    double pz = ring.origin.z + Math.sin(a) * ring.radius;
                    sl.sendParticles(dust, px, ring.origin.y + 0.28D, pz, 1, 0.05D, 0.08D, 0.05D, 0.0D);
                    if (i % 4 == 0) {
                        sl.sendParticles(ParticleTypes.SCULK_SOUL, px, ring.origin.y + 0.2D, pz, 1, 0.04D, 0.08D, 0.04D, 0.02D);
                    }
                }
            }

            double r = ring.radius;
            AABB searchBox = new AABB(
                    ring.origin.x - r - 1.5D, ring.origin.y - 1.5D, ring.origin.z - r - 1.5D,
                    ring.origin.x + r + 1.5D, ring.origin.y + 2.2D, ring.origin.z + r + 1.5D);
            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, searchBox,
                    e -> e != this && e.isAlive()
                            && !ring.hitIds.contains(e.getUUID())
                            && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                double dx = victim.getX() - ring.origin.x;
                double dz = victim.getZ() - ring.origin.z;
                double horizDist = Math.hypot(dx, dz);
                // 玩家跳跃离地 (>0.85 格) 即可精准跃过震荡波
                boolean groundedEnough = victim.getY() <= ring.origin.y + 0.85D;
                if (groundedEnough && Math.abs(horizDist - r) <= 1.15D) {
                    ring.hitIds.add(victim.getUUID());
                    victim.hurt(this.damageSources().mobAttack(this), ring.damage);
                    double len = Math.max(0.1D, horizDist);
                    victim.push((dx / len) * 0.65D, 0.42D, (dz / len) * 0.65D);
                    victim.hurtMarked = true;
                }
            }
        }
    }

    private void acquireBlindDashAim(LivingEntity fallbackTarget, boolean emitSpeech) {
        // 优先侦测附近飞行的干扰投射物（如雪球/箭矢），若玩家潜行或投射物更近可引偏盲眼冲锋
        List<Projectile> nearbyProjectiles = this.level().getEntitiesOfClass(Projectile.class,
                this.getBoundingBox().inflate(22.0D),
                p -> p.isAlive() && p.getDeltaMovement().lengthSqr() > 0.04D && this.distanceToSqr(p) > 4.0D);

        List<Player> players = this.level().getEntitiesOfClass(Player.class,
                this.getBoundingBox().inflate(32.0D),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator());

        Player noisyPlayer = null;
        double bestNoisyDist = Double.MAX_VALUE;
        Player anyPlayer = null;
        double bestAnyDist = Double.MAX_VALUE;

        for (Player p : players) {
            double d = this.distanceToSqr(p);
            boolean sneaking = p.isShiftKeyDown();
            boolean noisy = !sneaking && (p.isSprinting() || p.swinging || p.getDeltaMovement().horizontalDistanceSqr() > 0.025D);
            if (noisy && d < bestNoisyDist) {
                bestNoisyDist = d;
                noisyPlayer = p;
            }
            if (!sneaking && d < bestAnyDist) {
                bestAnyDist = d;
                anyPlayer = p;
            }
        }

        Vec3 aimPos = null;
        if (!nearbyProjectiles.isEmpty() && (noisyPlayer == null || this.random.nextFloat() < 0.65F)) {
            Projectile decoy = nearbyProjectiles.get(0);
            aimPos = decoy.position().add(decoy.getDeltaMovement().scale(4.0D));
            if (emitSpeech) {
                ModNetwork.sendSpeechBubble(this, "「……那里的异响？！休想瞒过我的双耳！」", getSpeechBorderRgb(), 75);
            }
        } else if (noisyPlayer != null) {
            aimPos = noisyPlayer.position();
            if (emitSpeech) {
                String name = noisyPlayer.getName().getString();
                ModNetwork.sendSpeechBubble(this, "「" + name + "……你的心跳声太吵了！」", getSpeechBorderRgb(), 80);
            }
        } else if (anyPlayer != null) {
            aimPos = anyPlayer.position();
            if (emitSpeech) {
                String name = anyPlayer.getName().getString();
                ModNetwork.sendSpeechBubble(this, "「" + name + "……你的心跳声太吵了！」", getSpeechBorderRgb(), 80);
            }
        } else if (!players.isEmpty()) {
            // 全员潜行静步：盲目偏转 25°~45°
            Player sneakingTarget = players.get(0);
            Vec3 toSneaker = sneakingTarget.position().subtract(this.position());
            Vec3 flat = new Vec3(toSneaker.x, 0.0D, toSneaker.z);
            if (flat.lengthSqr() > 1e-4) {
                double offsetRad = Math.toRadians((this.random.nextBoolean() ? 1 : -1) * (25.0D + this.random.nextDouble() * 20.0D));
                this.dashDir = rotateHorizontal(flat.normalize(), offsetRad);
            } else {
                this.dashDir = getHorizontalFacing();
            }
            if (emitSpeech) {
                ModNetwork.sendSpeechBubble(this, "「屏息藏匿了吗……就算盲目挥刃，也要将黑暗撕裂！」", getSpeechBorderRgb(), 75);
            }
            faceDirection(this.dashDir);
            return;
        } else if (fallbackTarget != null) {
            aimPos = fallbackTarget.position();
        }

        if (aimPos != null) {
            Vec3 to = aimPos.subtract(this.position());
            Vec3 flat = new Vec3(to.x, 0.0D, to.z);
            this.dashDir = flat.lengthSqr() > 1e-4 ? flat.normalize() : getHorizontalFacing();
        } else {
            this.dashDir = getHorizontalFacing();
        }
        faceDirection(this.dashDir);
    }

    private void faceDirection(Vec3 dir) {
        if (dir.horizontalDistanceSqr() > 1e-4) {
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F;
            this.setYRot(yaw);
            this.yBodyRot = yaw;
            this.yHeadRot = yaw;
        }
    }

    private void handleBlindDash(LivingEntity target) {
        this.dashPhaseTick++;
        int windup = dashChainCount == 0 ? 14 : 8;
        int dashEnd = windup + 14;

        if (dashPhaseTick == 1) {
            this.level().playSound(null, this.getX(), this.getY() + 1.6D, this.getZ(),
                    SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.0F, 1.1F);
        }

        if (dashPhaseTick < windup) {
            this.getNavigation().stop();
            faceDirection(this.dashDir);
            if (dashPhaseTick % 3 == 0 && this.level() instanceof ServerLevel sl) {
                for (int i = 1; i <= 5; i++) {
                    Vec3 pt = this.position().add(dashDir.scale(i * 1.4D)).add(0.0D, 0.35D, 0.0D);
                    sl.sendParticles(getAccentDust(), pt.x, pt.y, pt.z, 1, 0.1D, 0.1D, 0.1D, 0.0D);
                }
            }
            return;
        }

        if (dashPhaseTick == windup) {
            this.dashMoving = true;
            this.dashHitIds.clear();
            this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                    SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.25F, 1.25F);
        }

        if (dashPhaseTick >= windup && dashPhaseTick <= dashEnd && this.dashMoving) {
            double speed = isPhaseTwo() ? 1.35D : 1.18D;
            this.setDeltaMovement(dashDir.x * speed, Math.min(this.getDeltaMovement().y, 0.0D), dashDir.z * speed);
            this.hurtMarked = true;
            faceDirection(this.dashDir);

            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(getAccentDust(), this.getX(), this.getY() + 1.4D, this.getZ(), 6, 0.45D, 0.65D, 0.45D, 0.0D);
                sl.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 1.0D, this.getZ(), 3, 0.4D, 0.5D, 0.4D, 0.03D);
            }

            // 1. 检测正面玩家举盾拦截或冲撞伤害
            AABB hitBox = this.getBoundingBox().inflate(0.95D, 0.4D, 0.95D);
            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                    e -> e != this && e.isAlive()
                            && !dashHitIds.contains(e.getUUID())
                            && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                dashHitIds.add(victim.getUUID());
                if (victim instanceof Player player && isHeadOnShieldBlock(player)) {
                    player.getUseItem().hurtAndBreak(7, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                    this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.6F, 0.78F);
                    player.push(dashDir.x * 0.55D, 0.16D, dashDir.z * 0.55D);
                    player.hurtMarked = true;
                    this.ticksSinceMeleeHit = 0;
                    enterStunned(DASH_STUN_TICKS, "shield_dash");
                    return;
                }
                victim.hurt(this.damageSources().mobAttack(this), isPhaseTwo() ? 15.0F : 13.0F);
                victim.push(dashDir.x * 1.15D, 0.36D, dashDir.z * 1.15D);
                victim.hurtMarked = true;
                this.ticksSinceMeleeHit = 0;
            }

            // 2. 检测撞上古城石柱 / 实心墙
            if (isWallCrashAhead()) {
                this.level().playSound(null, this.getX(), this.getY() + 1.5D, this.getZ(),
                        SoundEvents.STONE_BREAK, SoundSource.HOSTILE, 1.7F, 0.65F);
                enterStunned(DASH_STUN_TICKS, "wall_crash");
                return;
            }
            return;
        }

        // 冲刺结束
        this.dashMoving = false;
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);

        // 二阶段允许二连折返突刺
        if (isPhaseTwo() && dashChainCount == 0 && dashPhaseTick == dashEnd + 2) {
            dashChainCount = 1;
            dashPhaseTick = 0;
            acquireBlindDashAim(target, false);
            return;
        }

        if (dashPhaseTick >= dashEnd + 8) {
            endAction(isPhaseTwo() ? 18 : 26);
        }
    }

    private boolean isWallCrashAhead() {
        if (this.horizontalCollision) {
            return true;
        }
        Vec3 checkPos1 = this.position().add(dashDir.scale(1.35D)).add(0.0D, 0.7D, 0.0D);
        Vec3 checkPos2 = this.position().add(dashDir.scale(1.35D)).add(0.0D, 1.9D, 0.0D);
        BlockPos bp1 = BlockPos.containing(checkPos1);
        BlockPos bp2 = BlockPos.containing(checkPos2);
        return this.level().getBlockState(bp1).blocksMotion()
                && this.level().getBlockState(bp2).blocksMotion();
    }

    private void updateEchoBeamAim(LivingEntity target) {
        this.beamOrigin = this.position().add(0.0D, 2.0D, 0.0D);
        if (target != null && target.isAlive()) {
            Vec3 to = target.getEyePosition().subtract(this.beamOrigin);
            if (to.lengthSqr() > 1e-4) {
                this.beamDir = to.normalize();
                faceDirection(new Vec3(this.beamDir.x, 0.0D, this.beamDir.z));
                return;
            }
        }
        this.beamDir = getHorizontalFacing();
    }

    private void handleEchoBeam(LivingEntity target) {
        if (actionTimer == 1) {
            this.level().playSound(null, this.getX(), this.getY() + 2.0D, this.getZ(),
                    SoundEvents.WARDEN_SONIC_CHARGE, SoundSource.HOSTILE, 2.2F, 0.92F);
            ModNetwork.sendSpeechBubble(this, "「裂胸聚鸣——见证深渊回声穿透万物！」", getSpeechBorderRgb(), 80);
        }

        // 前 14t 柔和追踪目标，15~26t 彻底锁定预警线方便玩家走位躲避
        if (actionTimer <= 14 && target != null && target.isAlive()) {
            updateEchoBeamAim(target);
        }

        if (actionTimer <= ECHO_TELEGRAPH_TICKS) {
            this.getNavigation().stop();
            faceDirection(new Vec3(this.beamDir.x, 0.0D, this.beamDir.z));
            if (actionTimer % 2 == 1 && this.level() instanceof ServerLevel sl) {
                Vec3 flatDir = new Vec3(beamDir.x, 0.0D, beamDir.z);
                if (flatDir.lengthSqr() > 1e-4) flatDir = flatDir.normalize();
                else flatDir = getHorizontalFacing();
                // 地面青色直线预警带
                for (double d = 1.2D; d <= 18.0D; d += 0.9D) {
                    Vec3 gPt = this.position().add(flatDir.scale(d));
                    sl.sendParticles(CYAN_DUST, gPt.x, this.getY() + 0.18D, gPt.z, 2, 0.16D, 0.04D, 0.16D, 0.0D);
                }
                // 胸口聚能光团
                Vec3 chest = this.position().add(flatDir.scale(0.85D)).add(0.0D, 2.05D, 0.0D);
                sl.sendParticles(ParticleTypes.SCULK_CHARGE_POP, chest.x, chest.y, chest.z, 4, 0.3D, 0.3D, 0.3D, 0.04D);
            }
            return;
        }

        if (actionTimer == ECHO_TELEGRAPH_TICKS + 1 && !beamFired) {
            beamFired = true;
            fireEchoBeam();
            return;
        }

        // 34~54t 为裂胸后摇期：胸甲散出蒸汽，远程音壁失效，弓箭可稳定命中
        if (actionTimer >= ECHO_RECOVERY_START && actionTimer % 3 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 2.1D, this.getZ(), 4, 0.4D, 0.3D, 0.4D, 0.03D);
        }

        if (actionTimer >= 54) {
            endAction(isPhaseTwo() ? 18 : 26);
        }
    }

    private void fireEchoBeam() {
        this.level().playSound(null, this.getX(), this.getY() + 2.0D, this.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 2.6F, 0.88F);

        double range = 20.0D;
        Vec3 origin = this.position().add(0.0D, 2.0D, 0.0D);
        Vec3 dir = this.beamDir.lengthSqr() > 1e-4 ? this.beamDir.normalize() : getHorizontalFacing();

        if (this.level() instanceof ServerLevel sl) {
            for (double d = 1.0D; d <= range; d += 1.1D) {
                Vec3 pt = origin.add(dir.scale(d));
                sl.sendParticles(ParticleTypes.SONIC_BOOM, pt.x, pt.y, pt.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                sl.sendParticles(getAccentDust(), pt.x, pt.y, pt.z, 5, 0.38D, 0.38D, 0.38D, 0.0D);
            }
        }

        Set<UUID> hitIds = new HashSet<>();
        float dmg = isPhaseTwo() ? 18.0F : 15.0F;
        AABB beamBounds = new AABB(origin, origin.add(dir.scale(range))).inflate(2.2D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, beamBounds,
                e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            if (hitIds.contains(victim.getUUID())) {
                continue;
            }
            Vec3 victimCenter = victim.position().add(0.0D, victim.getBbHeight() * 0.5D, 0.0D);
            Vec3 toVictim = victimCenter.subtract(origin);
            double proj = toVictim.dot(dir);
            if (proj < 0.0D || proj > range) {
                continue;
            }
            Vec3 closest = origin.add(dir.scale(proj));
            if (closest.distanceToSqr(victimCenter) <= 1.75D * 1.75D) {
                hitIds.add(victim.getUUID());
                victim.hurt(this.damageSources().sonicBoom(this), dmg);
                victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0));
                victim.push(dir.x * 1.25D, 0.38D, dir.z * 1.25D);
                victim.hurtMarked = true;
            }
        }
    }

    private void spawnEchoCocoons() {
        int count = isPhaseTwo() ? 3 : 2;
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 1.8F, 0.8F);

        double baseAngle = this.random.nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < count; i++) {
            double ang = baseAngle + (Math.PI * 2.0D * i) / count;
            double dist = 5.0D + this.random.nextDouble() * 3.0D;
            double cx = this.getX() + Math.cos(ang) * dist;
            double cz = this.getZ() + Math.sin(ang) * dist;
            double cy = this.getY();
            if (this.level() instanceof ServerLevel sl) {
                int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(cx), Mth.floor(cz));
                if (Math.abs(surfY - this.getY()) <= 5.0D) {
                    cy = surfY;
                }
                sl.sendParticles(CYAN_DUST, cx, cy + 1.0D, cz, 16, 0.45D, 0.8D, 0.45D, 0.0D);
            }
            activeCocoons.add(new EchoCocoon(new Vec3(cx, cy, cz)));
        }

        broadcastActionBarNearby(Component.literal("幽匿尖啸骨茧已生成（" + count + " 枚）！10 秒内近战挥击或射击击碎它们！")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
    }

    private void tickEchoCocoons() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Iterator<EchoCocoon> it = activeCocoons.iterator();
        while (it.hasNext()) {
            EchoCocoon c = it.next();
            c.ticksLeft--;
            if (c.hitIcd > 0) {
                c.hitIcd--;
            }

            Vec3 center = c.pos.add(0.0D, 1.05D, 0.0D);

            // 1. 投射物命中判定（1.4 格内）
            List<Projectile> hits = sl.getEntitiesOfClass(Projectile.class,
                    new AABB(center, center).inflate(1.4D),
                    Projectile::isAlive);
            for (Projectile proj : hits) {
                float projDmg = (proj instanceof AbstractArrow) ? 8.0F : 4.0F;
                c.hp -= projDmg;
                proj.discard();
                sl.playSound(null, center.x, center.y, center.z,
                        SoundEvents.SCULK_BLOCK_BREAK, SoundSource.HOSTILE, 1.2F, 1.3F);
                sl.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 10, 0.4D, 0.5D, 0.4D, 0.12D);
                if (c.hp <= 0.0F) {
                    break;
                }
            }

            // 2. 玩家近战挥击判定（3.8 格内面向骨茧，每击 4 点伤害，6t ICD）
            if (c.hp > 0.0F && c.hitIcd <= 0) {
                List<Player> swingers = sl.getEntitiesOfClass(Player.class,
                        new AABB(center, center).inflate(3.8D),
                        p -> p.isAlive() && !p.isSpectator() && p.swinging);
                for (Player p : swingers) {
                    Vec3 toCocoon = center.subtract(p.getEyePosition());
                    if (toCocoon.lengthSqr() <= 3.8D * 3.8D && toCocoon.lengthSqr() > 1e-4) {
                        if (p.getViewVector(1.0F).normalize().dot(toCocoon.normalize()) > 0.45D) {
                            c.hp -= 4.0F;
                            c.hitIcd = 6;
                            sl.playSound(null, center.x, center.y, center.z,
                                    SoundEvents.SCULK_BLOCK_BREAK, SoundSource.PLAYERS, 1.25F, 1.25F);
                            sl.playSound(null, center.x, center.y, center.z,
                                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.4F);
                            sl.sendParticles(ParticleTypes.CRIT, center.x, center.y, center.z, 10, 0.4D, 0.5D, 0.4D, 0.14D);
                            break;
                        }
                    }
                }
            }

            // 提前击碎
            if (c.hp <= 0.0F) {
                sl.playSound(null, center.x, center.y, center.z,
                        SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 1.3F, 1.2F);
                sl.playSound(null, center.x, center.y, center.z,
                        SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9F, 1.35F);
                sl.sendParticles(CYAN_DUST, center.x, center.y, center.z, 22, 0.55D, 0.75D, 0.55D, 0.0D);
                sl.sendParticles(ParticleTypes.SCULK_SOUL, center.x, center.y, center.z, 12, 0.45D, 0.6D, 0.45D, 0.08D);
                it.remove();
                continue;
            }

            // 倒计时归零 -> 引爆范围音波 + 4 秒黑暗
            if (c.ticksLeft <= 0) {
                sl.playSound(null, center.x, center.y, center.z,
                        SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.6F, 1.15F);
                sl.sendParticles(ParticleTypes.SONIC_BOOM, center.x, center.y, center.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
                sl.sendParticles(VIOLET_DUST, center.x, center.y, center.z, 28, 1.6D, 1.0D, 1.6D, 0.0D);
                sl.sendParticles(OBSIDIAN_DUST, center.x, center.y, center.z, 24, 1.8D, 1.0D, 1.8D, 0.0D);

                float blastDmg = isPhaseTwo() ? 12.0F : 10.0F;
                for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class,
                        new AABB(center, center).inflate(6.5D),
                        e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                    victim.hurt(this.damageSources().sonicBoom(this), blastDmg);
                    victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0)); // 4s Darkness
                }
                it.remove();
                continue;
            }

            // 青黑脉冲光柱可视化（临近引爆脉动加快）
            int pulseInterval = c.ticksLeft < 60 ? 2 : 4;
            if (c.ticksLeft % pulseInterval == 0) {
                for (double dy = 0.2D; dy <= 2.2D; dy += 0.5D) {
                    sl.sendParticles(OBSIDIAN_DUST, c.pos.x, c.pos.y + dy, c.pos.z, 2, 0.22D, 0.08D, 0.22D, 0.0D);
                    sl.sendParticles(c.ticksLeft < 60 ? VIOLET_DUST : CYAN_DUST,
                            c.pos.x, c.pos.y + dy, c.pos.z, 2, 0.3D, 0.1D, 0.3D, 0.0D);
                }
                sl.sendParticles(ParticleTypes.SCULK_SOUL, center.x, center.y + 0.5D, center.z, 1, 0.25D, 0.25D, 0.25D, 0.04D);
                if (c.ticksLeft == 60 || c.ticksLeft == 30 || c.ticksLeft == 15) {
                    sl.playSound(null, center.x, center.y, center.z,
                            SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 1.1F, 1.4F);
                }
            }
        }
    }

    private void handleSculkSiphon() {
        this.getNavigation().stop();
        if (actionTimer == 1) {
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 1.6F, 0.72F);
            ModNetwork.sendSpeechBubble(this, "「躲在暗处不敢近身吗……那就看着幽匿将我重塑吧！」", getSpeechBorderRgb(), 80);
            broadcastActionBarNearby(Component.literal("深渊监守者正在「幽匿噬魂」持续回血！快近战重击打断！")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }

        if (actionTimer % 10 == 0 && this.isAlive()) {
            float healAmt = isPhaseTwo() ? 8.0F : 6.0F;
            this.heal(healAmt);
            this.level().playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                    SoundEvents.SCULK_CATALYST_BLOOM, SoundSource.HOSTILE, 1.1F, 1.05F);
        }

        if (actionTimer % 3 == 0 && this.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 6; i++) {
                double a = (Math.PI * 2.0D * i) / 6.0D + actionTimer * 0.14D;
                double r = 2.6D - ((actionTimer % 18) / 18.0D) * 1.8D;
                double y = 0.25D + ((actionTimer % 18) / 18.0D) * 2.2D;
                sl.sendParticles(getAccentDust(),
                        this.getX() + Math.cos(a) * r,
                        this.getY() + y,
                        this.getZ() + Math.sin(a) * r,
                        1, 0.05D, 0.05D, 0.05D, 0.0D);
            }
            sl.sendParticles(ParticleTypes.SCULK_SOUL,
                    this.getX(), this.getY() + 1.4D, this.getZ(), 2, 0.5D, 0.6D, 0.5D, 0.04D);
        }

        if (actionTimer >= 70 || this.getHealth() >= this.getMaxHealth()) {
            endAction(isPhaseTwo() ? 16 : 24);
        }
    }

    private void handleBoneSpikeEruption(LivingEntity target) {
        // Stage 1 — 蓄力跃空（actionTimer 1..15）
        if (actionTimer == 1) {
            this.getNavigation().stop();
            faceDirection(this.spikeLeapDir);
            this.level().playSound(null, this.getX(), this.getY() + 1.6D, this.getZ(),
                    SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 1.7F, 0.78F);
            this.level().playSound(null, this.getX(), this.getY() + 1.6D, this.getZ(),
                    SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.5F, 0.72F);
            ModNetwork.sendSpeechBubble(this, "「碎骨成狱——皆归深渊！」", getSpeechBorderRgb(), 75);
        }

        if (actionTimer <= 4 && target != null && target.isAlive()) {
            Vec3 to = target.position().subtract(this.position());
            Vec3 flat = new Vec3(to.x, 0.0D, to.z);
            if (flat.lengthSqr() > 1e-4) {
                this.spikeLeapDir = flat.normalize();
                this.spikeLeapTargetDist = Mth.clamp(flat.length(), 2.0D, 12.0D);
                faceDirection(this.spikeLeapDir);
            }
        }

        if (actionTimer == 5 && !spikeLaunched) {
            spikeLaunched = true;
            double horiz = Mth.clamp(spikeLeapTargetDist * 0.085D, 0.24D, 0.66D);
            this.setDeltaMovement(spikeLeapDir.x * horiz, 0.96D, spikeLeapDir.z * horiz);
            this.hurtMarked = true;
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.SCULK_SOUL, this.getX(), this.getY() + 0.3D, this.getZ(), 18, 0.85D, 0.25D, 0.85D, 0.08D);
                sl.sendParticles(OBSIDIAN_DUST, this.getX(), this.getY() + 0.2D, this.getZ(), 24, 1.0D, 0.2D, 1.0D, 0.0D);
                sl.sendParticles(getAccentDust(), this.getX(), this.getY() + 0.4D, this.getZ(), 18, 0.9D, 0.3D, 0.9D, 0.0D);
            }
        }

        // Stage 2 — 滞空聚能与俯冲猛砸（actionTimer 16..28 直到落地）
        if (!spikeImpacted) {
            if (actionTimer >= 16 && actionTimer <= 20) {
                Vec3 vel = this.getDeltaMovement();
                this.setDeltaMovement(vel.x * 0.72D, Math.max(vel.y * 0.45D, -0.04D), vel.z * 0.72D);
                this.hurtMarked = true;
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(getAccentDust(), this.getX(), this.getY() + 2.4D, this.getZ(), 8, 0.95D, 0.55D, 0.95D, 0.0D);
                    sl.sendParticles(BONE_BLOCK_PARTICLE, this.getX(), this.getY() + 2.2D, this.getZ(), 6, 0.85D, 0.45D, 0.85D, 0.06D);
                }
            } else if (actionTimer >= 21) {
                Vec3 vel = this.getDeltaMovement();
                this.setDeltaMovement(vel.x * 0.25D, -1.35D, vel.z * 0.25D);
                this.hurtMarked = true;
            }

            if (actionTimer >= 22 && (this.onGround() || actionTimer >= 28)) {
                spikeImpacted = true;
                spikeImpactTick = actionTimer;
                performBoneSpikeSlamImpact();
            }
            return;
        }

        // Stage 3 & 4 — 保持双刃插地引导，逐环绘制地面预警并破土爆发 3D 巨型骨刺
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);

        if (this.level() instanceof ServerLevel sl) {
            if (actionTimer % 3 == 0) {
                sl.sendParticles(getAccentDust(), this.getX(), this.getY() + 0.35D, this.getZ(), 8, 1.1D, 0.2D, 1.1D, 0.0D);
            }
            for (ScheduledSpikeRing ring : scheduledSpikeRings) {
                if (ring.erupted) {
                    continue;
                }
                if (actionTimer >= ring.telegraphStartTick && actionTimer < ring.eruptAtTick && (actionTimer - ring.telegraphStartTick) % 2 == 0) {
                    for (SpikePoint sp : ring.points) {
                        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.pos.x, sp.pos.y + 0.12D, sp.pos.z, 2, 0.35D, 0.05D, 0.35D, 0.01D);
                        sl.sendParticles(ParticleTypes.CRIT, sp.pos.x, sp.pos.y + 0.18D, sp.pos.z, 2, 0.38D, 0.08D, 0.38D, 0.03D);
                        sl.sendParticles(BONE_BLOCK_PARTICLE, sp.pos.x, sp.pos.y + 0.1D, sp.pos.z, 3, 0.32D, 0.06D, 0.32D, 0.04D);
                    }
                }
                if (actionTimer == ring.eruptAtTick) {
                    ring.erupted = true;
                    eruptBoneSpikeRing(sl, ring);
                }
            }
        }

        if (actionTimer >= spikeFinalRingTick + 20) {
            scheduledSpikeRings.clear();
            endAction(isPhaseTwo() ? 18 : 26);
        }
    }

    private void performBoneSpikeSlamImpact() {
        this.setDeltaMovement(0.0D, Math.min(this.getDeltaMovement().y, 0.0D), 0.0D);
        this.hurtMarked = true;

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.WITHER_BREAK_BLOCK, SoundSource.HOSTILE, 1.4F, 0.72F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.WARDEN_SONIC_BOOM, SoundSource.HOSTILE, 1.35F, 0.76F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.3F, 0.68F);

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(DEEPSLATE_PARTICLE, this.getX(), this.getY() + 0.3D, this.getZ(), 36, 1.8D, 0.35D, 1.8D, 0.18D);
            sl.sendParticles(BONE_BLOCK_PARTICLE, this.getX(), this.getY() + 0.4D, this.getZ(), 28, 1.6D, 0.45D, 1.6D, 0.16D);
            for (int i = 0; i < 24; i++) {
                double a = (Math.PI * 2.0D * i) / 24.0D;
                sl.sendParticles(ParticleTypes.SCULK_SOUL,
                        this.getX() + Math.cos(a) * 2.8D, this.getY() + 0.35D, this.getZ() + Math.sin(a) * 2.8D,
                        1, 0.12D, 0.15D, 0.12D, 0.06D);
            }
        }

        // 近身砸地即时冲击（4.0 格内，可正面举盾抵挡）
        float slamDmg = isPhaseTwo() ? 13.0F : 10.0F;
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class,
                this.getBoundingBox().inflate(4.0D, 1.8D, 4.0D),
                e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 flat = new Vec3(kb.x, 0.0D, kb.z);
            if (flat.lengthSqr() > 1e-4) flat = flat.normalize();

            if (victim instanceof Player player && isHeadOnShieldBlock(player)) {
                player.getUseItem().hurtAndBreak(6, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.5F, 0.82F);
                player.push(flat.x * 0.55D, 0.15D, flat.z * 0.55D);
                player.hurtMarked = true;
                this.ticksSinceMeleeHit = 0;
                continue;
            }

            victim.hurt(this.damageSources().mobAttack(this), slamDmg);
            victim.push(flat.x * 0.95D, 0.38D, flat.z * 0.95D);
            victim.hurtMarked = true;
            this.ticksSinceMeleeHit = 0;
        }

        // 规划 3 圈（二阶段 4 圈）同心扩展骨刺阵，紧贴地表且绝不破坏方块
        scheduledSpikeRings.clear();
        if (this.level() instanceof ServerLevel sl) {
            double angleOffset = this.random.nextDouble() * Math.PI * 2.0D;
            scheduledSpikeRings.add(buildSpikeRing(sl, 4.5D, 8, angleOffset, spikeImpactTick, spikeImpactTick + 10));
            scheduledSpikeRings.add(buildSpikeRing(sl, 8.2D, 12, angleOffset + Math.PI / 12.0D, spikeImpactTick + 10, spikeImpactTick + 20));
            scheduledSpikeRings.add(buildSpikeRing(sl, 11.8D, 16, angleOffset + Math.PI / 8.0D, spikeImpactTick + 20, spikeImpactTick + 30));
            spikeFinalRingTick = spikeImpactTick + 30;
            if (isPhaseTwo()) {
                scheduledSpikeRings.add(buildSpikeRing(sl, 14.5D, 18, angleOffset + Math.PI / 18.0D, spikeImpactTick + 30, spikeImpactTick + 40));
                spikeFinalRingTick = spikeImpactTick + 40;
            }
        } else {
            spikeFinalRingTick = spikeImpactTick + 30;
        }
    }

    private ScheduledSpikeRing buildSpikeRing(ServerLevel sl, double radius, int count, double angleOffset,
                                              int telegraphStart, int eruptAt) {
        List<SpikePoint> pts = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double ang = angleOffset + (Math.PI * 2.0D * i) / count;
            double rx = Math.cos(ang);
            double rz = Math.sin(ang);
            double px = this.getX() + rx * radius;
            double pz = this.getZ() + rz * radius;
            double py = findLocalGroundY(sl, px, this.getY(), pz);
            pts.add(new SpikePoint(new Vec3(px, py, pz), rx, rz));
        }
        return new ScheduledSpikeRing(telegraphStart, eruptAt, pts);
    }

    private double findLocalGroundY(ServerLevel sl, double x, double refY, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int startY = Mth.floor(refY);

        // 若目标点处于实心方块内，向上寻找最近的非阻挡地表（兼容山地与地下古城）
        if (sl.getBlockState(new BlockPos(bx, startY, bz)).blocksMotion()) {
            for (int dy = 1; dy <= 4; dy++) {
                BlockPos pos = new BlockPos(bx, startY + dy, bz);
                if (!sl.getBlockState(pos).blocksMotion() && sl.getBlockState(pos.below()).blocksMotion()) {
                    return pos.getY();
                }
            }
        } else {
            // 否则向下寻找最近的实心地面
            for (int dy = 0; dy <= 6; dy++) {
                BlockPos pos = new BlockPos(bx, startY - dy, bz);
                if (sl.getBlockState(pos).blocksMotion() && !sl.getBlockState(pos.above()).blocksMotion()) {
                    return pos.getY() + 1.0D;
                }
            }
        }
        return refY;
    }

    private void eruptBoneSpikeRing(ServerLevel sl, ScheduledSpikeRing ring) {
        sl.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.TRIDENT_HIT, SoundSource.HOSTILE, 1.5F, 0.72F);
        sl.playSound(null, this.getX(), this.getY() + 1.0D, this.getZ(),
                SoundEvents.BONE_BLOCK_BREAK, SoundSource.HOSTILE, 1.8F, 0.65F);

        Set<UUID> ringHitIds = new HashSet<>();
        float spikeDmg = isPhaseTwo() ? 11.5F : 9.0F;

        for (SpikePoint sp : ring.points) {
            spawnBoneSpikeDisplay(sl, sp);

            sl.sendParticles(BONE_BLOCK_PARTICLE, sp.pos.x, sp.pos.y + 1.2D, sp.pos.z, 12, 0.35D, 0.95D, 0.35D, 0.14D);
            sl.sendParticles(ParticleTypes.SCULK_SOUL, sp.pos.x, sp.pos.y + 0.8D, sp.pos.z, 3, 0.25D, 0.65D, 0.25D, 0.05D);

            AABB hitBox = new AABB(
                    sp.pos.x - 1.45D, sp.pos.y - 0.5D, sp.pos.z - 1.45D,
                    sp.pos.x + 1.45D, sp.pos.y + 3.8D, sp.pos.z + 1.45D);
            for (LivingEntity victim : sl.getEntitiesOfClass(LivingEntity.class, hitBox,
                    e -> e != this && e.isAlive()
                            && !ringHitIds.contains(e.getUUID())
                            && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                double dx = victim.getX() - sp.pos.x;
                double dz = victim.getZ() - sp.pos.z;
                if (dx * dx + dz * dz <= 1.45D * 1.45D) {
                    ringHitIds.add(victim.getUUID());
                    victim.hurt(this.damageSources().mobAttack(this), spikeDmg);
                    victim.push(sp.radialX * 0.35D, 0.58D, sp.radialZ * 0.35D);
                    victim.hurtMarked = true;
                }
            }
        }
    }

    private void spawnBoneSpikeDisplay(ServerLevel sl, SpikePoint sp) {
        // 沿径向微微向外倾斜 14°~22°（轴 = Up × Radial = (rz, 0, -rx)）
        float tiltRad = (14.0F + this.random.nextFloat() * 8.0F) * Mth.DEG_TO_RAD;
        Vector3f tiltAxis = new Vector3f((float) sp.radialZ, 0.0F, (float) -sp.radialX);
        Quaternionf outwardTilt = tiltAxis.lengthSquared() > 1e-4F
                ? Axis.of(tiltAxis.normalize()).rotation(tiltRad)
                : new Quaternionf();
        Quaternionf tipTilt = new Quaternionf(outwardTilt).mul(Axis.YP.rotationDegrees(45.0F));

        BlockState boneState = Blocks.BONE_BLOCK.defaultBlockState();
        float shaftHeight = 2.6F + this.random.nextFloat() * 0.6F;
        float tipHeight = shaftHeight + 1.15F;

        // 1. 粗壮主骨刺柱体
        spawnSingleSpikePiece(sl, sp.pos, boneState,
                new Transformation(new Vector3f(-0.27F, -2.5F, -0.27F), outwardTilt, new Vector3f(0.54F, 0.25F, 0.54F), new Quaternionf()),
                new Transformation(new Vector3f(-0.27F, -0.35F, -0.27F), outwardTilt, new Vector3f(0.54F, shaftHeight, 0.54F), new Quaternionf()),
                18, 23);

        // 2. 旋转 45° 的尖锐内芯骨尖，形成锋利立体棱角剪影
        spawnSingleSpikePiece(sl, sp.pos, boneState,
                new Transformation(new Vector3f(-0.15F, -2.6F, -0.15F), tipTilt, new Vector3f(0.30F, 0.25F, 0.30F), new Quaternionf()),
                new Transformation(new Vector3f(-0.15F, -0.25F, -0.15F), tipTilt, new Vector3f(0.30F, tipHeight, 0.30F), new Quaternionf()),
                18, 23);
    }

    private void spawnSingleSpikePiece(ServerLevel sl, Vec3 pos, BlockState state,
                                       Transformation undergroundTrans, Transformation eruptedTrans,
                                       int retractStartAge, int maxAge) {
        Display.BlockDisplay display = EntityType.BLOCK_DISPLAY.create(sl);
        if (display == null) {
            return;
        }
        display.setPos(pos.x, pos.y, pos.z);
        display.setNoGravity(true);
        display.setInvulnerable(true);
        display.noPhysics = true;
        applyBlockDisplayNbt(display, state, undergroundTrans, 0, 0);
        sl.addFreshEntity(display);
        activeBoneSpikes.add(new ActiveBoneSpike(
                display.getUUID(), state, eruptedTrans, undergroundTrans, retractStartAge, maxAge));
    }

    private static void applyBlockDisplayNbt(Display.BlockDisplay display, BlockState state,
                                             Transformation transformation,
                                             int interpolationDuration, int startInterpolation) {
        CompoundTag tag = display.saveWithoutId(new CompoundTag());
        tag.put(Display.BlockDisplay.TAG_BLOCK_STATE, NbtUtils.writeBlockState(state));
        Transformation.EXTENDED_CODEC.encodeStart(NbtOps.INSTANCE, transformation)
                .result()
                .ifPresent(encoded -> tag.put(Display.TAG_TRANSFORMATION, encoded));
        tag.putInt(Display.TAG_INTERPOLATION_DURATION, interpolationDuration);
        tag.putInt(Display.TAG_START_INTERPOLATION, startInterpolation);
        tag.putFloat(Display.TAG_VIEW_RANGE, 1.5F);
        display.load(tag);
    }

    private void tickActiveBoneSpikes() {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        Iterator<ActiveBoneSpike> it = activeBoneSpikes.iterator();
        while (it.hasNext()) {
            ActiveBoneSpike spike = it.next();
            spike.age++;
            Entity entity = sl.getEntity(spike.entityUuid);
            if (!(entity instanceof Display.BlockDisplay display) || !display.isAlive()) {
                it.remove();
                continue;
            }
            if (spike.age == 1) {
                applyBlockDisplayNbt(display, spike.blockState, spike.eruptedTrans, 4, 0);
            } else if (spike.age == spike.retractStartAge) {
                applyBlockDisplayNbt(display, spike.blockState, spike.retractedTrans, 5, 0);
            } else if (spike.age >= spike.maxAge) {
                display.discard();
                it.remove();
            }
        }
    }

    private void cleanupBoneSpikes() {
        if (this.level() instanceof ServerLevel sl) {
            for (ActiveBoneSpike spike : activeBoneSpikes) {
                Entity entity = sl.getEntity(spike.entityUuid);
                if (entity != null) {
                    entity.discard();
                }
            }
        }
        activeBoneSpikes.clear();
    }

    private static Vec3 rotateHorizontal(Vec3 dir, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        return new Vec3(dir.x * cos - dir.z * sin, 0.0D, dir.x * sin + dir.z * cos).normalize();
    }

    private void broadcastNearby(Component msg) {
        if (this.level().isClientSide()) return;
        for (ServerPlayer player : this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(52.0D))) {
            player.sendSystemMessage(msg);
        }
    }

    private void broadcastActionBarNearby(Component msg) {
        if (this.level().isClientSide()) return;
        for (ServerPlayer player : this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(52.0D))) {
            player.displayClientMessage(msg, true);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide()) {
            if (this.level() instanceof ServerLevel sl) {
                for (EchoCocoon c : activeCocoons) {
                    sl.sendParticles(ParticleTypes.SCULK_SOUL, c.pos.x, c.pos.y + 1.0D, c.pos.z, 10, 0.4D, 0.6D, 0.4D, 0.06D);
                }
            }
            activeCocoons.clear();
            activeShockwaves.clear();
            scheduledSpikeRings.clear();
            cleanupBoneSpikes();

            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.WARDEN_DEATH, SoundSource.HOSTILE, 1.8F, 0.78F);
            ModNetwork.sendSpeechBubble(this, "「……终于……耳边……彻底安静下来了……」", getSpeechBorderRgb(), 90);
            this.spawnAtLocation(ModItems.ABYSSAL_ECHO_HEART.get());
        }
    }

    @Override
    public void remove(Entity.RemovalReason reason) {
        if (!this.level().isClientSide()) {
            scheduledSpikeRings.clear();
            cleanupBoneSpikes();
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
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PhaseTwo", isPhaseTwo());
        tag.putBoolean("IntroSpoken", introSpoken);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        boolean phaseTwo = tag.getBoolean("PhaseTwo");
        this.entityData.set(DATA_PHASE_TWO, phaseTwo);
        this.introSpoken = tag.getBoolean("IntroSpoken");
        if (phaseTwo) {
            this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
            this.bossEvent.setName(Component.literal("深渊监守者 · 断刃狂潮"));
        } else if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, state -> {
            int act = getActionState();
            return switch (act) {
                case STATE_BLADE_CROSS_SLASH -> state.setAndContinue(ANIM_BLADE_CROSS_SLASH);
                case STATE_CLAW_SLAM -> state.setAndContinue(ANIM_CLAW_SLAM);
                case STATE_BLIND_DASH -> state.setAndContinue(ANIM_BLIND_DASH);
                case STATE_ECHO_BEAM, STATE_SCULK_SIPHON -> state.setAndContinue(ANIM_ECHO_BEAM);
                case STATE_SUMMON_COCOONS -> state.setAndContinue(ANIM_SUMMON_COCOONS);
                case STATE_MELEE_PARRY -> state.setAndContinue(ANIM_MELEE_PARRY);
                case STATE_PARRY_COUNTER -> state.setAndContinue(ANIM_PARRY_COUNTER);
                case STATE_RANGED_DEFLECT -> state.setAndContinue(ANIM_RANGED_DEFLECT);
                case STATE_STUNNED -> state.setAndContinue(ANIM_STUNNED);
                case STATE_PHASE2_ROAR -> state.setAndContinue(ANIM_PHASE2_ROAR);
                case STATE_BONE_SPIKE_ERUPTION -> state.setAndContinue(ANIM_BONE_SPIKE_ERUPTION);
                default -> state.isMoving() ? state.setAndContinue(ANIM_WALK) : state.setAndContinue(ANIM_IDLE);
            };
        }).setAnimationSpeedHandler(warden -> {
            int act = warden.getActionState();
            if (act == STATE_SCULK_SIPHON) {
                return 0.55;
            }
            if (act == STATE_BONE_SPIKE_ERUPTION) {
                return warden.isPhaseTwo() ? 0.76 : 0.85;
            }
            if (act == STATE_STUNNED) {
                return 0.85;
            }
            return warden.isPhaseTwo() ? 1.12 : 1.0;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
