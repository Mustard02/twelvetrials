package com.twelvetrials.bosses.entity;

import com.twelvetrials.bosses.event.TownDialogueManager;
import com.twelvetrials.bosses.network.ModNetwork;
import com.twelvetrials.bosses.registry.ModEntities;
import com.twelvetrials.bosses.registry.ModItems;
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
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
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

import java.util.List;

/**
 * 圣裔守望者 (Trial Sentinel NPC)
 *
 * 灾厄之王试炼总控 NPC：
 *   - 右键发起「三波协同袭击守护战」，玩家需保护守望者并击溃小怪配合阵容。
 *   - 波次 1（压制先锋）：2 掠夺者（双侧弩手）+ 2 卫道士（分兵压制玩家与守望者）+ 1 女巫（减益/治疗）。
 *   - 波次 2（立体围攻）：1 唤魔者（尖牙/恼鬼）+ 1 劫掠兽（撞击破阵）+ 2 掠夺者 + 1 卫道士。
 *   - 波次 3（王旗总攻）：1 灾厄之王（200 HP 指挥官）+ 2 掠夺者 + 2 卫道士 + 1 唤魔者 + 1 女巫。
 *   - 防软锁：守望者血条耗尽即判试炼失败，自动清除本场所有召唤敌对生物并满血留在原处，随时可再次右键重启试炼。
 *   - 胜利交付：守望者存活且三波全部清空后，右键从他手中领取「希波吕忒的战神腰带」。
 */
public class TrialSentinelEntity extends PathfinderMob implements GeoEntity {
    public static final int STATE_IDLE = 0;
    public static final int STATE_ACTIVE = 1;
    public static final int STATE_READY_TO_CLAIM = 2;
    public static final int STATE_COMPLETED = 3;

    private static final int TOTAL_WAVES = 3;

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.trial_sentinel.idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("animation.trial_sentinel.walk");
    private static final RawAnimation ANIM_ATTACK = RawAnimation.begin().thenPlay("animation.trial_sentinel.attack");
    private static final RawAnimation ANIM_DOWNED = RawAnimation.begin().thenLoop("animation.trial_sentinel.downed");

    private static final EntityDataAccessor<Integer> DATA_TRIAL_STATE =
            SynchedEntityData.defineId(TrialSentinelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_ATTACK_ANIM_TICKS =
            SynchedEntityData.defineId(TrialSentinelEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STORY_NPC =
            SynchedEntityData.defineId(TrialSentinelEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_DOWNED =
            SynchedEntityData.defineId(TrialSentinelEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> DATA_FOLLOW_ALLY =
            SynchedEntityData.defineId(TrialSentinelEntity.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent protectBar = new ServerBossEvent(
            Component.literal("保护目标：圣裔守望者"), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.PROGRESS);

    private int currentWave = 0;
    private int interWaveTimer = 0;
    private int defendCooldown = 0;
    private int pulseCooldown = 0;
    private int barCheckTimer = 0;
    private boolean hasAnchor = false;
    private BlockPos anchorPos = BlockPos.ZERO;
    private boolean rewardClaimed = false;

    public TrialSentinelEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        this.setMaxUpStep(1.0F);
        this.protectBar.setVisible(false);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.55D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_TRIAL_STATE, STATE_IDLE);
        this.entityData.define(DATA_ATTACK_ANIM_TICKS, 0);
        this.entityData.define(DATA_STORY_NPC, false);
        this.entityData.define(DATA_DOWNED, false);
        this.entityData.define(DATA_FOLLOW_ALLY, true);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    public int getTrialState() {
        return this.entityData.get(DATA_TRIAL_STATE);
    }

    private void setTrialState(int state) {
        this.entityData.set(DATA_TRIAL_STATE, state);
    }

    public boolean isStoryNpc() {
        return this.entityData.get(DATA_STORY_NPC);
    }

    public void setStoryNpc(boolean storyNpc) {
        this.entityData.set(DATA_STORY_NPC, storyNpc);
    }

    public boolean isDowned() {
        return this.entityData.get(DATA_DOWNED);
    }

    public void setDowned(boolean downed) {
        this.entityData.set(DATA_DOWNED, downed);
    }

    public boolean isFollowAlly() {
        return this.entityData.get(DATA_FOLLOW_ALLY);
    }

    public void setFollowAlly(boolean follow) {
        this.entityData.set(DATA_FOLLOW_ALLY, follow);
    }

    private int readStoryStage() {
        if (!(this.level() instanceof ServerLevel sl)) return 0;
        var sb = sl.getServer().getScoreboard();
        var obj = sb.getObjective("tt_stage");
        if (obj == null || !sb.hasPlayerScore("#stage", obj)) return 0;
        return sb.getOrCreatePlayerScore("#stage", obj).getScore();
    }

    private int readStoryBusy() {
        if (!(this.level() instanceof ServerLevel sl)) return 0;
        var sb = sl.getServer().getScoreboard();
        var obj = sb.getObjective("tt_busy");
        if (obj == null || !sb.hasPlayerScore("#busy", obj)) return 0;
        return sb.getOrCreatePlayerScore("#busy", obj).getScore();
    }

    private void runStoryFunction(ServerPlayer sp, String fnName) {
        var server = sp.getServer();
        if (server == null) return;
        server.getCommands().performPrefixedCommand(
                server.createCommandSourceStack().withSuppressedOutput(),
                "function " + fnName
        );
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) return;

        boolean hasStoryTag = this.getTags().contains("tt_wounded_dragon")
                || this.getTags().contains("tt_story_dragon");
        if (hasStoryTag && !isStoryNpc()) {
            setStoryNpc(true);
        }

        if (isStoryNpc() || hasStoryTag) {
            // 防止旧存档误触发的三波袭击卡死主线
            if (getTrialState() == STATE_ACTIVE) {
                cleanupRaidersOnFail();
                setTrialState(STATE_IDLE);
                this.protectBar.setVisible(false);
                this.protectBar.removeAllPlayers();
            }
            int st = readStoryStage();
            if (st >= 5 && st <= 12 && !isDowned()) {
                setDowned(true);
            } else if (st >= 13 && isDowned()) {
                setDowned(false);
            }
        }
    }

    @Override
    public boolean removeWhenFarAway(double distSq) {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // 允许 /kill 与虚空等无视无敌的伤害正常清除实体
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        // 避免玩家误伤友方守望者 NPC（创造模式仍可测试/清除）
        if (source.getEntity() instanceof Player && !source.isCreativePlayer()) {
            return false;
        }
        if (this.isInvulnerableTo(source)) {
            return false;
        }
        // 拦截致命伤害：绝不死亡消失！清场召唤敌怪并留在原处等待下一次交互
        if (!this.level().isClientSide() && this.getHealth() - amount <= 1.0F) {
            handleTrialFailureReset();
            return false;
        }
        return super.hurt(source, amount);
    }

    private void handleTrialFailureReset() {
        boolean wasActive = (getTrialState() == STATE_ACTIVE);

        // 1. 满血复位并清除异常状态与仇恨，原地驻守不消失
        this.setHealth(this.getMaxHealth());
        this.clearFire();
        this.removeAllEffects();
        this.setTarget(null);
        this.setLastHurtByMob(null);
        this.setPersistenceRequired();
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.hurtMarked = true;

        // 2. 彻底清除本场召唤的灾厄之王、袭击小怪与恼鬼（附带消散烟雾粒子）
        cleanupRaidersOnFail();

        // 3. 重置试炼状态（已胜利/已领奖状态下保持原状态以免丢奖）
        this.currentWave = 0;
        this.interWaveTimer = 0;
        this.defendCooldown = 0;
        this.pulseCooldown = 0;
        if (wasActive || getTrialState() == STATE_IDLE) {
            this.setTrialState(STATE_IDLE);
        }
        this.protectBar.setProgress(1.0F);
        this.protectBar.setVisible(false);

        // 4. 演出反馈：留在原地并清晰告知玩家可再次右键重开试炼
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.TOTEM_USE, SoundSource.NEUTRAL, 1.0F, 0.85F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    this.getX(), this.getY() + 1.4, this.getZ(),
                    24, 0.55, 0.65, 0.55, 0.12);
            sl.sendParticles(ParticleTypes.END_ROD,
                    this.getX(), this.getY() + 1.6, this.getZ(),
                    16, 0.5, 0.5, 0.5, 0.05);
        }

        String bubbleLine = "「试炼失败……我已驱散余孽。整顿后再次右键我重启试炼！」";
        ModNetwork.sendSpeechBubble(this, bubbleLine, 0xFF7755, 100);
        if (wasActive) {
            broadcastNearby(Component.literal("【试炼失败】圣裔守望者血量耗尽，已驱散本场所有敌对袭击怪！他仍在原处静候，整顿后再次右键即可重启试炼。")
                    .withStyle(ChatFormatting.RED));
        }
        this.protectBar.removeAllPlayers();
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (this.level().isClientSide()) {
            return InteractionResult.SUCCESS;
        }

        // 剧情守望者（龙人）：绝不触发三波灾厄袭击试炼，统一打开《巫师 3》风分支对话框
        boolean hasStoryTag = this.getTags().contains("tt_wounded_dragon")
                || this.getTags().contains("tt_story_dragon");
        if (isStoryNpc() || isDowned() || hasStoryTag) {
            setStoryNpc(true);
            if (player instanceof ServerPlayer sp) {
                TownDialogueManager.openDragonDialogue(sp, this, "root");
            }
            return InteractionResult.CONSUME;
        }

        int state = getTrialState();
        if (state == STATE_IDLE) {
            startTrial(player);
        } else if (state == STATE_ACTIVE) {
            int left = getTrackedAliveRaiders().size();
            player.sendSystemMessage(Component.literal(
                    "「守住阵线！当前第 " + currentWave + "/" + TOTAL_WAVES + " 波，剩余灾厄单位：" + left + "。」")
                    .withStyle(ChatFormatting.YELLOW));
        } else if (state == STATE_READY_TO_CLAIM) {
            giveTrialReward(player);
        } else {
            player.sendSystemMessage(Component.literal(
                    "「试炼已成。持此腰带，继续你的十二试炼之路吧。」")
                    .withStyle(ChatFormatting.AQUA));
        }
        return InteractionResult.CONSUME;
    }

    private void startTrial(Player starter) {
        this.anchorPos = this.blockPosition();
        this.hasAnchor = true;
        this.currentWave = 1;
        this.interWaveTimer = 0;
        this.setHealth(this.getMaxHealth());
        this.setTrialState(STATE_ACTIVE);
        this.protectBar.setVisible(true);
        this.protectBar.setProgress(1.0F);
        updateNearbyBarPlayers();

        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.RAID_HORN.get(), SoundSource.NEUTRAL, 2.0F, 1.0F);
        broadcastNearby(Component.literal("【圣裔守望者】「灾厄军团正在逼近！护我周全，击退三波协同袭击！」")
                .withStyle(ChatFormatting.GOLD));
        spawnWave(1, starter);
    }

    private void giveTrialReward(Player player) {
        if (rewardClaimed) {
            setTrialState(STATE_COMPLETED);
            return;
        }
        rewardClaimed = true;
        setTrialState(STATE_COMPLETED);
        ItemStack belt = new ItemStack(ModItems.WAR_GOD_BELT.get());
        if (!player.getInventory().add(belt)) {
            player.drop(belt, false);
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.2F, 1.0F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                    this.getX(), this.getY() + 1.6, this.getZ(),
                    28, 0.5, 0.6, 0.5, 0.12);
        }
        player.sendSystemMessage(Component.literal("【圣裔守望者】「多亏有你！收下【希波吕忒的战神腰带】吧——这便是你第二枚试炼信物。」")
                .withStyle(ChatFormatting.GOLD));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (!hasAnchor) {
            this.anchorPos = this.blockPosition();
            this.hasAnchor = true;
        }

        int animTicks = this.entityData.get(DATA_ATTACK_ANIM_TICKS);
        if (animTicks > 0) {
            this.entityData.set(DATA_ATTACK_ANIM_TICKS, animTicks - 1);
        }
        if (defendCooldown > 0) defendCooldown--;
        if (pulseCooldown > 0) pulseCooldown--;

        int state = getTrialState();

        // 苏醒后的剧情守望者（龙人）：主动追击敌对怪物、挥剑攻击、释放圣光震波护主并跟随玩家
        if (isStoryNpc() && !isDowned() && !this.isNoAi()) {
            handleStoryAllyCombat();
            return;
        }

        // 待机与可领奖提示粒子
        if (this.tickCount % 16 == 0 && this.level() instanceof ServerLevel sl) {
            if (state == STATE_IDLE) {
                sl.sendParticles(ParticleTypes.END_ROD,
                        this.getX(), this.getY() + 2.25, this.getZ(),
                        1, 0.25, 0.15, 0.25, 0.01);
            } else if (state == STATE_READY_TO_CLAIM) {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                        this.getX(), this.getY() + 2.1, this.getZ(),
                        3, 0.4, 0.35, 0.4, 0.02);
            }
        }

        if (state != STATE_ACTIVE) {
            this.protectBar.setVisible(false);
            return;
        }

        // 更新守护血条与附近玩家可见性
        this.protectBar.setVisible(true);
        this.protectBar.setProgress(this.getHealth() / this.getMaxHealth());
        if (++barCheckTimer >= 20) {
            barCheckTimer = 0;
            updateNearbyBarPlayers();
        }

        // 限制守望者在锚点附近防守，防止被击飞或引走过远
        double anchorDistSq = this.distanceToSqr(anchorPos.getX() + 0.5, anchorPos.getY(), anchorPos.getZ() + 0.5);
        if (anchorDistSq > 100.0D) {
            this.getNavigation().moveTo(anchorPos.getX() + 0.5, anchorPos.getY(), anchorPos.getZ() + 0.5, 1.05D);
        }

        // 适度自卫：击退贴脸的灾厄怪（无法单挑波次，仅争取玩家回援时间）
        handleSelfDefense();

        // 检查波次推进
        if (interWaveTimer > 0) {
            interWaveTimer--;
            this.protectBar.setName(Component.literal("保护目标：圣裔守望者 · 下一波即将来袭 (" + ((interWaveTimer / 20) + 1) + "s)"));
            if (interWaveTimer == 0) {
                currentWave++;
                Player nearest = this.level().getNearestPlayer(this, 48.0D);
                spawnWave(currentWave, nearest);
            }
            return;
        }

        List<Mob> remaining = getTrackedAliveRaiders();
        this.protectBar.setName(Component.literal(
                "保护目标：圣裔守望者 · 第 " + currentWave + "/" + TOTAL_WAVES + " 波 (剩余 " + remaining.size() + ")"));

        if (remaining.isEmpty()) {
            // 清场残留恼鬼防止卡关
            discardNearbyVexes();
            if (currentWave >= TOTAL_WAVES) {
                // 试炼胜利！
                setTrialState(STATE_READY_TO_CLAIM);
                this.protectBar.setVisible(false);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.4F, 1.0F);
                broadcastNearby(Component.literal("【袭击已击退！】圣裔守望者安然无恙——右键他领取【希波吕忒的战神腰带】！")
                        .withStyle(ChatFormatting.GOLD));
            } else {
                // 休整 4 秒进入下一波
                interWaveTimer = 80;
                this.heal(12.0F);
                this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                        SoundEvents.RAID_HORN.get(), SoundSource.NEUTRAL, 1.6F, 1.15F);
                broadcastNearby(Component.literal("第 " + currentWave + " 波已击退！守望者略作休整，下一波即将抵达！")
                        .withStyle(ChatFormatting.GREEN));
            }
        }
    }

    private void handleStoryAllyCombat() {
        if (this.tickCount % 40 == 0 && this.getHealth() < this.getMaxHealth()) {
            this.heal(1.0F);
        }

        List<Mob> hostiles = this.level().getEntitiesOfClass(Mob.class,
                this.getBoundingBox().inflate(24.0D, 12.0D, 24.0D),
                m -> m.isAlive()
                        && (m instanceof Monster || m.getTags().contains("tt_enforcer"))
                        && !m.isInvulnerable()
                        && !m.getTags().contains("tt_raid_boss")
                        && !m.getTags().contains("tt_raid_guard")
                        && !(m instanceof TrialSentinelEntity));

        if (!hostiles.isEmpty()) {
            Mob target = null;
            int bestPriority = Integer.MAX_VALUE;
            double bestDistSq = Double.MAX_VALUE;
            for (Mob m : hostiles) {
                int prio = m.getTags().contains("tt_enforcer") ? 0 : (m.getTarget() instanceof Player ? 1 : 2);
                double dSq = this.distanceToSqr(m);
                if (prio < bestPriority || (prio == bestPriority && dSq < bestDistSq)) {
                    bestPriority = prio;
                    bestDistSq = dSq;
                    target = m;
                }
            }
            if (target != null) {
                this.getLookControl().setLookAt(target, 35.0F, 35.0F);
                this.getNavigation().moveTo(target, 1.32D);

                if (bestDistSq <= 12.25D && defendCooldown <= 0) {
                    defendCooldown = 20;
                    this.entityData.set(DATA_ATTACK_ANIM_TICKS, 14);
                    target.hurt(this.damageSources().mobAttack(this), 8.5F);
                    Vec3 kb = target.position().subtract(this.position());
                    Vec3 flat = new Vec3(kb.x, 0, kb.z);
                    if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
                    target.push(flat.x * 0.38D, 0.18D, flat.z * 0.38D);
                    target.hurtMarked = true;
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.NEUTRAL, 0.9F, 1.05F);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.SWEEP_ATTACK,
                                (this.getX() + target.getX()) * 0.5,
                                this.getY() + 1.3,
                                (this.getZ() + target.getZ()) * 0.5,
                                1, 0, 0, 0, 0);
                    }
                }

                // 圣光守护震波：被围攻或怪物逼近玩家时 AoE 击退并给予玩家短暂再生
                long closeCount = hostiles.stream().filter(m -> this.distanceToSqr(m) <= 25.0D).count();
                Player nearPlayer = this.level().getNearestPlayer(this, 12.0D);
                boolean playerInDanger = nearPlayer != null && hostiles.stream().anyMatch(m -> nearPlayer.distanceToSqr(m) <= 16.0D);
                if ((closeCount >= 2 || playerInDanger) && pulseCooldown <= 0) {
                    pulseCooldown = 100;
                    this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                            SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 1.1F, 1.25F);
                    if (this.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY() + 1.2, this.getZ(),
                                22, 1.4, 0.6, 1.4, 0.12);
                    }
                    for (Mob h : hostiles) {
                        if (this.distanceToSqr(h) <= 30.25D) {
                            h.hurt(this.damageSources().mobAttack(this), 5.0F);
                            Vec3 kb = h.position().subtract(this.position());
                            Vec3 flat = new Vec3(kb.x, 0, kb.z);
                            if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
                            h.push(flat.x * 0.65D, 0.25D, flat.z * 0.65D);
                            h.hurtMarked = true;
                        }
                    }
                    if (nearPlayer != null) {
                        nearPlayer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 0, true, false));
                    }
                }
                return;
            }
        }

        // 无敌情时按需跟随玩家
        if (isFollowAlly()) {
            Player nearest = this.level().getNearestPlayer(this, 32.0D);
            if (nearest != null) {
                double dSq = this.distanceToSqr(nearest);
                if (dSq > 25.0D) {
                    this.getNavigation().moveTo(nearest, 1.18D);
                } else if (dSq < 12.25D) {
                    this.getNavigation().stop();
                }
            }
        }
    }

    private void handleSelfDefense() {
        List<Mob> threats = this.level().getEntitiesOfClass(Mob.class, this.getBoundingBox().inflate(5.5D),
                m -> m.isAlive() && IllagerKingEntity.isRaidAlly(m));
        if (threats.isEmpty()) {
            return;
        }
        Mob closest = threats.get(0);
        double best = this.distanceToSqr(closest);
        for (Mob m : threats) {
            double d = this.distanceToSqr(m);
            if (d < best) {
                best = d;
                closest = m;
            }
        }
        this.getLookControl().setLookAt(closest, 30.0F, 30.0F);

        if (best <= 11.0D && defendCooldown <= 0) {
            defendCooldown = 28;
            this.entityData.set(DATA_ATTACK_ANIM_TICKS, 13);
            closest.hurt(this.damageSources().mobAttack(this), 5.0F);
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.PLAYER_ATTACK_STRONG, SoundSource.NEUTRAL, 0.8F, 1.1F);
        }

        // 被 2 名及以上敌人围攻时释放温和护盾震波
        if (threats.size() >= 2 && pulseCooldown <= 0 && best <= 9.0D) {
            pulseCooldown = 110;
            this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                    SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 1.2F, 0.85F);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ENCHANT, this.getX(), this.getY() + 1.2, this.getZ(),
                        20, 1.1, 0.5, 1.1, 0.15);
            }
            for (Mob t : threats) {
                if (this.distanceToSqr(t) <= 16.0D) {
                    Vec3 kb = t.position().subtract(this.position());
                    Vec3 flat = new Vec3(kb.x, 0, kb.z);
                    if (flat.lengthSqr() > 1e-4) flat = flat.normalize();
                    t.push(flat.x * 0.7D, 0.25D, flat.z * 0.7D);
                    t.hurtMarked = true;
                }
            }
        }
    }

    private void spawnWave(int wave, Player playerTarget) {
        if (!(this.level() instanceof ServerLevel sl)) {
            return;
        }
        this.level().playSound(null, this.getX(), this.getY(), this.getZ(),
                SoundEvents.RAID_HORN.get(), SoundSource.HOSTILE, 2.0F, wave == 3 ? 0.82F : 1.0F);

        if (wave == 1) {
            broadcastNearby(Component.literal("【第 1/3 波 · 压制先锋】两侧弩手、斧手与巫医已就位！")
                    .withStyle(ChatFormatting.YELLOW));
            spawnRaider(sl, EntityType.PILLAGER, 0.4, 13.5, playerTarget);
            spawnRaider(sl, EntityType.PILLAGER, -0.4, 13.5, this);
            spawnRaider(sl, EntityType.VINDICATOR, 1.2, 12.0, this);
            spawnRaider(sl, EntityType.VINDICATOR, -1.2, 12.0, playerTarget);
            spawnRaider(sl, EntityType.WITCH, 0.0, 15.0, playerTarget);
        } else if (wave == 2) {
            broadcastNearby(Component.literal("【第 2/3 波 · 立体围攻】唤魔者与劫掠兽率队来袭！优先打断唤魔者！")
                    .withStyle(ChatFormatting.GOLD));
            spawnRaider(sl, EntityType.EVOKER, 0.0, 15.5, playerTarget);
            spawnRaider(sl, EntityType.RAVAGER, 2.1, 13.0, this);
            spawnRaider(sl, EntityType.PILLAGER, 1.6, 14.5, playerTarget);
            spawnRaider(sl, EntityType.PILLAGER, -1.6, 14.5, this);
            spawnRaider(sl, EntityType.VINDICATOR, -2.2, 12.5, playerTarget);
        } else {
            broadcastNearby(Component.literal("【第 3/3 波 · 王旗总攻】灾厄之王亲临！提示：先击溃身边精锐（≥3名时王享有 75% 减伤）！")
                    .withStyle(ChatFormatting.RED));
            // 灾厄之王（指挥官）
            IllagerKingEntity king = ModEntities.ILLAGER_KING.get().create(sl);
            if (king != null) {
                BlockPos pos = findSafeSpawnPos(sl, 0.0, 13.0);
                king.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.random.nextFloat() * 360F, 0);
                king.finalizeSpawn(sl, sl.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
                king.setTrialOwnerUuid(this.getUUID());
                if (playerTarget != null && !playerTarget.isCreative()) {
                    king.setTarget(playerTarget);
                } else {
                    king.setTarget(this);
                }
                sl.addFreshEntity(king);
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING,
                        pos.getX() + 0.5, pos.getY() + 1.5, pos.getZ() + 0.5,
                        24, 0.5, 0.8, 0.5, 0.12);
            }
            // 协同护卫编队
            spawnRaider(sl, EntityType.PILLAGER, 0.8, 14.0, playerTarget);
            spawnRaider(sl, EntityType.PILLAGER, -0.8, 14.0, this);
            spawnRaider(sl, EntityType.VINDICATOR, 1.9, 12.5, this);
            spawnRaider(sl, EntityType.VINDICATOR, -1.9, 12.5, playerTarget);
            spawnRaider(sl, EntityType.EVOKER, 2.7, 15.5, playerTarget);
            spawnRaider(sl, EntityType.WITCH, -2.7, 15.0, playerTarget);
        }
    }

    private void spawnRaider(ServerLevel sl, EntityType<? extends Mob> type, double angleOffset, double radius, LivingEntity initialTarget) {
        Mob mob = type.create(sl);
        if (mob == null) return;
        BlockPos pos = findSafeSpawnPos(sl, angleOffset, radius);
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, this.random.nextFloat() * 360F, 0);
        mob.finalizeSpawn(sl, sl.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null, null);
        mob.setPersistenceRequired();
        mob.getPersistentData().putString(IllagerKingEntity.TAG_TRIAL_OWNER, this.getUUID().toString());
        if (mob instanceof Pillager) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
        } else if (mob instanceof Vindicator) {
            mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
        }
        if (initialTarget != null && initialTarget.isAlive() && !(initialTarget instanceof Player p && p.isCreative())) {
            mob.setTarget(initialTarget);
        } else {
            mob.setTarget(this);
        }
        sl.addFreshEntity(mob);
        sl.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                10, 0.35, 0.5, 0.35, 0.04);
    }

    private BlockPos findSafeSpawnPos(ServerLevel sl, double angleOffset, double radius) {
        double baseAngle = angleOffset + (this.random.nextDouble() - 0.5) * 0.25;
        double x = anchorPos.getX() + 0.5 + Math.cos(baseAngle) * radius;
        double z = anchorPos.getZ() + 0.5 + Math.sin(baseAngle) * radius;
        int y = sl.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(x), Mth.floor(z));
        // 若地形落差过大，回退到守望者附近高度
        if (Math.abs(y - anchorPos.getY()) > 8) {
            y = anchorPos.getY();
        }
        return new BlockPos(Mth.floor(x), y, Mth.floor(z));
    }

    private List<Mob> getTrackedAliveRaiders() {
        String myUuid = this.getUUID().toString();
        AABB area = new AABB(anchorPos).inflate(64.0D, 32.0D, 64.0D);
        return this.level().getEntitiesOfClass(Mob.class, area, m ->
                m.isAlive()
                        && !(m instanceof Vex)
                        && myUuid.equals(m.getPersistentData().getString(IllagerKingEntity.TAG_TRIAL_OWNER)));
    }

    private void discardNearbyVexes() {
        AABB area = new AABB(anchorPos).inflate(48.0D, 24.0D, 48.0D);
        for (Vex vex : this.level().getEntitiesOfClass(Vex.class, area, Entity::isAlive)) {
            vex.discard();
        }
    }

    private void cleanupRaidersOnFail() {
        String myUuid = this.getUUID().toString();
        AABB anchorArea = new AABB(hasAnchor ? anchorPos : this.blockPosition()).inflate(64.0D, 32.0D, 64.0D);
        AABB selfArea = this.getBoundingBox().inflate(64.0D, 32.0D, 64.0D);
        AABB searchArea = anchorArea.minmax(selfArea);

        List<Mob> toRemove = this.level().getEntitiesOfClass(Mob.class, searchArea, m -> {
            if (m == this || !m.isAlive()) return false;
            if (m instanceof IllagerKingEntity || m instanceof Vex) return true;
            String ownerTag = m.getPersistentData().getString(IllagerKingEntity.TAG_TRIAL_OWNER);
            return myUuid.equals(ownerTag) || !ownerTag.isEmpty();
        });

        ServerLevel sl = this.level() instanceof ServerLevel serverLevel ? serverLevel : null;
        for (Mob m : toRemove) {
            if (sl != null) {
                sl.sendParticles(ParticleTypes.POOF,
                        m.getX(), m.getY() + 1.0D, m.getZ(),
                        10, 0.35D, 0.5D, 0.35D, 0.04D);
            }
            m.discard();
        }
    }

    private void updateNearbyBarPlayers() {
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(
                ServerPlayer.class, new AABB(anchorPos).inflate(56.0D));
        for (ServerPlayer p : List.copyOf(this.protectBar.getPlayers())) {
            if (!nearby.contains(p)) {
                this.protectBar.removePlayer(p);
            }
        }
        for (ServerPlayer p : nearby) {
            this.protectBar.addPlayer(p);
        }
    }

    private void broadcastNearby(Component msg) {
        updateNearbyBarPlayers();
        for (ServerPlayer p : this.protectBar.getPlayers()) {
            p.sendSystemMessage(msg);
        }
    }

    @Override
    public void die(DamageSource source) {
        if (!this.level().isClientSide() && getTrialState() == STATE_ACTIVE) {
            broadcastNearby(Component.literal("【试炼终止】圣裔守望者已离场，本场袭击怪已清除。")
                    .withStyle(ChatFormatting.RED));
            cleanupRaidersOnFail();
        }
        this.protectBar.removeAllPlayers();
        super.die(source);
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!this.level().isClientSide()) {
            this.protectBar.removeAllPlayers();
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("TrialState", getTrialState());
        tag.putInt("CurrentWave", currentWave);
        tag.putInt("InterWaveTimer", interWaveTimer);
        tag.putBoolean("RewardClaimed", rewardClaimed);
        tag.putBoolean("HasAnchor", hasAnchor);
        tag.putInt("AnchorX", anchorPos.getX());
        tag.putInt("AnchorY", anchorPos.getY());
        tag.putInt("AnchorZ", anchorPos.getZ());
        tag.putBoolean("StoryNpc", isStoryNpc());
        tag.putBoolean("StoryDowned", isDowned());
        tag.putBoolean("StoryFollow", isFollowAlly());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setTrialState(tag.getInt("TrialState"));
        currentWave = tag.getInt("CurrentWave");
        interWaveTimer = tag.getInt("InterWaveTimer");
        rewardClaimed = tag.getBoolean("RewardClaimed");
        hasAnchor = tag.getBoolean("HasAnchor");
        if (hasAnchor) {
            anchorPos = new BlockPos(tag.getInt("AnchorX"), tag.getInt("AnchorY"), tag.getInt("AnchorZ"));
        }
        if (tag.contains("StoryNpc")) {
            setStoryNpc(tag.getBoolean("StoryNpc"));
        }
        if (tag.contains("StoryDowned")) {
            setDowned(tag.getBoolean("StoryDowned"));
        }
        if (tag.contains("StoryFollow")) {
            setFollowAlly(tag.getBoolean("StoryFollow"));
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "main", 3, state -> {
            if (isDowned()) {
                return state.setAndContinue(ANIM_DOWNED);
            }
            if (this.entityData.get(DATA_ATTACK_ANIM_TICKS) > 0) {
                return state.setAndContinue(ANIM_ATTACK);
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
