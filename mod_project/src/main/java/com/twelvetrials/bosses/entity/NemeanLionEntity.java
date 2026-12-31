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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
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
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

/**
 * 涅墨亚巨狮（Nemean Lion · 圣阳金狮）—— 赫拉克勒斯第一试炼 Boss。
 *
 * 核心机制：黄金狮皮（刀枪不入，常规武器弹刀 0 伤，并弹出明确反制提示）+ 3 条神话破局路径：
 *  1. 击晕 + 赤手锁喉处决（诱撞场中「裂隙石柱」或举盾完美弹反「裂地飞扑」攒满失衡条 -> 空手右键触发「赫拉克勒斯锁喉」真伤处决！）
 *  2. 口腔弱点（释放「震天金吼」张口蓄力期，正面射/刺口腔穿透金皮造成 100% 伤害 + +45 失衡并打断咆哮！）
 *  3. 以彼之爪破彼之皮（<50% 血进入 P2 后崩落可拾取的「断裂的涅墨亚金爪」，手持金爪直接劈开黄金狮皮造成 1.5x 暴击！）
 */
public class NemeanLionEntity extends Monster implements GeoEntity {
    public static final int STATE_IDLE = 0;
    public static final int STATE_POUNCE = 1;
    public static final int STATE_CHARGE = 2;
    public static final int STATE_ROAR = 3;
    public static final int STATE_CLAW_SWIPE = 4;
    public static final int STATE_STOMP = 5;
    public static final int STATE_STUNNED = 6;
    public static final int STATE_CHOKE_STRUGGLE = 7;

    private static final int BUBBLE_BORDER_P1 = 0xE6AE35;
    private static final int BUBBLE_BORDER_P2 = 0xE02C36;

    private static final DustParticleOptions GOLD_DUST =
            new DustParticleOptions(new Vector3f(0.98F, 0.80F, 0.22F), 1.4F);
    private static final DustParticleOptions CRIMSON_DUST =
            new DustParticleOptions(new Vector3f(0.90F, 0.16F, 0.22F), 1.6F);
    private static final BlockParticleOption STONE_PARTICLE =
            new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CRACKED_STONE_BRICKS.defaultBlockState());

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(NemeanLionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PHASE_TWO =
            SynchedEntityData.defineId(NemeanLionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_STAGGER =
            SynchedEntityData.defineId(NemeanLionEntity.class, EntityDataSerializers.INT);

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.nemean_lion.idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("animation.nemean_lion.walk");
    private static final RawAnimation ANIM_POUNCE = RawAnimation.begin().thenPlay("animation.nemean_lion.pounce");
    private static final RawAnimation ANIM_CHARGE = RawAnimation.begin().thenLoop("animation.nemean_lion.charge");
    private static final RawAnimation ANIM_ROAR = RawAnimation.begin().thenPlay("animation.nemean_lion.roar");
    private static final RawAnimation ANIM_CLAW_SWIPE = RawAnimation.begin().thenPlay("animation.nemean_lion.claw_swipe");
    private static final RawAnimation ANIM_STOMP = RawAnimation.begin().thenPlay("animation.nemean_lion.stomp");
    private static final RawAnimation ANIM_STUNNED = RawAnimation.begin().thenLoop("animation.nemean_lion.stunned");
    private static final RawAnimation ANIM_CHOKE = RawAnimation.begin().thenLoop("animation.nemean_lion.choke_struggle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("涅墨亚巨狮 · 黄金狮皮"),
            BossEvent.BossBarColor.YELLOW,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private boolean bypassPeltDamage = false;
    private int actionTimer = 0;
    private int actionCooldown = 26;
    private int lastHintTick = -100;
    private int lastSkill = -1;
    private int stunTicksRemaining = 0;
    private boolean actionHitApplied = false;
    private boolean secondSwipeApplied = false;
    private boolean pillarsInitialized = false;
    private boolean crystalHintShown = false;
    private Vec3 chargeDir = new Vec3(0, 0, 1);

    // 锁喉交互状态
    private UUID chokingPlayerId = null;
    private int chokeTicks = 0;
    private float chokeProgress = 0.0F;
    private int chokeInputIcd = 0;

    // 场中石柱与 P2 断裂金爪掉落物
    private final List<ArenaPillar> activePillars = new ArrayList<>();
    private final List<GroundClaw> activeClaws = new ArrayList<>();
    private int p2ClawSpawnCooldown = 0;

    public NemeanLionEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 260;
        this.setMaxUpStep(1.5F);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 460.0D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.92D)
                .add(Attributes.MOVEMENT_SPEED, 0.31D)
                .add(Attributes.FOLLOW_RANGE, 56.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_STATE, STATE_IDLE);
        this.entityData.define(DATA_PHASE_TWO, false);
        this.entityData.define(DATA_STAGGER, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getActionState() {
        return this.entityData.get(DATA_STATE);
    }

    public void setActionState(int state) {
        this.entityData.set(DATA_STATE, state);
    }

    public boolean isPhaseTwo() {
        return this.entityData.get(DATA_PHASE_TWO);
    }

    public int getStagger() {
        return this.entityData.get(DATA_STAGGER);
    }

    private void addStagger(int amount) {
        if (getActionState() == STATE_STUNNED || getActionState() == STATE_CHOKE_STRUGGLE) return;
        int next = Math.min(100, getStagger() + amount);
        this.entityData.set(DATA_STAGGER, next);
        if (next >= 100) {
            enterStunned(110, "stagger_full");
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
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 4, this::animationPredicate));
    }

    private PlayState animationPredicate(AnimationState<NemeanLionEntity> state) {
        return switch (getActionState()) {
            case STATE_POUNCE -> state.setAndContinue(ANIM_POUNCE);
            case STATE_CHARGE -> state.setAndContinue(ANIM_CHARGE);
            case STATE_ROAR -> state.setAndContinue(ANIM_ROAR);
            case STATE_CLAW_SWIPE -> state.setAndContinue(ANIM_CLAW_SWIPE);
            case STATE_STOMP -> state.setAndContinue(ANIM_STOMP);
            case STATE_STUNNED -> state.setAndContinue(ANIM_STUNNED);
            case STATE_CHOKE_STRUGGLE -> state.setAndContinue(ANIM_CHOKE);
            default -> state.isMoving()
                    ? state.setAndContinue(ANIM_WALK)
                    : state.setAndContinue(ANIM_IDLE);
        };
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(this.level() instanceof ServerLevel sl)) return;

        // Boss 血条动态提示失衡值或处决状态
        this.bossEvent.setProgress(Mth.clamp(this.getHealth() / this.getMaxHealth(), 0.0F, 1.0F));
        updateBossBarTitle();

        // 常驻金皮光晕粒子（眩晕/锁喉期熄灭，一眼辨识破防时机）
        int st = getActionState();
        if (st != STATE_STUNNED && st != STATE_CHOKE_STRUGGLE && this.tickCount % 6 == 0) {
            sl.sendParticles(GOLD_DUST, this.getX(), this.getY() + 1.8D, this.getZ(),
                    isPhaseTwo() ? 4 : 2, 1.4D, 1.1D, 1.4D, 0.02D);
        }

        // 维护裂隙石柱与 P2 金爪地面信标
        tickPillarsAndClaws(sl);

        // 第二大幕剧情狮王：血量 <= 30% 时胸腔透出紫色侵蚀晶石光粒并提示
        if (this.getTags().contains("tt_act2_lion") && this.getHealth() <= this.getMaxHealth() * 0.30F) {
            if (this.tickCount % 8 == 0) {
                sl.sendParticles(ParticleTypes.PORTAL, this.getX(), this.getY() + 1.8D, this.getZ(), 3, 0.45D, 0.4D, 0.45D, 0.08D);
                sl.sendParticles(ParticleTypes.WITCH, this.getX(), this.getY() + 1.8D, this.getZ(), 2, 0.35D, 0.3D, 0.35D, 0.04D);
            }
            if (!crystalHintShown) {
                crystalHintShown = true;
                broadcastActionBarNearby(Component.literal("§5§l✦ 狮王胸口裂开紫光——它体内嵌着与北坡洞穴同源的侵蚀晶石！"));
            }
        }

        if (p2ClawSpawnCooldown > 0) p2ClawSpawnCooldown--;

        // P2 阶段切换 (< 50% HP)
        if (!isPhaseTwo() && this.getHealth() <= this.getMaxHealth() * 0.5F && this.isAlive()) {
            enterPhaseTwo(sl);
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || (target instanceof Player p && (p.isCreative() || p.isSpectator()))) {
            if (st == STATE_CHOKE_STRUGGLE) releaseChokePlayer(false);
            if (st != STATE_IDLE && st != STATE_STUNNED) {
                endAction(20);
            }
            return;
        }

        // 首次接战：立起 3 根裂隙石柱保证任何地形都有撞柱机制
        if (!pillarsInitialized) {
            pillarsInitialized = true;
            eruptRockPillars(sl, 3);
            ModNetwork.sendSpeechBubble(this, "「凡铁也想伤吾？吼——！」", BUBBLE_BORDER_P1, 80);
            broadcastActionBarNearby(Component.literal("✦ 黄金狮皮刀枪不入！诱撞石柱、盾反扑击、咆哮时射口，晕眩后【空手右键锁喉】！")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        if (st != STATE_IDLE) {
            handleActiveAction(sl, target);
            return;
        }

        // 空闲追击与技能选择
        this.getNavigation().moveTo(target, isPhaseTwo() ? 1.25D : 1.05D);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (this.actionCooldown > 0) {
            this.actionCooldown--;
            return;
        }
        chooseNextSkill(target);
    }

    private void updateBossBarTitle() {
        int st = getActionState();
        if (st == STATE_STUNNED) {
            this.bossEvent.setName(Component.literal("§e§l涅墨亚巨狮 · 【眩晕！空手右键锁喉！】"));
        } else if (st == STATE_CHOKE_STRUGGLE) {
            int pct = Math.min(100, Math.round(chokeProgress));
            this.bossEvent.setName(Component.literal("§6§l赫拉克勒斯锁喉中 · 角力 " + pct + "%"));
        } else {
            String prefix = isPhaseTwo() ? "§c§l涅墨亚巨狮 · 血爪狂乱" : "§6§l涅墨亚巨狮 · 黄金狮皮";
            this.bossEvent.setName(Component.literal(prefix + " §7[失衡 " + getStagger() + "%]"));
        }
    }

    private void enterPhaseTwo(ServerLevel sl) {
        this.entityData.set(DATA_PHASE_TWO, true);
        this.bossEvent.setColor(BossEvent.BossBarColor.RED);
        this.actionCooldown = 16;
        sl.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 2.2F, 0.72F);
        sl.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.68F);
        sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 2.0D, this.getZ(), 48, 2.0D, 1.5D, 2.0D, 0.08D);
        sl.sendParticles(GOLD_DUST, this.getX(), this.getY() + 2.0D, this.getZ(), 36, 1.8D, 1.4D, 1.8D, 0.06D);
        ModNetwork.sendSpeechBubble(this, "「卑劣蝼蚁……竟敢撕开吾的荣光！碎爪！！！」", BUBBLE_BORDER_P2, 95);
        broadcastNearby(Component.literal("【涅墨亚巨狮 · 血爪狂乱】黄金巨狮进入狂暴，崩落的「断裂金爪」可劈开它的狮皮！")
                .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        // 立刻崩落 1 枚断裂金爪，并补充石柱
        spawnBrokenClawBeacon(sl, this.position().add(getHorizontalFacing().scale(3.5D)));
        eruptRockPillars(sl, 3);
    }

    private void chooseNextSkill(LivingEntity target) {
        double dist = this.distanceTo(target);
        List<Integer> pool = new ArrayList<>();
        List<Integer> weights = new ArrayList<>();

        if (dist <= 6.2D) {
            pool.add(STATE_CLAW_SWIPE);
            weights.add(36);
            pool.add(STATE_STOMP);
            weights.add(activePillars.size() < 2 ? 32 : 16);
            pool.add(STATE_ROAR);
            weights.add(24);
        } else if (dist <= 16.0D) {
            pool.add(STATE_POUNCE);
            weights.add(34);
            pool.add(STATE_CHARGE);
            weights.add(activePillars.isEmpty() ? 18 : 34);
            pool.add(STATE_ROAR);
            weights.add(22);
            if (activePillars.size() < 2) {
                pool.add(STATE_STOMP);
                weights.add(24);
            }
        } else {
            pool.add(STATE_CHARGE);
            weights.add(45);
            pool.add(STATE_POUNCE);
            weights.add(35);
            pool.add(STATE_ROAR);
            weights.add(15);
        }

        // 降低连续重复同一技能的概率
        int total = 0;
        for (int i = 0; i < pool.size(); i++) {
            if (pool.get(i) == lastSkill && pool.size() > 1) {
                weights.set(i, Math.max(4, weights.get(i) / 3));
            }
            total += weights.get(i);
        }
        int pick = this.random.nextInt(Math.max(1, total));
        int chosen = pool.get(0);
        for (int i = 0; i < pool.size(); i++) {
            pick -= weights.get(i);
            if (pick < 0) {
                chosen = pool.get(i);
                break;
            }
        }
        startAction(chosen, target);
    }

    private void startAction(int state, LivingEntity target) {
        this.setActionState(state);
        this.actionTimer = 0;
        this.actionHitApplied = false;
        this.secondSwipeApplied = false;
        this.lastSkill = state;
        this.getNavigation().stop();
        if (target != null && target.isAlive()) {
            Vec3 to = target.position().subtract(this.position());
            Vec3 flat = new Vec3(to.x, 0.0D, to.z);
            this.chargeDir = flat.lengthSqr() > 1e-4 ? flat.normalize() : getHorizontalFacing();
            faceDirection(this.chargeDir);
        }
    }

    private void endAction(int cooldown) {
        this.setActionState(STATE_IDLE);
        this.actionTimer = 0;
        this.actionCooldown = cooldown;
        this.actionHitApplied = false;
        this.secondSwipeApplied = false;
    }

    private void enterStunned(int durationTicks, String reason) {
        releaseChokePlayer(false);
        this.stunTicksRemaining = durationTicks;
        this.setActionState(STATE_STUNNED);
        this.actionTimer = 0;
        this.entityData.set(DATA_STAGGER, 100);
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        this.hurtMarked = true;

        this.level().playSound(null, this.blockPosition(), SoundEvents.RAVAGER_STUNNED, SoundSource.HOSTILE, 2.0F, 0.72F);
        this.level().playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.3F, 0.85F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 2.8D, this.getZ(), 28, 1.2D, 0.7D, 1.2D, 0.2D);
            sl.sendParticles(GOLD_DUST, this.getX(), this.getY() + 2.2D, this.getZ(), 24, 1.4D, 0.8D, 1.4D, 0.05D);
        }

        String msg = switch (reason) {
            case "pillar_crash" -> "✦ 巨狮狂撞石柱轰然晕眩！快【空手右键】触发赫拉克勒斯锁喉！";
            case "shield_pounce" -> "✦ 盾反震晕黄金巨狮！快【空手右键】触发赫拉克勒斯锁喉！";
            case "oral_break" -> "✦ 咆哮被精准打断，巨狮晕眩倒地！快【空手右键】锁喉处决！";
            default -> "✦ 巨狮失衡倒地！快切换空手【右键巨狮】触发赫拉克勒斯锁喉！";
        };
        broadcastActionBarNearby(Component.literal(msg).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        ModNetwork.sendSpeechBubble(this, "「吼……唔……！吾的平衡……！」", BUBBLE_BORDER_P2, 95);
    }

    private void handleActiveAction(ServerLevel sl, LivingEntity target) {
        this.actionTimer++;
        int st = getActionState();

        switch (st) {
            case STATE_STUNNED -> {
                this.getNavigation().stop();
                this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
                if (actionTimer % 5 == 0) {
                    double a = actionTimer * 0.45D;
                    sl.sendParticles(ParticleTypes.CRIT,
                            this.getX() + Math.cos(a) * 1.4D, this.getY() + 2.6D, this.getZ() + Math.sin(a) * 1.4D,
                            3, 0.1D, 0.1D, 0.1D, 0.02D);
                }
                if (actionTimer >= stunTicksRemaining) {
                    this.entityData.set(DATA_STAGGER, 0);
                    endAction(isPhaseTwo() ? 18 : 26);
                }
            }

            case STATE_CHOKE_STRUGGLE -> handleChokeStruggle(sl);

            case STATE_POUNCE -> handlePounce(sl, target);

            case STATE_CHARGE -> handleCharge(sl, target);

            case STATE_ROAR -> handleRoar(sl, target);

            case STATE_CLAW_SWIPE -> handleClawSwipe(sl, target);

            case STATE_STOMP -> handleStomp(sl);

            default -> endAction(20);
        }
    }

    private void handlePounce(ServerLevel sl, LivingEntity target) {
        if (actionTimer == 1) {
            sl.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.5F, 1.15F);
            broadcastActionBarNearby(Component.literal("✦ 巨狮蓄力飞扑！正面【举盾格挡】可弹反积攒 +50% 失衡！")
                    .withStyle(ChatFormatting.GOLD));
        }
        if (actionTimer <= 10) {
            Vec3 flat = target.position().subtract(this.position()).multiply(1, 0, 1);
            if (flat.lengthSqr() > 1e-4) {
                this.chargeDir = flat.normalize();
                faceDirection(this.chargeDir);
            }
            if (actionTimer % 3 == 0) {
                sl.sendParticles(GOLD_DUST, this.getX(), this.getY() + 0.4D, this.getZ(), 8, 1.1D, 0.2D, 1.1D, 0.02D);
            }
        } else if (actionTimer == 11) {
            double spd = isPhaseTwo() ? 1.48D : 1.28D;
            this.setDeltaMovement(chargeDir.x * spd, 0.54D, chargeDir.z * spd);
            this.hurtMarked = true;
            sl.playSound(null, this.blockPosition(), SoundEvents.ENDER_DRAGON_FLAP, SoundSource.HOSTILE, 1.5F, 0.9F);
        } else if (actionTimer >= 12 && actionTimer <= 24 && !actionHitApplied) {
            for (LivingEntity v : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(1.25D),
                    e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                if (v instanceof Player p && isBlockingTowardsLion(p)) {
                    actionHitApplied = true;
                    sl.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.8F, 0.95F);
                    sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1.2D, p.getZ(), 20, 0.4D, 0.4D, 0.4D, 0.15D);
                    this.setDeltaMovement(-chargeDir.x * 0.65D, 0.25D, -chargeDir.z * 0.65D);
                    this.hurtMarked = true;
                    p.displayClientMessage(Component.literal("§6§l✦ 盾反震退巨狮！失衡 +50%！"), true);
                    addStagger(50);
                    if (getActionState() != STATE_STUNNED) {
                        endAction(22);
                    }
                    return;
                }
                actionHitApplied = true;
                v.hurt(this.damageSources().mobAttack(this), isPhaseTwo() ? 18.0F : 15.0F);
                v.push(chargeDir.x * 1.1D, 0.42D, chargeDir.z * 1.1D);
                v.hurtMarked = true;
                break;
            }
        }
        if (actionTimer >= 30) {
            endAction(isPhaseTwo() ? 18 : 26);
        }
    }

    private void handleCharge(ServerLevel sl, LivingEntity target) {
        if (actionTimer == 1) {
            sl.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.8F, 0.85F);
            ModNetwork.sendSpeechBubble(this, "「踏碎一切——！」", BUBBLE_BORDER_P1, 55);
            broadcastActionBarNearby(Component.literal("✦ 狂怒冲撞！引诱巨狮撞击【裂隙石柱】可直接砸晕！")
                    .withStyle(ChatFormatting.YELLOW));
        }
        if (actionTimer <= 10) {
            Vec3 flat = target.position().subtract(this.position()).multiply(1, 0, 1);
            if (flat.lengthSqr() > 1e-4) {
                this.chargeDir = flat.normalize();
                faceDirection(this.chargeDir);
            }
            if (actionTimer % 2 == 0) {
                sl.sendParticles(STONE_PARTICLE, this.getX(), this.getY() + 0.2D, this.getZ(), 6, 0.9D, 0.15D, 0.9D, 0.08D);
            }
            return;
        }
        if (actionTimer <= 38) {
            double spd = isPhaseTwo() ? 0.96D : 0.84D;
            this.setDeltaMovement(chargeDir.x * spd, this.getDeltaMovement().y, chargeDir.z * spd);
            this.hurtMarked = true;
            faceDirection(chargeDir);
            if (actionTimer % 2 == 0) {
                sl.sendParticles(GOLD_DUST, this.getX(), this.getY() + 0.5D, this.getZ(), 4, 0.9D, 0.3D, 0.9D, 0.02D);
            }

            // 检测是否撞碎场中「裂隙石柱」 -> 直接砸晕 + 30 穿透伤 + P2 有概率掉金爪！
            Iterator<ArenaPillar> pit = activePillars.iterator();
            while (pit.hasNext()) {
                ArenaPillar pillar = pit.next();
                double dx = this.getX() - pillar.pos.x;
                double dz = this.getZ() - pillar.pos.z;
                if (dx * dx + dz * dz <= 3.3D * 3.3D) {
                    shatterPillar(sl, pillar);
                    pit.remove();
                    dealBypassDamage(this.damageSources().inWall(), 30.0F);
                    if (isPhaseTwo() && activeClaws.size() < 2 && p2ClawSpawnCooldown <= 0) {
                        spawnBrokenClawBeacon(sl, pillar.pos);
                        p2ClawSpawnCooldown = 180;
                    }
                    enterStunned(120, "pillar_crash");
                    return;
                }
            }

            // 撞击玩家
            if (!actionHitApplied) {
                for (LivingEntity v : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(1.1D),
                        e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                    actionHitApplied = true;
                    v.hurt(this.damageSources().mobAttack(this), isPhaseTwo() ? 20.0F : 16.0F);
                    v.push(chargeDir.x * 1.4D, 0.52D, chargeDir.z * 1.4D);
                    v.hurtMarked = true;
                    break;
                }
            }
            return;
        }
        endAction(isPhaseTwo() ? 18 : 26);
    }

    private void handleRoar(ServerLevel sl, LivingEntity target) {
        this.getNavigation().stop();
        if (target != null && target.isAlive() && actionTimer <= 10) {
            Vec3 flat = target.position().subtract(this.position()).multiply(1, 0, 1);
            if (flat.lengthSqr() > 1e-4) faceDirection(flat.normalize());
        }
        if (actionTimer == 1) {
            sl.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.8F, 0.65F);
            broadcastActionBarNearby(Component.literal("✦ 巨狮张口蓄力咆哮！此时【攻击或射击口腔】可穿透黄金狮皮并打断！")
                    .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
        }
        // 口腔红光弱点提示（ticks 6..32）
        if (actionTimer >= 6 && actionTimer <= 32 && actionTimer % 3 == 0) {
            Vec3 mouth = getMouthWorldPos();
            sl.sendParticles(CRIMSON_DUST, mouth.x, mouth.y, mouth.z, 6, 0.35D, 0.30D, 0.35D, 0.02D);
        }
        if (actionTimer == 33 && !actionHitApplied) {
            actionHitApplied = true;
            sl.playSound(null, this.blockPosition(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 2.2F, 0.78F);
            sl.sendParticles(ParticleTypes.SONIC_BOOM, this.getX(), this.getY() + 2.2D, this.getZ(), 1, 0, 0, 0, 0);
            for (int i = 0; i < 24; i++) {
                double a = (i / 24.0) * Math.PI * 2.0D;
                sl.sendParticles(GOLD_DUST,
                        this.getX() + Math.cos(a) * 5.0D, this.getY() + 1.2D, this.getZ() + Math.sin(a) * 5.0D,
                        2, 0.25D, 0.3D, 0.25D, 0.04D);
            }
            for (LivingEntity v : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(7.5D),
                    e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                Vec3 out = v.position().subtract(this.position()).multiply(1, 0, 1);
                Vec3 dir = out.lengthSqr() > 1e-4 ? out.normalize() : new Vec3(1, 0, 0);
                v.hurt(this.damageSources().sonicBoom(this), isPhaseTwo() ? 14.0F : 11.0F);
                v.push(dir.x * 1.45D, 0.45D, dir.z * 1.45D);
                v.hurtMarked = true;
                v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
            }
        }
        if (actionTimer >= 42) {
            endAction(isPhaseTwo() ? 18 : 26);
        }
    }

    private void handleClawSwipe(ServerLevel sl, LivingEntity target) {
        if (actionTimer == 10 && !actionHitApplied) {
            actionHitApplied = true;
            performClawArc(sl, 13.0F);
        }
        if (actionTimer == 19 && !secondSwipeApplied) {
            secondSwipeApplied = true;
            performClawArc(sl, isPhaseTwo() ? 16.0F : 13.5F);
        }
        if (actionTimer >= 28) {
            endAction(isPhaseTwo() ? 16 : 24);
        }
    }

    private void performClawArc(ServerLevel sl, float dmg) {
        Vec3 fwd = getHorizontalFacing();
        sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.5F, 0.68F);
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK,
                this.getX() + fwd.x * 3.0D, this.getY() + 1.5D, this.getZ() + fwd.z * 3.0D,
                3, 1.0D, 0.25D, 1.0D, 0.0D);
        AABB box = this.getBoundingBox().inflate(3.4D, 1.0D, 3.4D).move(fwd.scale(1.8D));
        for (LivingEntity v : sl.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
            if (v instanceof Player p && isBlockingTowardsLion(p)) {
                addStagger(18);
                sl.playSound(null, p.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2F, 1.0F);
                continue;
            }
            v.hurt(this.damageSources().mobAttack(this), dmg);
            v.push(fwd.x * 0.75D, 0.28D, fwd.z * 0.75D);
            v.hurtMarked = true;
        }
    }

    private void handleStomp(ServerLevel sl) {
        if (actionTimer == 15 && !actionHitApplied) {
            actionHitApplied = true;
            sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.8F, 0.78F);
            sl.sendParticles(STONE_PARTICLE, this.getX(), this.getY() + 0.3D, this.getZ(), 32, 2.5D, 0.4D, 2.5D, 0.14D);
            for (LivingEntity v : sl.getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.0D),
                    e -> e != this && e.isAlive() && !(e instanceof Player p && (p.isCreative() || p.isSpectator())))) {
                Vec3 out = v.position().subtract(this.position()).multiply(1, 0, 1);
                Vec3 dir = out.lengthSqr() > 1e-4 ? out.normalize() : new Vec3(1, 0, 0);
                v.hurt(this.damageSources().mobAttack(this), isPhaseTwo() ? 15.0F : 12.0F);
                v.push(dir.x * 0.9D, 0.52D, dir.z * 0.9D);
                v.hurtMarked = true;
            }
            // 震起并补充至多 3 根裂隙石柱
            if (activePillars.size() < 3) {
                eruptRockPillars(sl, 3 - activePillars.size());
            }
            // P2 震地额外崩落断裂金爪！
            if (isPhaseTwo() && activeClaws.size() < 2 && p2ClawSpawnCooldown <= 0) {
                spawnBrokenClawBeacon(sl, this.position().add(rotateHorizontal(getHorizontalFacing(), 1.2D).scale(3.8D)));
                p2ClawSpawnCooldown = 160;
            }
        }
        if (actionTimer >= 32) {
            endAction(isPhaseTwo() ? 18 : 26);
        }
    }

    // ==================== 赫拉克勒斯空手锁喉处决 ====================
    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand == InteractionHand.MAIN_HAND
                && getActionState() == STATE_STUNNED
                && player.getMainHandItem().isEmpty()
                && this.isAlive()) {
            if (!this.level().isClientSide()) {
                this.chokingPlayerId = player.getUUID();
                this.chokeTicks = 0;
                this.chokeProgress = 0.0F;
                this.chokeInputIcd = 0;
                this.setActionState(STATE_CHOKE_STRUGGLE);
                this.level().playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 1.7F, 0.6F);
                ModNetwork.sendSpeechBubble(this, "「放开！！竟敢徒手扼住吾的喉咙……！」", BUBBLE_BORDER_P2, 65);
                if (player instanceof ServerPlayer sp) {
                    sp.displayClientMessage(Component.literal("§6§l✦ 赫拉克勒斯锁喉！快速连按攻击键/跳跃键压制巨狮！"), true);
                }
            }
            return InteractionResult.sidedSuccess(this.level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    private void handleChokeStruggle(ServerLevel sl) {
        this.getNavigation().stop();
        this.setDeltaMovement(0.0D, this.getDeltaMovement().y, 0.0D);
        this.chokeTicks++;
        if (chokeInputIcd > 0) chokeInputIcd--;

        Player p = chokingPlayerId != null ? sl.getPlayerByUUID(chokingPlayerId) : null;
        if (p == null || !p.isAlive() || p.isSpectator()) {
            releaseChokePlayer(false);
            endAction(20);
            return;
        }

        // 将玩家稳定扣留在狮颈上方并给予短暂无敌保护
        Vec3 holdPos = this.position().add(getHorizontalFacing().scale(0.85D)).add(0.0D, 2.35D, 0.0D);
        p.teleportTo(holdPos.x, holdPos.y, holdPos.z);
        p.setDeltaMovement(0.0D, 0.0D, 0.0D);
        p.fallDistance = 0.0F;
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 15, 4, false, false));

        // 稳健基础进度 + 玩家挥击连按加速
        chokeProgress += 1.6F;
        if (p.swinging && chokeInputIcd <= 0) {
            chokeProgress += 12.0F;
            chokeInputIcd = 4;
            sl.playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.PLAYERS, 1.0F, 0.85F);
            sl.sendParticles(CRIMSON_DUST, holdPos.x, holdPos.y, holdPos.z, 8, 0.45D, 0.45D, 0.45D, 0.04D);
        }

        if (chokeTicks % 8 == 0) {
            sl.sendParticles(GOLD_DUST, this.getX(), this.getY() + 2.0D, this.getZ(), 10, 1.0D, 0.8D, 1.0D, 0.06D);
        }

        if (chokeTicks >= 55) {
            // 完成锁喉！造成 95~135 点无视黄金狮皮的真实伤害
            float bonusRatio = Mth.clamp(chokeProgress / 100.0F, 0.0F, 1.0F);
            float trueDmg = 95.0F + 40.0F * bonusRatio;
            sl.playSound(null, this.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.6F, 1.1F);
            sl.playSound(null, this.blockPosition(), SoundEvents.WITHER_HURT, SoundSource.HOSTILE, 1.6F, 0.72F);
            sl.sendParticles(ParticleTypes.EXPLOSION, holdPos.x, holdPos.y, holdPos.z, 1, 0, 0, 0, 0);
            sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 2.0D, this.getZ(), 36, 1.5D, 1.0D, 1.5D, 0.12D);

            DamageSource src = p instanceof ServerPlayer sp
                    ? this.damageSources().playerAttack(sp)
                    : this.damageSources().mobAttack(p);
            dealBypassDamage(src, trueDmg);
            p.displayClientMessage(Component.literal(String.format("§6§l✦ 赫拉克勒斯锁喉重创巨狮！造成 %.0f 点真实伤害！", trueDmg)), true);

            releaseChokePlayer(true);
            this.entityData.set(DATA_STAGGER, 0);
            endAction(isPhaseTwo() ? 22 : 30);
        }
    }

    private void releaseChokePlayer(boolean launchSafeBack) {
        if (chokingPlayerId != null && this.level() instanceof ServerLevel sl) {
            Player p = sl.getPlayerByUUID(chokingPlayerId);
            if (p != null && p.isAlive() && launchSafeBack) {
                Vec3 back = getHorizontalFacing().scale(-1.0D);
                p.setDeltaMovement(back.x * 0.95D, 0.42D, back.z * 0.95D);
                p.hurtMarked = true;
                p.fallDistance = 0.0F;
            }
        }
        chokingPlayerId = null;
        chokeTicks = 0;
        chokeProgress = 0.0F;
    }

    // ==================== 黄金狮皮减伤 / 弹刀 / 弱点 / 金爪破皮 ====================
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.level().isClientSide()) return false;

        // 1. 允许 /kill 及内部真实伤害（撞柱、锁喉）
        if (bypassPeltDamage || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }

        // 2. 路径 A：手持「断裂的涅墨亚金爪」——直接撕裂黄金狮皮，1.5x 破甲暴击！
        if (source.getEntity() instanceof LivingEntity attacker
                && attacker.getMainHandItem().is(ModItems.NEMEAN_BROKEN_CLAW.get())) {
            this.level().playSound(null, this.blockPosition(), SoundEvents.ITEM_BREAK, SoundSource.PLAYERS, 1.3F, 1.35F);
            this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.5F, 0.95F);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(GOLD_DUST, this.getX(), this.getY() + 1.9D, this.getZ(), 18, 0.9D, 0.7D, 0.9D, 0.14D);
                sl.sendParticles(CRIMSON_DUST, this.getX(), this.getY() + 1.9D, this.getZ(), 12, 0.7D, 0.6D, 0.7D, 0.12D);
            }
            if (attacker instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.literal("§6§l✦ 以彼之爪，撕裂黄金狮皮！（1.5× 破甲）"), true);
            }
            addStagger(12);
            return super.hurt(source, amount * 1.5F);
        }

        // 3. 路径 B：口腔弱点（咆哮张口期 ticks 6..32，正面 105° 锥形或投射物命中）
        if (getActionState() == STATE_ROAR && actionTimer >= 6 && actionTimer <= 32 && isOralWeakPointHit(source)) {
            if (source.getDirectEntity() instanceof Projectile proj) {
                proj.discard();
            }
            this.level().playSound(null, this.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.6F, 1.15F);
            this.level().playSound(null, this.blockPosition(), SoundEvents.RAVAGER_HURT, SoundSource.HOSTILE, 1.5F, 0.85F);
            if (this.level() instanceof ServerLevel sl) {
                Vec3 mouth = getMouthWorldPos();
                sl.sendParticles(CRIMSON_DUST, mouth.x, mouth.y, mouth.z, 22, 0.45D, 0.45D, 0.45D, 0.12D);
                sl.sendParticles(ParticleTypes.CRIT, mouth.x, mouth.y, mouth.z, 14, 0.4D, 0.4D, 0.4D, 0.18D);
            }
            broadcastActionBarNearby(Component.literal("§e§l✦ 精准命中口腔弱点！穿透黄金狮皮！失衡 +45%！"));
            boolean ok = super.hurt(source, amount);
            addStagger(45);
            if (getActionState() == STATE_STUNNED) {
                ModNetwork.sendSpeechBubble(this, "「吼呜——！嘴……！」", BUBBLE_BORDER_P2, 70);
            } else {
                endAction(20);
            }
            return ok;
        }

        // 4. 路径 C：眩晕倒地期间允许 35% 磨血（防卡死），同时提醒空手右键锁喉
        if (getActionState() == STATE_STUNNED) {
            if (source.getEntity() instanceof ServerPlayer sp) {
                sp.displayClientMessage(Component.literal("§e✦ 巨狮已眩晕！切换【空手右键】可发动超高真伤「赫拉克勒斯锁喉」！"), true);
            }
            return super.hurt(source, amount * 0.35F);
        }

        // 5. 常规攻击被黄金狮皮完全弹开（0 生命伤害 + 金铁火花 + 少量钝击失衡）
        if (source.getDirectEntity() instanceof Projectile proj) {
            Vec3 rev = proj.getDeltaMovement().scale(-0.65D).add(0.0D, 0.25D, 0.0D);
            proj.setDeltaMovement(rev);
            proj.hurtMarked = true;
        }
        this.level().playSound(null, this.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 0.9F, 1.55F);
        this.level().playSound(null, this.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 1.2F, 1.2F);
        if (this.level() instanceof ServerLevel sl) {
            Vec3 hitPos = source.getEntity() != null
                    ? this.position().add(0, 1.8D, 0).lerp(source.getEntity().position().add(0, 1.2D, 0), 0.35D)
                    : this.position().add(0, 1.8D, 0);
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, hitPos.x, hitPos.y, hitPos.z, 12, 0.4D, 0.4D, 0.4D, 0.16D);
            sl.sendParticles(GOLD_DUST, hitPos.x, hitPos.y, hitPos.z, 8, 0.4D, 0.4D, 0.4D, 0.04D);
        }

        int bluntStagger = 3;
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            bluntStagger = 14;
        } else if (source.getEntity() instanceof LivingEntity attacker) {
            ItemStack held = attacker.getMainHandItem();
            if (held.isEmpty() || held.getItem() instanceof AxeItem) {
                bluntStagger = 6;
            }
        }
        addStagger(bluntStagger);

        if (this.tickCount - lastHintTick >= 70 && source.getEntity() instanceof ServerPlayer sp) {
            lastHintTick = this.tickCount;
            sp.displayClientMessage(Component.literal("§6✦ 黄金狮皮刀枪不入！盾反扑击、诱其撞柱、咆哮时射口，晕眩后【空手右键锁喉】！"), true);
        }
        return false;
    }

    private boolean isOralWeakPointHit(DamageSource source) {
        Vec3 fwd = getHorizontalFacing();
        Entity src = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (src == null) return false;
        Vec3 toSrc = src.position().subtract(this.position()).multiply(1, 0, 1);
        double dist = toSrc.length();
        if (dist > 14.0D && !(src instanceof Projectile)) return false;
        if (dist < 1e-4) return true;
        double dot = fwd.dot(toSrc.normalize());
        return dot >= Math.cos(Math.toRadians(58.0D)); // 正面约 116° 宽容扇形
    }

    private void dealBypassDamage(DamageSource source, float amount) {
        this.bypassPeltDamage = true;
        try {
            super.hurt(source, amount);
        } finally {
            this.bypassPeltDamage = false;
        }
    }

    // ==================== 场中裂隙石柱 & P2 断裂金爪信标（BlockDisplay） ====================
    private void eruptRockPillars(ServerLevel sl, int count) {
        sl.playSound(null, this.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.HOSTILE, 2.0F, 0.72F);
        double baseAng = this.random.nextDouble() * Math.PI * 2.0D;
        for (int i = 0; i < count; i++) {
            double ang = baseAng + (Math.PI * 2.0D * i) / Math.max(1, count);
            double r = 9.0D + this.random.nextDouble() * 4.5D;
            double px = this.getX() + Math.cos(ang) * r;
            double pz = this.getZ() + Math.sin(ang) * r;
            double py = findGroundY(sl, px, this.getY(), pz);

            Display.BlockDisplay disp = EntityType.BLOCK_DISPLAY.create(sl);
            if (disp == null) continue;
            disp.setPos(px, py, pz);
            disp.setNoGravity(true);
            disp.setInvulnerable(true);
            disp.noPhysics = true;
            Transformation trans = new Transformation(
                    new Vector3f(-0.75F, 0.0F, -0.75F),
                    new Quaternionf(),
                    new Vector3f(1.5F, 4.4F, 1.5F),
                    new Quaternionf()
            );
            applyBlockDisplayNbt(disp, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), trans, 4, 0);
            sl.addFreshEntity(disp);
            activePillars.add(new ArenaPillar(disp.getUUID(), new Vec3(px, py, pz)));
            sl.sendParticles(STONE_PARTICLE, px, py + 1.5D, pz, 18, 0.7D, 1.4D, 0.7D, 0.12D);
        }
    }

    private void shatterPillar(ServerLevel sl, ArenaPillar pillar) {
        Entity e = sl.getEntity(pillar.uuid);
        if (e != null) e.discard();
        sl.playSound(null, pillar.pos.x, pillar.pos.y + 1.5D, pillar.pos.z,
                SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 0.8F);
        sl.sendParticles(STONE_PARTICLE, pillar.pos.x, pillar.pos.y + 2.0D, pillar.pos.z,
                40, 1.2D, 1.8D, 1.2D, 0.2D);
    }

    private void spawnBrokenClawBeacon(ServerLevel sl, Vec3 nearPos) {
        double py = findGroundY(sl, nearPos.x, this.getY(), nearPos.z);
        Vec3 spawnPos = new Vec3(nearPos.x, py, nearPos.z);
        Display.BlockDisplay disp = EntityType.BLOCK_DISPLAY.create(sl);
        if (disp == null) return;
        disp.setPos(spawnPos.x, spawnPos.y + 0.5D, spawnPos.z);
        disp.setNoGravity(true);
        disp.setInvulnerable(true);
        disp.noPhysics = true;
        Transformation trans = new Transformation(
                new Vector3f(-0.18F, 0.0F, -0.18F),
                Axis.ZP.rotationDegrees(26.0F),
                new Vector3f(0.36F, 1.35F, 0.36F),
                new Quaternionf()
        );
        applyBlockDisplayNbt(disp, Blocks.GOLD_BLOCK.defaultBlockState(), trans, 0, 0);
        sl.addFreshEntity(disp);
        activeClaws.add(new GroundClaw(disp.getUUID(), spawnPos, 500)); // 25s
        sl.sendParticles(GOLD_DUST, spawnPos.x, spawnPos.y + 1.0D, spawnPos.z, 20, 0.4D, 0.8D, 0.4D, 0.06D);
        broadcastActionBarNearby(Component.literal("§6§l✦ 「断裂的涅墨亚金爪」已崩落！靠近拾取后可直接劈开黄金狮皮！"));
    }

    private void tickPillarsAndClaws(ServerLevel sl) {
        Iterator<ArenaPillar> pit = activePillars.iterator();
        while (pit.hasNext()) {
            ArenaPillar p = pit.next();
            Entity e = sl.getEntity(p.uuid);
            if (e == null || !e.isAlive()) {
                pit.remove();
                continue;
            }
            if (this.tickCount % 12 == 0) {
                sl.sendParticles(GOLD_DUST, p.pos.x, p.pos.y + 2.5D, p.pos.z, 2, 0.65D, 1.4D, 0.65D, 0.01D);
            }
        }

        Iterator<GroundClaw> cit = activeClaws.iterator();
        while (cit.hasNext()) {
            GroundClaw c = cit.next();
            c.ticksLeft--;
            Entity e = sl.getEntity(c.uuid);
            if (e == null || !e.isAlive() || c.ticksLeft <= 0) {
                if (e != null) e.discard();
                cit.remove();
                continue;
            }
            if (this.tickCount % 6 == 0) {
                sl.sendParticles(ParticleTypes.FLAME, c.pos.x, c.pos.y + 0.9D, c.pos.z, 2, 0.25D, 0.45D, 0.25D, 0.02D);
                sl.sendParticles(ParticleTypes.END_ROD, c.pos.x, c.pos.y + 1.3D, c.pos.z, 1, 0.15D, 0.3D, 0.15D, 0.01D);
            }
            // 玩家走近 2.6 格内自动拾取
            List<ServerPlayer> near = sl.getPlayers(p -> p.isAlive() && !p.isSpectator()
                    && p.position().distanceToSqr(c.pos) <= 2.6D * 2.6D);
            if (!near.isEmpty()) {
                ServerPlayer picker = near.get(0);
                ItemStack clawStack = new ItemStack(ModItems.NEMEAN_BROKEN_CLAW.get());
                if (!picker.getInventory().add(clawStack)) {
                    picker.drop(clawStack, false);
                }
                sl.playSound(null, picker.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 1.3F, 1.2F);
                picker.displayClientMessage(Component.literal("§6§l✦ 拾取「断裂的涅墨亚金爪」！挥舞它可直接劈开黄金狮皮（1.5× 破甲）！"), true);
                e.discard();
                cit.remove();
            }
        }
    }

    private void cleanupDisplays() {
        if (this.level() instanceof ServerLevel sl) {
            for (ArenaPillar p : activePillars) {
                Entity e = sl.getEntity(p.uuid);
                if (e != null) e.discard();
            }
            for (GroundClaw c : activeClaws) {
                Entity e = sl.getEntity(c.uuid);
                if (e != null) e.discard();
            }
        }
        activePillars.clear();
        activeClaws.clear();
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

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        // 剧情狮王由战后【净化】抉择直接授予黄金狮皮，避免吞噬线也凭空获得
        if (!this.level().isClientSide() && !this.getTags().contains("tt_act2_lion")) {
            this.level().addFreshEntity(new ItemEntity(this.level(),
                    this.getX(), this.getY() + 1.0D, this.getZ(),
                    new ItemStack(ModItems.NEMEAN_GOLDEN_PELT.get())));
        }
    }

    @Override
    public void die(DamageSource cause) {
        releaseChokePlayer(true);
        cleanupDisplays();
        this.bossEvent.removeAllPlayers();
        super.die(cause);
    }

    @Override
    public void remove(RemovalReason reason) {
        releaseChokePlayer(false);
        cleanupDisplays();
        this.bossEvent.removeAllPlayers();
        super.remove(reason);
    }

    private Vec3 getHorizontalFacing() {
        float rad = this.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Math.sin(rad), 0.0D, Math.cos(rad)).normalize();
    }

    private Vec3 getMouthWorldPos() {
        return this.position().add(getHorizontalFacing().scale(1.1D)).add(0.0D, 3.05D, 0.0D);
    }

    private void faceDirection(Vec3 dir) {
        if (dir.lengthSqr() < 1e-5) return;
        float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90.0F;
        this.setYRot(yaw);
        this.yBodyRot = yaw;
        this.yHeadRot = yaw;
    }

    private boolean isBlockingTowardsLion(Player p) {
        if (!p.isBlocking()) return false;
        Vec3 toLion = this.position().subtract(p.position()).multiply(1, 0, 1);
        if (toLion.lengthSqr() < 1e-4) return true;
        return p.getViewVector(1.0F).multiply(1, 0, 1).normalize().dot(toLion.normalize()) >= 0.35D;
    }

    private static double findGroundY(ServerLevel sl, double x, double refY, double z) {
        int bx = Mth.floor(x);
        int bz = Mth.floor(z);
        int startY = Mth.floor(refY);
        if (sl.getBlockState(new BlockPos(bx, startY, bz)).blocksMotion()) {
            for (int dy = 1; dy <= 5; dy++) {
                BlockPos pos = new BlockPos(bx, startY + dy, bz);
                if (!sl.getBlockState(pos).blocksMotion() && sl.getBlockState(pos.below()).blocksMotion()) {
                    return pos.getY();
                }
            }
        } else {
            for (int dy = 0; dy <= 7; dy++) {
                BlockPos pos = new BlockPos(bx, startY - dy, bz);
                if (sl.getBlockState(pos).blocksMotion() && !sl.getBlockState(pos.above()).blocksMotion()) {
                    return pos.getY() + 1.0D;
                }
            }
        }
        return sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bx, bz);
    }

    private static Vec3 rotateHorizontal(Vec3 dir, double angleRad) {
        double cos = Math.cos(angleRad);
        double sin = Math.sin(angleRad);
        return new Vec3(dir.x * cos - dir.z * sin, 0.0D, dir.x * sin + dir.z * cos).normalize();
    }

    private void broadcastNearby(Component msg) {
        if (this.level().isClientSide()) return;
        for (ServerPlayer player : this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(56.0D))) {
            player.sendSystemMessage(msg);
        }
    }

    private void broadcastActionBarNearby(Component msg) {
        if (this.level().isClientSide()) return;
        for (ServerPlayer player : this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0D))) {
            player.displayClientMessage(msg, true);
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RAVAGER_DEATH;
    }

    private static class ArenaPillar {
        final UUID uuid;
        final Vec3 pos;

        ArenaPillar(UUID uuid, Vec3 pos) {
            this.uuid = uuid;
            this.pos = pos;
        }
    }

    private static class GroundClaw {
        final UUID uuid;
        final Vec3 pos;
        int ticksLeft;

        GroundClaw(UUID uuid, Vec3 pos, int ticksLeft) {
            this.uuid = uuid;
            this.pos = pos;
            this.ticksLeft = ticksLeft;
        }
    }
}
