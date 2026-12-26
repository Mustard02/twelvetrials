package com.twelvetrials.bosses.entity;

import com.twelvetrials.bosses.network.ModNetwork;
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
import net.minecraft.tags.DamageTypeTags;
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
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 灾厄之王 (Illager King) — 指挥官型 Boss
 *
 * 设计核心（按玩家要求）：
 *   1. 试炼中首要进攻目标为「圣裔守望者 (TrialSentinelEntity)」，玩家需主动拦截、拉仇恨、举盾格挡或打断号令。
 *   2. 「王旗号令 / 斩首号令」具有 1.8 秒（36t）吟唱前摇，期间承受 2 次直接近战或 ≥14 点直接近战伤害将被立刻打断，
 *      陷入 2 秒硬直（STATE_STUNNED，受击伤害 +25%）；若未被打断则标记守望者（无守望者时回退标记随机玩家）并号令全军合围。
 *   3. 玩家正面举盾格挡「王权践踏」或「重戟砸地」可触发硬直窗口；50% 血量永久锁入二阶段「孤王狂战」，
 *      「裂地翡翠斩」进化为三向扇形波（中路 + ±22°）。
 */
public class IllagerKingEntity extends Monster implements GeoEntity {
    public static final int STATE_IDLE = 0;
    public static final int STATE_HALBERD_SLAM = 1;
    public static final int STATE_SWEEP_SPIN = 2;
    public static final int STATE_RALLY_ROAR = 3;
    public static final int STATE_LEAP_SLAM = 4;
    public static final int STATE_EMERALD_WAVE = 5;
    public static final int STATE_STUNNED = 6;

    public static final String TAG_TRIAL_OWNER = "twelvetrials_trial_owner";

    private static final int BUBBLE_BORDER_P1 = 0x45D97B;
    private static final int BUBBLE_BORDER_P2 = 0xF2B94B;
    private static final int RALLY_CHANNEL_TICKS = 36;
    private static final int DEFAULT_STUN_TICKS = 40;
    private static final int FOCUS_ORDER_DURATION = 110; // ~5.5s

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.illager_king.idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("animation.illager_king.walk");
    private static final RawAnimation ANIM_SLAM = RawAnimation.begin().thenPlay("animation.illager_king.halberd_slam");
    private static final RawAnimation ANIM_SWEEP = RawAnimation.begin().thenPlay("animation.illager_king.sweep_spin");
    private static final RawAnimation ANIM_RALLY = RawAnimation.begin().thenPlay("animation.illager_king.rally_roar");
    private static final RawAnimation ANIM_LEAP_SLAM = RawAnimation.begin().thenPlay("animation.illager_king.leap_slam");
    private static final RawAnimation ANIM_EMERALD_WAVE = RawAnimation.begin().thenPlay("animation.illager_king.emerald_wave");

    private static final EntityDataAccessor<Integer> DATA_ACTION_STATE =
            SynchedEntityData.defineId(IllagerKingEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHASE_TWO =
            SynchedEntityData.defineId(IllagerKingEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10);

    private int actionTimer = 0;
    private int actionCooldown = 28;
    private int rallyCooldown = 90; // 首次进场约 4.5s 后号令全军
    private int leapCooldown = 110;
    private int waveCooldown = 80;
    private int sweepCooldown = 40;
    private int slamCooldown = 20;
    private int guardHintCooldown = 0;
    private int playerAggroTimer = 0;
    private int stunDuration = DEFAULT_STUN_TICKS;
    private int rallyInterruptHits = 0;
    private float rallyInterruptDamage = 0.0F;
    private int lastSkillState = STATE_IDLE;

    private boolean actionFired = false;
    private boolean leapLaunched = false;
    private Vec3 leapTargetDir = new Vec3(0, 0, 1);
    private Vec3 leapLandingPos = Vec3.ZERO;

    private Vec3 waveOrigin = Vec3.ZERO;
    private Vec3 waveDir = new Vec3(0, 0, 1);
    private final List<Vec3> activeWaveDirs = new ArrayList<>();
    private int waveTicks = 0;
    private final Set<UUID> waveHitIds = new HashSet<>();

    private UUID focusTargetUuid = null;
    private int focusOrderTicks = 0;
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
        this.entityData.define(DATA_PHASE_TWO, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        // 优先锁定存活的圣裔守望者；玩家仍可通过受击临时吸引仇恨，或在无守望者时作为主目标
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this, AbstractIllager.class, Ravager.class, Witch.class, Vex.class, IllagerKingEntity.class));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, TrialSentinelEntity.class, true));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Player.class, true));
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
    public void setCustomName(Component name) {
        super.setCustomName(name);
        if (!isPhaseTwo()) {
            this.bossEvent.setName(this.getDisplayName());
        }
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

    private TrialSentinelEntity findNearestAliveSentinel(double radius) {
        List<TrialSentinelEntity> sentinels = this.level().getEntitiesOfClass(
                TrialSentinelEntity.class, this.getBoundingBox().inflate(radius), LivingEntity::isAlive);
        if (sentinels.isEmpty()) {
            return null;
        }
        TrialSentinelEntity nearest = sentinels.get(0);
        double bestDistSq = this.distanceToSqr(nearest);
        for (int i = 1; i < sentinels.size(); i++) {
            TrialSentinelEntity candidate = sentinels.get(i);
            double d = this.distanceToSqr(candidate);
            if (d < bestDistSq) {
                bestDistSq = d;
                nearest = candidate;
            }
        }
        return nearest;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() != null && isRaidAlly(source.getEntity())) {
            return false;
        }

        float rawMeleeAmount = amount;
        boolean stunned = this.getActionState() == STATE_STUNNED;
        if (stunned) {
            amount *= 1.25F;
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

        boolean didHurt = super.hurt(source, amount);
        if (!didHurt || this.level().isClientSide()) {
            return didHurt;
        }

        if (stunned && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT,
                    this.getX(), this.getY() + 1.8, this.getZ(),
                    6, 0.45, 0.45, 0.45, 0.12);
        }

        boolean isDirectMelee = !source.isIndirect() && source.getDirectEntity() instanceof LivingEntity;

        // 玩家主动近身拦截时可短暂吸引灾厄之王仇恨（4.5s）；远距离骚扰不会轻易把王拉离守望者
        if (source.getEntity() instanceof Player attacker && !attacker.isCreative() && !attacker.isSpectator()) {
            if (isDirectMelee || this.distanceToSqr(attacker) <= 14.0D * 14.0D) {
                this.playerAggroTimer = 90;
                if (this.getActionState() != STATE_STUNNED && this.getActionState() != STATE_RALLY_ROAR) {
                    this.setTarget(attacker);
                }
            }
        }

        // 打断王旗号令吟唱：36t 前摇期间承受 >= 2 次直接近战或 >= 14.0F 直接近战伤害立即陷入硬直
        if (isDirectMelee
                && this.getActionState() == STATE_RALLY_ROAR
                && !this.actionFired
                && this.actionTimer < RALLY_CHANNEL_TICKS) {
            this.rallyInterruptHits++;
            this.rallyInterruptDamage += rawMeleeAmount;
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.CRIT,
                        this.getX(), this.getY() + 2.2, this.getZ(),
                        8, 0.5, 0.5, 0.5, 0.15);
            }
            if (this.rallyInterruptHits >= 2 || this.rallyInterruptDamage >= 14.0F) {
                this.rallyCooldown = isPhaseTwo() ? 160 : 200;
                enterStunned(DEFAULT_STUN_TICKS, "rally_interrupt");
            }
        }

        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        // 永久锁入二阶段（<= 50% HP）
        if (!isPhaseTwo() && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            enterPhaseTwo();
        }

        if (actionCooldown > 0) actionCooldown--;
        if (rallyCooldown > 0) rallyCooldown--;
        if (leapCooldown > 0) leapCooldown--;
        if (waveCooldown > 0) waveCooldown--;
        if (sweepCooldown > 0) sweepCooldown--;
        if (slamCooldown > 0) slamCooldown--;
        if (guardHintCooldown > 0) guardHintCooldown--;
        if (playerAggroTimer > 0) playerAggroTimer--;

        // 持续推进中的「裂地翡翠斩」剑气震波（二阶段为三向扇形波）
        if (waveTicks > 0) {
            tickEmeraldWave();
        }

        // 持续维持「斩首号令」集火约 5.5 秒
        if (focusOrderTicks > 0) {
            tickFocusOrder();
        }

        // 王旗常驻光辉粒子（二阶段额外附加狂战火花）
        if (this.tickCount % 8 == 0 && this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    this.getX(), this.getY() + 3.4, this.getZ(),
                    1, 0.35, 0.25, 0.35, 0.0);
            if (isPhaseTwo()) {
                sl.sendParticles(ParticleTypes.FLAME,
                        this.getX(), this.getY() + 2.6, this.getZ(),
                        2, 0.55, 0.4, 0.55, 0.02);
            }
        }

        // 晕眩硬直状态必须完整走完，不受目标切换影响
        if (getActionState() == STATE_STUNNED) {
            handleActiveAction(this.getTarget());
            return;
        }

        LivingEntity target = updateTargetPriority();
        if (target == null || !target.isAlive()) {
            if (getActionState() != STATE_IDLE) {
                setActionState(STATE_IDLE);
                actionTimer = 0;
                actionFired = false;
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

        // 适中的追击移动（二阶段步伐更激进）
        if (distSq > 9.0D) {
            this.getNavigation().moveTo(target, isPhaseTwo() ? 1.12D : 1.02D);
        } else {
            this.getNavigation().stop();
        }

        if (actionCooldown > 0) {
            return;
        }

        chooseNextSkill(target, distSq);
    }

    private LivingEntity updateTargetPriority() {
        LivingEntity current = this.getTarget();
        if (current != null && (!current.isAlive()
                || (current instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            current = null;
            this.setTarget(null);
        }

        // 最高目标优先级：40 格内存活的圣裔守望者
        TrialSentinelEntity sentinel = findNearestAliveSentinel(40.0D);
        if (sentinel != null) {
            if (current == null) {
                this.setTarget(sentinel);
                return sentinel;
            }
            if (current instanceof Player) {
                // 仅当玩家近距离主动拦截拉仇恨且计时未结束时，短暂转向玩家；否则立刻回切守望者
                if (playerAggroTimer <= 0 || this.distanceToSqr(current) > 16.0D * 16.0D) {
                    this.setTarget(sentinel);
                    return sentinel;
                }
            }
            return current;
        }

        // 无存活守望者（如独立 /summon 决斗）时回退锁定最近玩家
        if (current == null) {
            Player nearestPlayer = this.level().getNearestPlayer(this, 40.0D);
            if (nearestPlayer != null && !nearestPlayer.isCreative() && !nearestPlayer.isSpectator()) {
                this.setTarget(nearestPlayer);
                return nearestPlayer;
            }
        }
        return current;
    }

    private void chooseNextSkill(LivingEntity target, double distSq) {
        List<Integer> weightedPool = new ArrayList<>();
        int nearbyAllies = getNearbyAllies(26.0D).size();
        int reinforceThreshold = isPhaseTwo() ? 5 : 4;

        // 1. 王旗号令 / 斩首号令（指挥官核心）
        if (rallyCooldown <= 0 && (nearbyAllies > 0 || nearbyAllies < reinforceThreshold)) {
            int w = nearbyAllies < reinforceThreshold ? 5 : 4;
            addWeighted(weightedPool, STATE_RALLY_ROAR, w);
        }

        // 2. 王权践踏（中远距跳劈 + 落点预警环，可正面举盾反制）
        if (leapCooldown <= 0 && distSq >= 25.0D && distSq <= 256.0D) {
            int w = distSq >= 64.0D ? 4 : 3;
            addWeighted(weightedPool, STATE_LEAP_SLAM, w);
        }

        // 3. 裂地翡翠斩（P1 直线波 / P2 三向扇形波）
        if (waveCooldown <= 0 && distSq >= 16.0D && distSq <= 256.0D) {
            int w = isPhaseTwo() ? 4 : 3;
            addWeighted(weightedPool, STATE_EMERALD_WAVE, w);
        }

        // 4. 旋风横扫（近身群攻）
        if (sweepCooldown <= 0 && distSq <= 18.0D) {
            int closeEnemies = this.level().getEntitiesOfClass(LivingEntity.class,
                    this.getBoundingBox().inflate(4.0D),
                    e -> e != this && e.isAlive() && !isRaidAlly(e)).size();
            int w = closeEnemies >= 2 ? 4 : 3;
            addWeighted(weightedPool, STATE_SWEEP_SPIN, w);
        }

        // 5. 重戟砸地（近中距重击，可正面举盾架开）
        if (slamCooldown <= 0 && distSq <= 25.0D) {
            int w = distSq <= 14.0D ? 4 : 3;
            addWeighted(weightedPool, STATE_HALBERD_SLAM, w);
        }

        if (weightedPool.isEmpty()) {
            // 贴脸时全部大招恰好都在冷却，兜底补一次重戟砸地防止发呆
            if (distSq <= 16.0D) {
                startHalberdSlam();
            }
            return;
        }

        int chosen = pickWeightedWithAntiRepeat(weightedPool);
        this.lastSkillState = chosen;

        switch (chosen) {
            case STATE_RALLY_ROAR -> startRallyRoar();
            case STATE_LEAP_SLAM -> startLeapSlam(target);
            case STATE_EMERALD_WAVE -> startEmeraldWave(target);
            case STATE_SWEEP_SPIN -> startSweepSpin();
            case STATE_HALBERD_SLAM -> startHalberdSlam();
            default -> startHalberdSlam();
        }
    }

    private void addWeighted(List<Integer> pool, int state, int weight) {
        for (int i = 0; i < weight; i++) {
            pool.add(state);
        }
    }

    private int pickWeightedWithAntiRepeat(List<Integer> pool) {
        boolean hasAlternative = false;
        for (int candidate : pool) {
            if (candidate != this.lastSkillState) {
                hasAlternative = true;
                break;
            }
        }
        if (!hasAlternative) {
            return pool.get(this.random.nextInt(pool.size()));
        }
        List<Integer> adjusted = new ArrayList<>(pool.size());
        boolean keptOneRepeat = false;
        for (int candidate : pool) {
            if (candidate == this.lastSkillState) {
                if (!keptOneRepeat) {
                    adjusted.add(candidate);
                    keptOneRepeat = true;
                }
            } else {
                adjusted.add(candidate);
            }
        }
        return adjusted.get(this.random.nextInt(adjusted.size()));
    }

    private void startHalberdSlam() {
        startAction(STATE_HALBERD_SLAM);
        this.slamCooldown = isPhaseTwo() ? 55 : 75;
    }

    private void startSweepSpin() {
        startAction(STATE_SWEEP_SPIN);
        this.sweepCooldown = isPhaseTwo() ? 70 : 95;
    }

    private void startRallyRoar() {
        this.rallyInterruptHits = 0;
        this.rallyInterruptDamage = 0.0F;
        startAction(STATE_RALLY_ROAR);
        this.rallyCooldown = isPhaseTwo() ? 220 : 280; // 11s / 14s
    }

    private void startLeapSlam(LivingEntity target) {
        Vec3 to = target.position().subtract(this.position());
        Vec3 flat = new Vec3(to.x, 0.0D, to.z);
        this.leapTargetDir = flat.lengthSqr() > 1e-4 ? flat.normalize() : new Vec3(0, 0, 1);
        this.leapLaunched = false;
        this.leapLandingPos = computeLeapLandingPos(target);
        startAction(STATE_LEAP_SLAM);
        this.leapCooldown = isPhaseTwo() ? 165 : 210;
    }

    private void startEmeraldWave(LivingEntity target) {
        Vec3 to = target.position().subtract(this.position());
        Vec3 flat = new Vec3(to.x, 0.0D, to.z);
        this.waveDir = flat.lengthSqr() > 1e-4 ? flat.normalize() : new Vec3(0, 0, 1);
        startAction(STATE_EMERALD_WAVE);
        this.waveCooldown = isPhaseTwo() ? 145 : 190;
    }

    private Vec3 computeLeapLandingPos(LivingEntity target) {
        double dist = Mth.clamp(Math.sqrt(this.distanceToSqr(target)), 4.0D, 11.0D);
        double lx = this.getX() + leapTargetDir.x * dist;
        double lz = this.getZ() + leapTargetDir.z * dist;
        double ly = this.getY();
        if (this.level() instanceof ServerLevel sl) {
            int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(lx), Mth.floor(lz));
            if (Math.abs(surfY - this.getY()) <= 6.0D) {
                ly = surfY;
            }
        }
        return new Vec3(lx, ly, lz);
    }

    private void enterPhaseTwo() {
        this.entityData.set(DATA_PHASE_TWO, true);
        this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        this.bossEvent.setName(Component.literal("灾厄之王 · 孤王狂战"));
        this.actionCooldown = Math.min(this.actionCooldown, 16);

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 1.4F, 0.78F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.RAID_HORN.get(), SoundSource.HOSTILE, 1.8F, 0.82F);

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ANGRY_VILLAGER,
                    this.getX(), this.getY() + 2.5, this.getZ(), 18, 1.1, 0.8, 1.1, 0.05);
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    this.getX(), this.getY() + 1.8, this.getZ(), 32, 1.3, 0.9, 1.3, 0.16);
            sl.sendParticles(ParticleTypes.FLAME,
                    this.getX(), this.getY() + 1.4, this.getZ(), 24, 1.2, 0.6, 1.2, 0.08);
        }

        String line = "「够了！既然麾下拦不住你，便由孤王亲自碾碎你们！」";
        broadcastNearby(Component.literal("【灾厄之王 · 孤王狂战】" + line).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        ModNetwork.sendSpeechBubble(this, line, BUBBLE_BORDER_P2, 105);
    }

    private void enterStunned(int durationTicks, String reason) {
        this.stunDuration = durationTicks;
        this.setActionState(STATE_STUNNED);
        this.actionTimer = 0;
        this.actionFired = false;
        this.rallyInterruptHits = 0;
        this.rallyInterruptDamage = 0.0F;
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        this.hurtMarked = true;

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 1.35F);
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.SHIELD_BREAK, SoundSource.HOSTILE, 1.2F, 1.05F);

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT,
                    this.getX(), this.getY() + 2.3, this.getZ(), 18, 0.7, 0.5, 0.7, 0.16);
            sl.sendParticles(ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 2.0, this.getZ(), 12, 0.5, 0.4, 0.5, 0.05);
        }

        if ("rally_interrupt".equals(reason)) {
            broadcastActionBarNearby(Component.literal("王旗号令被打断！灾厄之王陷入 2 秒硬直（受击 +25%）！")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            ModNetwork.sendSpeechBubble(this, "「呃……！竟敢打断本王的战旗号令！」", getSpeechBorderRgb(), 75);
        } else if ("shield_leap".equals(reason)) {
            broadcastActionBarNearby(Component.literal("完美格挡王权践踏！灾厄之王失衡硬直 2 秒（受击 +25%）！")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            ModNetwork.sendSpeechBubble(this, "「哼……好一面铁盾！竟敢硬接本王的践踏！」", getSpeechBorderRgb(), 75);
        } else if ("shield_slam".equals(reason)) {
            broadcastActionBarNearby(Component.literal("正面架开重戟砸地！灾厄之王短暂踉跄（受击 +25%）！")
                    .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
            ModNetwork.sendSpeechBubble(this, "「唔……区区盾牌，竟能架住战戟！」", getSpeechBorderRgb(), 60);
        }
    }

    private void startAction(int state) {
        this.setActionState(state);
        this.actionTimer = 0;
        this.actionFired = false;
        this.getNavigation().stop();
    }

    private void handleActiveAction(LivingEntity target) {
        this.actionTimer++;
        int state = getActionState();

        if (state == STATE_STUNNED) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
            if (this.level() instanceof ServerLevel sl && actionTimer % 4 == 0) {
                double angle = actionTimer * 0.55D;
                sl.sendParticles(ParticleTypes.CRIT,
                        this.getX() + Math.cos(angle) * 0.75D,
                        this.getY() + 2.85D,
                        this.getZ() + Math.sin(angle) * 0.75D,
                        2, 0.05, 0.05, 0.05, 0.02);
                sl.sendParticles(ParticleTypes.SMOKE,
                        this.getX() - Math.cos(angle) * 0.65D,
                        this.getY() + 2.75D,
                        this.getZ() - Math.sin(angle) * 0.65D,
                        2, 0.08, 0.08, 0.08, 0.01);
            }
            if (actionTimer >= stunDuration) {
                endAction(isPhaseTwo() ? 18 : 24);
            }
            return;
        }

        if (target != null && target.isAlive()) {
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }

        if (state == STATE_HALBERD_SLAM) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.VINDICATOR_AMBIENT, SoundSource.HOSTILE, 1.0F, 0.72F);
            }
            if (actionTimer == 13 && !actionFired) {
                actionFired = true;
                performHalberdSlam();
                if (getActionState() == STATE_STUNNED) {
                    return;
                }
            }
            if (actionTimer >= 26) {
                endAction(isPhaseTwo() ? 24 : 30);
            }
        } else if (state == STATE_SWEEP_SPIN) {
            if (actionTimer == 10 && !actionFired) {
                actionFired = true;
                performSweepSpin();
            }
            if (actionTimer >= 22) {
                endAction(isPhaseTwo() ? 22 : 28);
            }
        } else if (state == STATE_RALLY_ROAR) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.RAID_HORN.get(), SoundSource.HOSTILE, 1.8F, isPhaseTwo() ? 0.88F : 1.0F);
                broadcastActionBarNearby(Component.literal("灾厄之王正在高举王旗号令！近战连击（2击/14伤）可打断！")
                        .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
                ModNetwork.sendSpeechBubble(this, "「王旗高举！全军随本王听令！」", getSpeechBorderRgb(), 45);
            }
            // 36t (1.8s) 清晰蓄力光环，给予玩家充足的近战打断窗口
            if (actionTimer < RALLY_CHANNEL_TICKS && actionTimer % 4 == 0 && this.level() instanceof ServerLevel sl) {
                double progress = actionTimer / (double) RALLY_CHANNEL_TICKS;
                double ringR = 2.8D * (1.0D - progress * 0.55D);
                for (int i = 0; i < 12; i++) {
                    double a = (Math.PI * 2.0D * i) / 12.0D + actionTimer * 0.15D;
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX() + Math.cos(a) * ringR,
                            this.getY() + 0.4D + progress * 2.4D,
                            this.getZ() + Math.sin(a) * ringR,
                            1, 0.04, 0.04, 0.04, 0.02);
                }
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        this.getX(), this.getY() + 3.4D, this.getZ(),
                        3, 0.35, 0.25, 0.35, 0.05);
            }
            if (actionTimer == RALLY_CHANNEL_TICKS && !actionFired) {
                actionFired = true;
                performRallyRoar();
            }
            if (actionTimer >= 48) {
                endAction(isPhaseTwo() ? 20 : 26);
            }
        } else if (state == STATE_LEAP_SLAM) {
            // 1~7 tick 下蹲蓄力 + 地面落点预警环
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 0.9F, 0.85F);
                String leapLine = isPhaseTwo() ? "「孤王亲征，碎骨踏尘！」" : "「想逃？领受王权践踏吧！」";
                ModNetwork.sendSpeechBubble(this, leapLine, getSpeechBorderRgb(), 55);
                if (this.level() instanceof ServerLevel sl) {
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                            this.getX(), this.getY() + 0.3, this.getZ(), 10, 0.6, 0.2, 0.6, 0.05);
                }
            }
            if (actionTimer <= 5 && target != null && target.isAlive()) {
                Vec3 to = target.position().subtract(this.position());
                Vec3 flat = new Vec3(to.x, 0.0D, to.z);
                if (flat.lengthSqr() > 1e-4) {
                    this.leapTargetDir = flat.normalize();
                }
                this.leapLandingPos = computeLeapLandingPos(target);
            }
            if (!actionFired && actionTimer % 2 == 1) {
                spawnLeapWarningRing(actionTimer <= 8 ? (actionTimer / 8.0D) : 1.0D);
            }
            if (actionTimer == 8 && !leapLaunched) {
                leapLaunched = true;
                double dist = Math.min(11.0D, Math.hypot(leapLandingPos.x - this.getX(), leapLandingPos.z - this.getZ()));
                double horiz = Mth.clamp(dist * 0.115D, 0.55D, 1.15D);
                this.setDeltaMovement(leapTargetDir.x * horiz, 0.52D, leapTargetDir.z * horiz);
                this.hurtMarked = true;
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.2F, 0.6F);
            }
            if (actionTimer >= 18 && !actionFired && (this.onGround() || actionTimer >= 22)) {
                actionFired = true;
                performLeapSlamImpact();
                if (getActionState() == STATE_STUNNED) {
                    return;
                }
            }
            if (actionTimer >= 30) {
                endAction(isPhaseTwo() ? 22 : 28);
            }
        } else if (state == STATE_EMERALD_WAVE) {
            if (actionTimer == 1) {
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.EVOKER_PREPARE_ATTACK, SoundSource.HOSTILE, 1.2F, 0.85F);
                String waveLine = isPhaseTwo() ? "「孤王裂地三斩——避无可避！」" : "「战戟所指，翡翠裂地！」";
                ModNetwork.sendSpeechBubble(this, waveLine, getSpeechBorderRgb(), 60);
            }
            if (actionTimer <= 10 && this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        this.getX() + waveDir.x * 1.1, this.getY() + 1.8, this.getZ() + waveDir.z * 1.1,
                        isPhaseTwo() ? 4 : 2, 0.25, 0.3, 0.25, 0.02);
                if (isPhaseTwo()) {
                    sl.sendParticles(ParticleTypes.FLAME,
                            this.getX() + waveDir.x * 1.1, this.getY() + 1.7, this.getZ() + waveDir.z * 1.1,
                            2, 0.25, 0.2, 0.25, 0.02);
                }
            }
            if (actionTimer == 12 && !actionFired) {
                actionFired = true;
                this.waveOrigin = this.position().add(waveDir.scale(1.4D));
                this.activeWaveDirs.clear();
                this.activeWaveDirs.add(this.waveDir);
                if (isPhaseTwo()) {
                    double fanRad = Math.toRadians(22.0D);
                    this.activeWaveDirs.add(rotateHorizontal(this.waveDir, fanRad));
                    this.activeWaveDirs.add(rotateHorizontal(this.waveDir, -fanRad));
                }
                this.waveTicks = 9; // 前进约 14.4 格
                this.waveHitIds.clear();
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.6F, isPhaseTwo() ? 0.50F : 0.58F);
            }
            if (actionTimer >= 23) {
                endAction(isPhaseTwo() ? 20 : 26);
            }
        } else {
            endAction(20);
        }
    }

    private void spawnLeapWarningRing(double windupProgress) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        double cx = this.leapLandingPos.x;
        double cy = this.leapLandingPos.y + 0.18D;
        double cz = this.leapLandingPos.z;
        double outerR = 3.6D;
        double innerR = outerR * (1.0D - windupProgress * 0.65D);
        var outerParticle = isPhaseTwo() ? ParticleTypes.FLAME : ParticleTypes.HAPPY_VILLAGER;

        for (int i = 0; i < 20; i++) {
            double a = (Math.PI * 2.0D * i) / 20.0D;
            sl.sendParticles(outerParticle,
                    cx + Math.cos(a) * outerR, cy, cz + Math.sin(a) * outerR,
                    1, 0.0, 0.0, 0.0, 0.0);
            if (windupProgress < 1.0D && i % 2 == 0) {
                sl.sendParticles(ParticleTypes.CRIT,
                        cx + Math.cos(a) * innerR, cy + 0.06D, cz + Math.sin(a) * innerR,
                        1, 0.0, 0.0, 0.0, 0.0);
            }
        }
    }

    private boolean isHeadOnShieldBlock(Player player) {
        if (!player.isBlocking()) {
            return false;
        }
        Vec3 toKing = this.position().subtract(player.position());
        Vec3 toKingFlat = new Vec3(toKing.x, 0.0D, toKing.z);
        if (toKingFlat.lengthSqr() < 1e-4) {
            return true;
        }
        Vec3 look = player.getViewVector(1.0F);
        Vec3 lookFlat = new Vec3(look.x, 0.0D, look.z);
        if (lookFlat.lengthSqr() < 1e-4) {
            return false;
        }
        return lookFlat.normalize().dot(toKingFlat.normalize()) > 0.1D;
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

        boolean parriedByShield = false;
        AABB hitBox = new AABB(impact, impact).inflate(2.7D, 2.0D, 2.7D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                e -> e != this && e.isAlive() && !isRaidAlly(e))) {
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 kbFlat = new Vec3(kb.x, 0, kb.z);
            if (kbFlat.lengthSqr() > 1e-4) kbFlat = kbFlat.normalize();

            if (victim instanceof Player player && isHeadOnShieldBlock(player)) {
                player.getUseItem().hurtAndBreak(4, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.3F, 0.9F);
                player.push(kbFlat.x * 0.30D, 0.10D, kbFlat.z * 0.30D);
                player.hurtMarked = true;
                parriedByShield = true;
                continue;
            }

            // 适中伤害（10 点），重在击退打乱走位
            victim.hurt(this.damageSources().mobAttack(this), 10.0F);
            victim.push(kbFlat.x * 0.65D, 0.28D, kbFlat.z * 0.65D);
            victim.hurtMarked = true;
        }

        if (parriedByShield) {
            enterStunned(24, "shield_slam");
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

        // 决定「斩首号令」集火目标：优先存活的圣裔守望者，仅无守望者时回退至随机玩家
        LivingEntity focusTarget = selectFocusOrderTarget();
        List<Mob> ralliedSquad = new ArrayList<>(getNearbyAllies(28.0D));

        boolean hasSupport = false;
        for (Mob ally : ralliedSquad) {
            ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 0));
            ally.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
            ally.heal(isPhaseTwo() ? 6.0F : 4.0F);
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    ally.getX(), ally.getY() + 1.5, ally.getZ(),
                    5, 0.35, 0.35, 0.35, 0.04);
            if (ally instanceof Witch || ally instanceof Evoker) {
                hasSupport = true;
            }
        }

        // 兵力不足时吹号增援协同小队
        int threshold = isPhaseTwo() ? 5 : 4;
        if (ralliedSquad.size() < threshold) {
            int count = Math.min(3, threshold - ralliedSquad.size() + 1);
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
                    reinforcement.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 160, 0));
                    reinforcement.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
                    LivingEntity initialTarget = focusTarget != null ? focusTarget : this.getTarget();
                    if (initialTarget != null) {
                        reinforcement.setTarget(initialTarget);
                    }
                    sl.addFreshEntity(reinforcement);
                    ralliedSquad.add(reinforcement);
                    sl.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                            12, 0.4, 0.6, 0.4, 0.04);
                }
            }
        }

        // 落实「斩首号令」：标记目标并令全军 5.5 秒内集火围剿
        issueBeheadingOrder(sl, focusTarget, ralliedSquad);
    }

    private LivingEntity selectFocusOrderTarget() {
        TrialSentinelEntity sentinel = findNearestAliveSentinel(40.0D);
        if (sentinel != null) {
            return sentinel;
        }
        List<Player> players = this.level().getEntitiesOfClass(Player.class,
                this.getBoundingBox().inflate(36.0D),
                p -> p.isAlive() && !p.isCreative() && !p.isSpectator());
        if (!players.isEmpty()) {
            return players.get(this.random.nextInt(players.size()));
        }
        return null;
    }

    private void issueBeheadingOrder(ServerLevel sl, LivingEntity focusTarget, List<Mob> squad) {
        if (focusTarget == null || !focusTarget.isAlive()) {
            String fallbackLine = "「全军列阵，踏平一切阻挡者！」";
            broadcastNearby(Component.literal("灾厄之王高举王旗：" + fallbackLine).withStyle(ChatFormatting.GREEN));
            ModNetwork.sendSpeechBubble(this, fallbackLine, getSpeechBorderRgb(), 80);
            return;
        }

        this.focusTargetUuid = focusTarget.getUUID();
        this.focusOrderTicks = FOCUS_ORDER_DURATION;
        focusTarget.addEffect(new MobEffectInstance(MobEffects.GLOWING, FOCUS_ORDER_DURATION, 0));

        // 在被斩首标记的目标周围爆发祖母绿标记粒子
        for (int i = 0; i < 18; i++) {
            double a = (Math.PI * 2.0D * i) / 18.0D;
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    focusTarget.getX() + Math.cos(a) * 1.15D,
                    focusTarget.getY() + 1.2D,
                    focusTarget.getZ() + Math.sin(a) * 1.15D,
                    1, 0.08, 0.18, 0.08, 0.04);
        }
        sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                focusTarget.getX(), focusTarget.getY() + 1.8D, focusTarget.getZ(),
                14, 0.45, 0.45, 0.45, 0.08);

        for (Mob ally : squad) {
            if (ally.isAlive()) {
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, FOCUS_ORDER_DURATION, 0));
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, FOCUS_ORDER_DURATION, 0));
                ally.setTarget(focusTarget);
            }
        }

        // 灾厄之王亲自率队压上集火目标（玩家需近身拦截拉仇恨才能护住守望者）
        this.playerAggroTimer = 0;
        this.setTarget(focusTarget);

        if (focusTarget instanceof TrialSentinelEntity) {
            String line = "「全军合围！先斩断圣裔守望者的生机！」";
            broadcastNearby(Component.literal("【斩首号令 · 围剿守望者】灾厄之王：" + line)
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            broadcastActionBarNearby(Component.literal("圣裔守望者被标记集火！速回援拦截灾厄军团！")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            ModNetwork.sendSpeechBubble(this, line, getSpeechBorderRgb(), 95);
        } else {
            String playerName = focusTarget.getName().getString();
            String line = "「" + playerName + "！全军集火，取其首级！」";
            broadcastNearby(Component.literal("【斩首号令】灾厄之王：" + line)
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            ModNetwork.sendSpeechBubble(this, line, getSpeechBorderRgb(), 95);
        }
    }

    private void tickFocusOrder() {
        focusOrderTicks--;
        if (!(this.level() instanceof ServerLevel sl) || this.focusTargetUuid == null) {
            focusOrderTicks = 0;
            focusTargetUuid = null;
            return;
        }
        if (focusOrderTicks % 10 != 0) {
            return;
        }
        Entity e = sl.getEntity(this.focusTargetUuid);
        if (!(e instanceof LivingEntity focusLiving) || !focusLiving.isAlive()
                || (focusLiving instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            focusOrderTicks = 0;
            focusTargetUuid = null;
            return;
        }
        for (Mob ally : getNearbyAllies(30.0D)) {
            ally.setTarget(focusLiving);
        }
        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                focusLiving.getX(), focusLiving.getY() + focusLiving.getBbHeight() + 0.45D, focusLiving.getZ(),
                4, 0.35, 0.15, 0.35, 0.02);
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

        boolean blockedByShield = false;
        AABB box = this.getBoundingBox().inflate(3.8D, 1.8D, 3.8D);
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !isRaidAlly(e))) {
            Vec3 kb = victim.position().subtract(this.position());
            Vec3 kbFlat = new Vec3(kb.x, 0, kb.z);
            if (kbFlat.lengthSqr() > 1e-4) kbFlat = kbFlat.normalize();

            if (victim instanceof Player player && isHeadOnShieldBlock(player)) {
                player.getUseItem().hurtAndBreak(6, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                this.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.5F, 0.85F);
                player.push(kbFlat.x * 0.35D, 0.12D, kbFlat.z * 0.35D);
                player.hurtMarked = true;
                blockedByShield = true;
                continue;
            }

            victim.hurt(this.damageSources().mobAttack(this), 9.0F);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0));
            victim.push(kbFlat.x * 0.72D, 0.36D, kbFlat.z * 0.72D);
            victim.hurtMarked = true;
        }

        if (blockedByShield) {
            enterStunned(DEFAULT_STUN_TICKS, "shield_leap");
        }
    }

    private void tickEmeraldWave() {
        int step = 9 - waveTicks;
        waveTicks--;
        double dist = step * 1.65D;

        if (activeWaveDirs.isEmpty()) {
            activeWaveDirs.add(waveDir);
        }

        for (Vec3 dir : activeWaveDirs) {
            Vec3 center = waveOrigin.add(dir.scale(dist));
            double gy = center.y;
            if (this.level() instanceof ServerLevel sl) {
                int surfY = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(center.x), Mth.floor(center.z));
                if (Math.abs(surfY - center.y) <= 3.0) {
                    gy = surfY;
                }
                Vec3 side = new Vec3(-dir.z, 0, dir.x);
                for (double off = -1.35; off <= 1.35; off += 0.675) {
                    Vec3 pt = new Vec3(center.x, gy, center.z).add(side.scale(off));
                    sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, pt.x, pt.y + 0.75, pt.z, 2, 0.1, 0.35, 0.1, 0.04);
                    sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pt.x, pt.y + 0.35, pt.z, 1, 0.08, 0.12, 0.08, 0.02);
                    if (isPhaseTwo()) {
                        sl.sendParticles(ParticleTypes.FLAME, pt.x, pt.y + 0.55, pt.z, 1, 0.06, 0.12, 0.06, 0.01);
                    }
                }
                sl.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, gy + 0.9, center.z, 1, 0.25, 0.1, 0.25, 0.0);
            }
            AABB box = new AABB(center.x - 1.7, gy - 0.5, center.z - 1.7, center.x + 1.7, gy + 2.2, center.z + 1.7);
            for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, box,
                    e -> e != this && e.isAlive() && !isRaidAlly(e) && !waveHitIds.contains(e.getUUID()))) {
                waveHitIds.add(victim.getUUID());
                victim.hurt(this.damageSources().mobAttack(this), isPhaseTwo() ? 9.0F : 8.0F);
                victim.push(dir.x * 0.45D, 0.24D, dir.z * 0.45D);
                victim.hurtMarked = true;
            }
        }
    }

    private static Vec3 rotateHorizontal(Vec3 dir, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        return new Vec3(dir.x * cos - dir.z * sin, 0.0D, dir.x * sin + dir.z * cos).normalize();
    }

    private void endAction(int cooldown) {
        this.setActionState(STATE_IDLE);
        this.actionTimer = 0;
        this.actionFired = false;
        this.actionCooldown = cooldown;
    }

    private void broadcastNearby(Component msg) {
        if (this.level().isClientSide()) return;
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(
                ServerPlayer.class, this.getBoundingBox().inflate(48.0D));
        for (ServerPlayer player : nearby) {
            player.sendSystemMessage(msg);
        }
    }

    private void broadcastActionBarNearby(Component msg) {
        if (this.level().isClientSide()) return;
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(
                ServerPlayer.class, this.getBoundingBox().inflate(48.0D));
        for (ServerPlayer player : nearby) {
            player.displayClientMessage(msg, true);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!this.level().isClientSide() && !this.getTags().contains("tt_raid_boss")) {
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
        tag.putBoolean("PhaseTwo", isPhaseTwo());
        UUID owner = getTrialOwnerUuid();
        if (owner != null) {
            tag.putString(TAG_TRIAL_OWNER, owner.toString());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        rallyCooldown = tag.getInt("RallyCooldown");
        boolean phaseTwo = tag.getBoolean("PhaseTwo");
        this.entityData.set(DATA_PHASE_TWO, phaseTwo);
        if (phaseTwo) {
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.bossEvent.setName(Component.literal("灾厄之王 · 孤王狂战"));
        } else if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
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
            if (act == STATE_STUNNED) {
                return state.setAndContinue(ANIM_IDLE);
            }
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
        }).setAnimationSpeedHandler(king -> {
            int act = king.getActionState();
            if (act == STATE_STUNNED) {
                return 0.35;
            }
            if (act == STATE_RALLY_ROAR) {
                return 0.68;
            }
            return king.isPhaseTwo() ? 1.12 : 1.0;
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
