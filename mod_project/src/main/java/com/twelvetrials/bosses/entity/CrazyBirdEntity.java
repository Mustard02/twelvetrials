package com.twelvetrials.bosses.entity;

import com.twelvetrials.bosses.event.CrazyBirdStoryEvents;
import com.twelvetrials.bosses.registry.ModEntities;
import com.twelvetrials.bosses.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Vindicator;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 疯狂大鸟 (Crazy Bird) — 第三试炼自定义 Boss
 *
 * 五大核心技能：
 *  1. 生蛋召小鸟（STATE_EGG_LAY）：抛出 2~3 枚狂蛋，落地 10 秒孵化倒计时（玩家可提前敲碎）。
 *  2. 转身喷射（STATE_SPRAY_ATTACK）：180° 转身撅起尾羽，向玩家持续高压喷射排泄物弹丸，需横向走位躲避。
 *  3. 癫狂尖啸（STATE_MAD_SCREECH）：大叫对 12 格内玩家施加反胃 + 虚弱 + 缓慢（二阶段加失明）。
 *  4. 拍打翅膀（STATE_WING_FLAP）：3 连强风拍翅，吹飞近身玩家并偏转箭矢。
 *  5. 横冲直撞（STATE_RAMPAGE_CHARGE）：高速直冲（二阶段二连折返）；撞墙或被举盾格挡会触发 2 秒头晕硬直。
 */
public class CrazyBirdEntity extends Monster implements GeoEntity {
    public static final int STATE_IDLE = 0;
    public static final int STATE_EGG_LAY = 1;
    public static final int STATE_SPRAY_ATTACK = 2;
    public static final int STATE_MAD_SCREECH = 3;
    public static final int STATE_WING_FLAP = 4;
    public static final int STATE_RAMPAGE_CHARGE = 5;
    public static final int STATE_STUNNED = 6;
    public static final int STATE_WHIRLWIND_SPIN = 7;
    public static final int STATE_SKY_SLAM = 8;
    public static final int STATE_COURTSHIP = 9;
    public static final int STATE_COURTSHIP_GRAB = 10;
    public static final int STATE_PECK_HEAL = 11;
    public static final int STATE_DEFEATED = 12;
    public static final int STATE_CHOPPING_BLOCK = 13;

    public static final String TAG_STORY_VILLAGER = "twelvetrials_bird_story_villager";
    public static final String TAG_HOSTILE_VILLAGER = "twelvetrials_bird_hostile_villager";

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.crazy_bird.idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("animation.crazy_bird.walk");
    private static final RawAnimation ANIM_EGG_LAY = RawAnimation.begin().thenPlay("animation.crazy_bird.egg_lay");
    private static final RawAnimation ANIM_SPRAY = RawAnimation.begin().thenPlay("animation.crazy_bird.spray_attack");
    private static final RawAnimation ANIM_SCREECH = RawAnimation.begin().thenPlay("animation.crazy_bird.mad_screech");
    private static final RawAnimation ANIM_WING_FLAP = RawAnimation.begin().thenPlay("animation.crazy_bird.wing_flap");
    private static final RawAnimation ANIM_CHARGE = RawAnimation.begin().thenLoop("animation.crazy_bird.rampage_charge");
    private static final RawAnimation ANIM_STUNNED = RawAnimation.begin().thenLoop("animation.crazy_bird.stunned");
    private static final RawAnimation ANIM_WHIRLWIND = RawAnimation.begin().thenLoop("animation.crazy_bird.whirlwind_spin");
    private static final RawAnimation ANIM_SKY_SLAM = RawAnimation.begin().thenPlay("animation.crazy_bird.sky_slam");
    private static final RawAnimation ANIM_COURTSHIP = RawAnimation.begin().thenLoop("animation.crazy_bird.courtship_chase");
    private static final RawAnimation ANIM_COURTSHIP_GRAB = RawAnimation.begin().thenLoop("animation.crazy_bird.courtship_grab");
    private static final RawAnimation ANIM_PECK_HEAL = RawAnimation.begin().thenLoop("animation.crazy_bird.peck_heal");

    private static final EntityDataAccessor<Integer> DATA_ACTION_STATE =
            SynchedEntityData.defineId(CrazyBirdEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);

    private int actionTimer = 0;
    private int actionCooldown = 30;
    private int eggCooldown = 45;
    private int sprayCooldown = 65;
    private int screechCooldown = 110;
    private int wingCooldown = 70;
    private int chargeCooldown = 95;
    private int whirlwindCooldown = 50;
    private int skySlamCooldown = 75;
    private int courtshipCooldown = 40;
    private int peckHealCooldown = 100;
    private int ticksSinceMeleeHit = 0;

    private float sprayAimYaw = 0.0F;
    private Vec3 chargeDir = new Vec3(0, 0, 1);
    private int chargeRemainingChains = 0;
    private final Set<UUID> chargeHitIds = new HashSet<>();
    private final Map<UUID, Integer> spinHitCooldowns = new HashMap<>();
    private Vec3 skyTargetPos = Vec3.ZERO;
    private boolean skySlamImpacted = false;
    private UUID courtshipTargetUuid = null;
    private boolean courtshipLaunched = false;
    private boolean phase2Announced = false;

    // 剧情状态机：对峙独白 -> 濒死忏悔 -> 案板求救 -> 双结局（救下变友军 / 交给村民）
    private int introDialogueTick = -1;
    private boolean storyResolved = false;
    private boolean allyMode = false;
    private int allyVictoryDelay = -1;
    private final List<UUID> storyVillagerUuids = new ArrayList<>();

    public CrazyBirdEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 90;
        this.setMaxUpStep(1.25F);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 360.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.34)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75)
                .add(Attributes.FOLLOW_RANGE, 48.0);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ACTION_STATE, STATE_IDLE);
    }

    public int getActionState() {
        return this.entityData.get(DATA_ACTION_STATE);
    }

    public void setActionState(int state) {
        this.entityData.set(DATA_ACTION_STATE, state);
    }

    public boolean isPhase2() {
        return this.getHealth() <= this.getMaxHealth() * 0.5F;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 24.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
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
    public void setCustomName(Component name) {
        super.setCustomName(name);
        this.bossEvent.setName(this.getDisplayName());
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false; // 大鸟拍翼免疫摔伤
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        // 友军模式不受玩家误伤
        if (this.allyMode && source.getEntity() instanceof Player) {
            return false;
        }
        // 濒死忏悔 / 案板求救演出期间无敌（防止被误杀跳过抉择）
        int st = this.getActionState();
        if (st == STATE_DEFEATED || st == STATE_CHOPPING_BLOCK) {
            return false;
        }
        // 头晕硬直窗口承受 1.25 倍伤害
        if (st == STATE_STUNNED) {
            amount *= 1.25F;
        }
        // 拦截首次致命伤害，进入「大鸟的忏悔 -> 案板求救」双结局剧情！
        if (!this.level().isClientSide && !this.storyResolved && !this.allyMode && this.getHealth() - amount <= 1.0F) {
            this.setHealth(1.0F);
            enterDefeatedConfession();
            return true;
        }
        boolean hit = super.hurt(source, amount);
        if (hit && !this.level().isClientSide && !source.isIndirect() && source.getEntity() instanceof LivingEntity) {
            // 受到直接近战伤害：重置未受近战计时，并立刻打断「小鸡啄米」回血！
            this.ticksSinceMeleeHit = 0;
            if (this.getActionState() == STATE_PECK_HEAL) {
                this.setActionState(STATE_IDLE);
                this.actionTimer = 0;
                this.actionCooldown = 25;
                this.peckHealCooldown = 180;
                this.playSound(SoundEvents.CHICKEN_HURT, 1.6F, 1.4F);
                broadcastSkillShout("咳咳咳！呛着了！！！", "呸呸呸！连俺缅怀青春吃口土的功夫都不给吗？！好不容易咽下去的野果全呛出来了！（回血已被近战打断！）", ChatFormatting.RED);
            }
        }
        return hit;
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!this.level().isClientSide && hand == InteractionHand.MAIN_HAND && this.getActionState() == STATE_CHOPPING_BLOCK) {
            triggerEnding2Villagers();
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    @Override
    public void die(DamageSource source) {
        this.setNoGravity(false);
        super.die(source);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (this.allyMode) return; // 结局一已在致谢离去时赠予宝物
        this.spawnAtLocation(ModItems.CRAZY_BIRD_FEATHER.get());
        this.spawnAtLocation(new ItemStack(Items.FEATHER, 12 + this.random.nextInt(9)));
        this.spawnAtLocation(new ItemStack(Items.EGG, 4 + this.random.nextInt(5)));
        this.spawnAtLocation(new ItemStack(Items.GOLD_NUGGET, 6 + this.random.nextInt(7)));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        this.bossEvent.setProgress(this.getHealth() / this.getMaxHealth());

        if (isPhase2() && !phase2Announced) {
            phase2Announced = true;
            this.bossEvent.setColor(BossEvent.BossBarColor.RED);
            this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.4F, 1.55F);
            broadcastSkillShout("皇冠觉醒·彻底发疯模式！！！", "沾血的石子！散落的飞羽！连她最嫌弃俺戴歪的破皇冠都在发抖——既然纯爱感动不了你们，就见识一下失恋大鸟的终极发疯吧！！（全技能加速、冲锋二连折返）", ChatFormatting.RED);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, this.getX(), this.getY() + 3.2, this.getZ(), 18, 1.2, 0.8, 1.2, 0.05);
            }
        }

        if (actionCooldown > 0) actionCooldown--;
        if (eggCooldown > 0) eggCooldown--;
        if (sprayCooldown > 0) sprayCooldown--;
        if (screechCooldown > 0) screechCooldown--;
        if (wingCooldown > 0) wingCooldown--;
        if (chargeCooldown > 0) chargeCooldown--;
        if (whirlwindCooldown > 0) whirlwindCooldown--;
        if (skySlamCooldown > 0) skySlamCooldown--;
        if (courtshipCooldown > 0) courtshipCooldown--;
        if (peckHealCooldown > 0) peckHealCooldown--;

        int state = this.getActionState();
        LivingEntity target = this.getTarget();

        if (target != null && target.isAlive() && state != STATE_PECK_HEAL && !this.allyMode) {
            ticksSinceMeleeHit++;
        }

        // 首次与玩家交战：自动播放「与大鸟对峙」背景独白
        if (!this.allyMode && !this.storyResolved && target instanceof Player) {
            if (this.introDialogueTick < 0) {
                this.introDialogueTick = 0;
            }
        }
        if (this.introDialogueTick >= 0 && this.introDialogueTick <= 95) {
            tickIntroDialogue();
            this.introDialogueTick++;
        }

        // 结局一友军模式：只追杀暴怒村民，绝不攻击玩家；清光后致谢赠宝并飞天离去
        if (this.allyMode) {
            if (target instanceof Player) {
                this.setTarget(null);
                target = null;
            }
            List<Vindicator> hostiles = this.level().getEntitiesOfClass(Vindicator.class, this.getBoundingBox().inflate(48.0),
                    v -> v.isAlive() && v.getTags().contains(TAG_HOSTILE_VILLAGER));
            if (hostiles.isEmpty()) {
                if (this.allyVictoryDelay < 0) {
                    this.allyVictoryDelay = 45;
                    this.setActionState(STATE_IDLE);
                    this.getNavigation().stop();
                    broadcastStoryLine("[疯狂大鸟] ", "终于结束了……谢谢你，我的朋友。", ChatFormatting.GOLD, ChatFormatting.YELLOW);
                    broadcastStoryLine("[疯狂大鸟] ", "这枚「回旋舞的遗羽」是我珍藏的秘宝，带着它去继续你的试炼吧！", ChatFormatting.GOLD, ChatFormatting.AQUA);
                    grantNearbyAdvancement("crazy_bird/ending1_rescue");
                    recordNearbyEnding(1);
                    this.spawnAtLocation(ModItems.CRAZY_BIRD_FEATHER.get());
                    this.spawnAtLocation(ModItems.BIRD_BLESSING_CHARM.get());
                    this.playSound(SoundEvents.PLAYER_LEVELUP, 1.3F, 1.2F);
                } else {
                    this.allyVictoryDelay--;
                    if (this.allyVictoryDelay == 15) {
                        this.setDeltaMovement(0, 1.4, 0);
                        this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.5F, 1.35F);
                        if (this.level() instanceof ServerLevel sl) {
                            sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.0, this.getZ(), 24, 1.2, 1.0, 1.2, 0.1);
                        }
                    } else if (this.allyVictoryDelay <= 0) {
                        this.discard();
                    }
                }
                return;
            } else if (target == null || !target.isAlive() || !target.getTags().contains(TAG_HOSTILE_VILLAGER)) {
                this.setTarget(hostiles.get(0));
                target = hostiles.get(0);
            }
        }

        if (state != STATE_IDLE) {
            tickCurrentAction(state, target);
            return;
        }

        if (target == null || !target.isAlive()) {
            return;
        }

        double dist = this.distanceTo(target);
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // 平时大步逼近目标
        if (dist > 4.5) {
            double moveSpeed = isPhase2() ? 1.18 : 1.0;
            this.getNavigation().moveTo(target, moveSpeed);
        } else {
            this.getNavigation().stop();
        }

        if (actionCooldown <= 0) {
            chooseNextSkill(target, dist);
        }
    }

    private void chooseNextSkill(LivingEntity target, double dist) {
        // 长时间（12 秒）未受到近战伤害且血量不满：触发「小鸡啄米」原地干饭回血！
        if (ticksSinceMeleeHit >= 240 && peckHealCooldown <= 0 && this.getHealth() < this.getMaxHealth() * 0.95F) {
            startPeckHeal();
            return;
        }
        // 收集当前全部满足距离与冷却的可用技能，随机轮换，避免后排技能（如下蛋）被永远饿死！
        List<Integer> candidates = new ArrayList<>();

        if (eggCooldown <= 0) {
            int existing = this.level().getEntitiesOfClass(CrazyEggEntity.class, this.getBoundingBox().inflate(28.0)).size()
                    + this.level().getEntitiesOfClass(CrazyChickEntity.class, this.getBoundingBox().inflate(28.0)).size();
            if (existing < 5) {
                candidates.add(STATE_EGG_LAY);
                candidates.add(STATE_EGG_LAY); // 适当提高生蛋权重，保证战斗中稳定下蛋
            }
        }
        if (dist <= 10.5 && whirlwindCooldown <= 0) {
            candidates.add(STATE_WHIRLWIND_SPIN);
        }
        if (dist >= 4.0 && dist <= 26.0 && skySlamCooldown <= 0) {
            candidates.add(STATE_SKY_SLAM);
        }
        if (dist <= 6.0 && wingCooldown <= 0) {
            candidates.add(STATE_WING_FLAP);
        }
        if (dist <= 11.0 && screechCooldown <= 0) {
            candidates.add(STATE_MAD_SCREECH);
        }
        if (dist >= 5.0 && dist <= 22.0 && sprayCooldown <= 0) {
            candidates.add(STATE_SPRAY_ATTACK);
        }
        if (dist >= 5.5 && dist <= 24.0 && chargeCooldown <= 0) {
            candidates.add(STATE_RAMPAGE_CHARGE);
        }
        if (!this.allyMode && courtshipCooldown <= 0 && !this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0),
                p -> p.isAlive() && !p.isSpectator()).isEmpty()) {
            candidates.add(STATE_COURTSHIP);
            candidates.add(STATE_COURTSHIP); // 提高求偶权重便于体验
        }

        if (!candidates.isEmpty()) {
            int chosen = candidates.get(this.random.nextInt(candidates.size()));
            switch (chosen) {
                case STATE_EGG_LAY -> {
                    startAction(STATE_EGG_LAY, 32);
                    eggCooldown = isPhase2() ? 150 : 190;
                    broadcastSkillShout("硬核父爱·借蛋连发！", "虽然俺是公鸟生不了蛋，但这都是从山里好兄弟窝里连夜借来寄托父爱的蛋！！快替俺孵出来把他们啄成筛子！（10秒内不敲碎狂蛋将孵出狂躁小鸟）", ChatFormatting.YELLOW);
                }
                case STATE_WHIRLWIND_SPIN -> startWhirlwindSpin();
                case STATE_SKY_SLAM -> startSkySlam(target);
                case STATE_WING_FLAP -> {
                    startAction(STATE_WING_FLAP, 32);
                    wingCooldown = isPhase2() ? 85 : 115;
                    broadcastSkillShout("双翼风暴·神鸡三连扇！", "这双翅膀曾经每天只为她遮风挡雨、梳理翎羽！如今竟沦落到给你们这群弹弓恶徒扇巴掌！（3连狂风吹飞并反弹箭矢）", ChatFormatting.AQUA);
                }
                case STATE_MAD_SCREECH -> {
                    startAction(STATE_MAD_SCREECH, 36);
                    screechCooldown = isPhase2() ? 140 : 185;
                    broadcastSkillShout("灵魂破音·咕咕灭世大尖啸！", "我苦练了三年的求爱高音，她连副歌都没听完就被炖了——现在轮到你们听完这首绝世情歌了！！嘎啊啊！！（12格内反胃+虚弱+缓慢）", ChatFormatting.LIGHT_PURPLE);
                }
                case STATE_SPRAY_ATTACK -> startSprayAttack(target);
                case STATE_RAMPAGE_CHARGE -> startRampageCharge(target, isPhase2() ? 1 : 0);
                case STATE_COURTSHIP -> startCourtship();
            }
            return;
        }

        // 近战基础啄击兜底
        if (dist <= 4.2) {
            this.doHurtTarget(target);
            this.playSound(SoundEvents.CHICKEN_HURT, 1.2F, 0.7F);
            actionCooldown = 22;
        }
    }

    private void startAction(int state, int duration) {
        this.setActionState(state);
        this.actionTimer = duration;
        this.getNavigation().stop();
    }

    private void startSprayAttack(LivingEntity target) {
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        this.sprayAimYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        this.setYRot(this.sprayAimYaw);
        this.yBodyRot = this.sprayAimYaw;
        this.yHeadRot = this.sprayAimYaw;
        startAction(STATE_SPRAY_ATTACK, 60);
        this.sprayCooldown = isPhase2() ? 110 : 145;
        this.playSound(SoundEvents.CHICKEN_AMBIENT, 1.6F, 0.55F);
        broadcastSkillShout("背身奥义·黄金泄洪喷射！", "你们把她炖进大锅的时候可曾想过今天？！接好这泡蕴含本王毕生思念与悲痛的尊严之礼吧！（180°转身喷射，横向疾跑躲避）", ChatFormatting.WHITE);
    }

    private void startRampageCharge(LivingEntity target, int extraChains) {
        Vec3 diff = target.position().subtract(this.position());
        Vec3 horiz = new Vec3(diff.x, 0, diff.z);
        this.chargeDir = horiz.lengthSqr() > 1e-4 ? horiz.normalize() : this.getLookAngle().multiply(1, 0, 1).normalize();
        this.chargeRemainingChains = extraChains;
        this.chargeHitIds.clear();
        startAction(STATE_RAMPAGE_CHARGE, 52); // 20 tick 刨地蓄力 + 32 tick 冲锋
        this.chargeCooldown = isPhase2() ? 120 : 160;
        this.playSound(SoundEvents.RAVAGER_ROAR, 1.1F, 1.45F);
        broadcastSkillShout("无脑直线·癫狂泥头鸟冲锋！", "昔日俺优雅地掠过山巅，如今心碎得连刹车都找不着了！锅碗瓢盆和你们全都给俺撞碎吧！！（撞墙或举盾可撞晕2秒）", ChatFormatting.RED);
    }

    private void enterStunned() {
        this.chargeRemainingChains = 0;
        this.setNoGravity(false);
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        startAction(STATE_STUNNED, 40); // 2.0 秒晕眩硬直
        this.playSound(SoundEvents.ANVIL_LAND, 0.9F, 1.35F);
        this.playSound(SoundEvents.CHICKEN_HURT, 1.6F, 0.65F);
        broadcastSkillShout("咕……咕咕晕了……", "哎哟俺的皇冠……刚才好像看见鸟妹在星星里冲俺翻白眼了……（2秒硬直，承伤+25%）", ChatFormatting.YELLOW);
    }

    private void startWhirlwindSpin() {
        this.spinHitCooldowns.clear();
        startAction(STATE_WHIRLWIND_SPIN, 56); // 2.8 秒高速旋转
        this.whirlwindCooldown = isPhase2() ? 85 : 120;
        this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.5F, 1.55F);
        this.playSound(SoundEvents.CHICKEN_AMBIENT, 1.6F, 1.5F);
        broadcastSkillShout("大鸟转转转·无敌咕咕大风车！", "快看啊！这是我为她独创的「轻灵回旋舞」！哪怕心已碎成渣、转得像个抽风大电扇，我也绝不停止起舞！！（高速旋转碰触击飞）", ChatFormatting.GREEN);
    }

    private void startSkySlam(LivingEntity target) {
        this.skyTargetPos = findDensestPlayerCluster(target);
        this.skySlamImpacted = false;
        startAction(STATE_SKY_SLAM, 88); // 4.4 秒：起跳 -> 空中拍翼锁定 -> 空中蓄力停顿1秒 -> 猛然砸地
        this.skySlamCooldown = isPhase2() ? 110 : 150;
        this.playSound(SoundEvents.CHICKEN_AMBIENT, 1.5F, 1.3F);
        broadcastSkillShout("飞天入地·升龙霸鸡泰山压顶！", "我要飞到最高处看看她在不在云端……很好，云上没人，那我就带着一身情伤精准砸在你们脑门上！！（空中停顿1秒锁死落点，快躲预警圈！）", ChatFormatting.GOLD);
    }

    private void startCourtship() {
        List<ServerPlayer> players = this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(24.0),
                p -> p.isAlive() && !p.isSpectator());
        if (players.isEmpty()) return;
        ServerPlayer chosen = players.get(this.random.nextInt(players.size()));
        this.courtshipTargetUuid = chosen.getUUID();
        this.courtshipLaunched = false;
        startAction(STATE_COURTSHIP, 90); // 4.5 秒求偶追击，玩家需不停奔跑躲避！
        this.courtshipCooldown = isPhase2() ? 130 : 175;
        this.playSound(SoundEvents.CHICKEN_AMBIENT, 1.7F, 1.35F);
        broadcastSkillShout(
                "致命求偶·本王看上你了，" + chosen.getName().getString() + "！！！",
                "等一下！" + chosen.getName().getString() + "，你这方块脑壳从背影看怎么那么像俺的鸟妹？！别跑，快接受本王深情款款的疯狂鞠躬！！（快持续奔跑躲避！）",
                ChatFormatting.LIGHT_PURPLE
        );
    }

    private void startPeckHeal() {
        startAction(STATE_PECK_HEAL, 100); // 最多持续 5 秒回血，受到近战攻击立刻打断！
        this.peckHealCooldown = 200;
        this.ticksSinceMeleeHit = 0;
        this.playSound(SoundEvents.CHICKEN_AMBIENT, 1.5F, 1.15F);
        broadcastSkillShout(
                "小鸡啄米·干饭回血大法！",
                "既然没人拿剑追俺，就容俺蹲地啄两口土回忆一下当年啄野果喝露水的青春吧……真香……（持续回血，快冲上前近战打断！）",
                ChatFormatting.GREEN
        );
    }

    private ServerPlayer findCourtshipTarget() {
        if (this.courtshipTargetUuid == null || !(this.level() instanceof ServerLevel sl)) return null;
        Entity e = sl.getEntity(this.courtshipTargetUuid);
        return (e instanceof ServerPlayer sp && sp.isAlive() && !sp.isSpectator()) ? sp : null;
    }

    private void broadcastSkillShout(String skillTitle, String effectLine, ChatFormatting color) {
        if (this.level().isClientSide) return;
        Component msg = Component.literal("[疯狂大鸟] ").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                .append(Component.literal("「" + skillTitle + "」").withStyle(color, ChatFormatting.BOLD))
                .append(Component.literal(" —— " + effectLine).withStyle(ChatFormatting.GRAY));
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(48.0));
        for (ServerPlayer player : nearby) {
            player.sendSystemMessage(msg);
        }
    }

    private void broadcastStoryLine(String speaker, String text, ChatFormatting speakerColor, ChatFormatting textColor) {
        if (this.level().isClientSide) return;
        Component msg = Component.literal(speaker).withStyle(speakerColor, ChatFormatting.BOLD)
                .append(Component.literal(text).withStyle(textColor));
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(56.0));
        for (ServerPlayer player : nearby) {
            player.sendSystemMessage(msg);
        }
    }

    private void grantNearbyAdvancement(String path) {
        if (this.level().isClientSide) return;
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(56.0));
        for (ServerPlayer player : nearby) {
            CrazyBirdStoryEvents.grantAdvancement(player, "crazy_bird/root");
            CrazyBirdStoryEvents.grantAdvancement(player, path);
        }
    }

    private void advanceNearbyStage(int stage) {
        if (this.level().isClientSide) return;
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(56.0));
        for (ServerPlayer player : nearby) {
            CrazyBirdStoryEvents.advanceBirdStage(player, stage);
        }
    }

    private void recordNearbyEnding(int ending) {
        if (this.level().isClientSide) return;
        List<ServerPlayer> nearby = this.level().getEntitiesOfClass(ServerPlayer.class, this.getBoundingBox().inflate(56.0));
        for (ServerPlayer player : nearby) {
            CrazyBirdStoryEvents.recordBirdEnding(player, ending);
        }
    }

    private void tickIntroDialogue() {
        if (this.introDialogueTick == 1) {
            grantNearbyAdvancement("crazy_bird/step3_confront");
            advanceNearbyStage(3);
            broadcastStoryLine("[你] ", "「停下！村里锅里的排泄物、被毁的庄稼和被拆散的鸡圈，全都是你干的吧？！」", ChatFormatting.AQUA, ChatFormatting.WHITE);
        } else if (this.introDialogueTick == 45) {
            broadcastStoryLine("[疯狂大鸟] ", "「嘎啊啊啊——！！你们两脚兽还有脸问我？！那天我在林中只找到沾血的石子和她的一根飞羽……」", ChatFormatting.GOLD, ChatFormatting.RED);
        } else if (this.introDialogueTick == 90) {
            broadcastStoryLine("[疯狂大鸟] ", "「村民用弹弓打伤了她，把她带回村子当了晚饭！曾经为她跳的轻灵回旋舞，现在只为绝望与复仇而转！！」", ChatFormatting.GOLD, ChatFormatting.YELLOW);
        }
    }

    private void enterDefeatedConfession() {
        this.setNoGravity(false);
        this.setTarget(null);
        this.getNavigation().stop();
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        this.bossEvent.setColor(BossEvent.BossBarColor.PURPLE);
        this.bossEvent.setName(Component.literal("垂死的疯狂大鸟"));
        this.bossEvent.setProgress(0.02F);
        grantNearbyAdvancement("crazy_bird/step4_confession");
        advanceNearbyStage(4);
        startAction(STATE_DEFEATED, 110); // 5.5 秒忏悔演出
        this.playSound(SoundEvents.CHICKEN_DEATH, 1.5F, 0.55F);
    }

    private void enterChoppingBlockScene() {
        startAction(STATE_CHOPPING_BLOCK, 460); // 23 秒抉择窗口
        grantNearbyAdvancement("crazy_bird/step5_chopping_block");
        advanceNearbyStage(5);
        this.storyVillagerUuids.clear();
        if (this.level() instanceof ServerLevel sl) {
            for (int i = 0; i < 4; i++) {
                double a = (i / 4.0) * Math.PI * 2.0 + 0.4;
                Villager v = EntityType.VILLAGER.create(sl);
                if (v != null) {
                    v.setVillagerData(v.getVillagerData().setProfession(VillagerProfession.BUTCHER));
                    v.setCustomName(Component.literal("围观的村民"));
                    v.setCustomNameVisible(true);
                    v.addTag(TAG_STORY_VILLAGER);
                    v.moveTo(this.getX() + Math.cos(a) * 3.2, this.getY() + 0.2, this.getZ() + Math.sin(a) * 3.2,
                            (float) (Math.toDegrees(Math.atan2(-Math.sin(a), -Math.cos(a))) - 90.0), 0.0F);
                    sl.addFreshEntity(v);
                    this.storyVillagerUuids.add(v.getUUID());
                }
            }
        }
        broadcastStoryLine("[村民] ", "「太好了！这只捣乱的疯鸟终于倒下了！快，搬上案板，今晚全村大快朵颐烤大鸟！」", ChatFormatting.GREEN, ChatFormatting.WHITE);
    }

    private void triggerEnding1Rescue() {
        this.storyResolved = true;
        this.allyMode = true;
        this.setHealth(this.getMaxHealth());
        this.setActionState(STATE_IDLE);
        this.actionTimer = 0;
        this.actionCooldown = 10;
        this.bossEvent.setColor(BossEvent.BossBarColor.GREEN);
        this.bossEvent.setName(Component.literal("友军 · 疯狂大鸟"));
        this.bossEvent.setProgress(1.0F);

        if (this.level() instanceof ServerLevel sl) {
            // 将围观村民全部转化为敌对「暴怒的村民」并额外补 1 名，与玩家和大鸟开战！
            List<Vec3> spawnPoints = new ArrayList<>();
            for (UUID id : this.storyVillagerUuids) {
                Entity e = sl.getEntity(id);
                if (e != null) {
                    spawnPoints.add(e.position());
                    e.discard();
                }
            }
            this.storyVillagerUuids.clear();
            while (spawnPoints.size() < 5) {
                double a = this.random.nextDouble() * Math.PI * 2.0;
                spawnPoints.add(this.position().add(Math.cos(a) * 4.0, 0.2, Math.sin(a) * 4.0));
            }
            for (Vec3 pos : spawnPoints) {
                Vindicator angry = EntityType.VINDICATOR.create(sl);
                if (angry != null) {
                    angry.setCustomName(Component.literal("暴怒的村民"));
                    angry.setCustomNameVisible(true);
                    angry.addTag(TAG_HOSTILE_VILLAGER);
                    angry.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
                    angry.moveTo(pos.x, pos.y, pos.z, this.random.nextFloat() * 360.0F, 0.0F);
                    sl.addFreshEntity(angry);
                }
            }
            sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.5, this.getZ(), 20, 1.2, 0.8, 1.2, 0.1);
        }
        this.playSound(SoundEvents.RAVAGER_ROAR, 1.2F, 1.3F);
        broadcastStoryLine("[暴怒的村民] ", "「你竟然帮这只疯鸟？！连你一起砍了！！」", ChatFormatting.RED, ChatFormatting.WHITE);
        broadcastStoryLine("[疯狂大鸟] ", "「你真的救了我……！！谢谢你！这些吃掉她的混蛋，看本王和你一起把他们全收拾了！！」", ChatFormatting.GOLD, ChatFormatting.GREEN);
    }

    private void triggerEnding2Villagers() {
        this.storyResolved = true;
        this.allyMode = false;
        if (this.level() instanceof ServerLevel sl) {
            for (UUID id : this.storyVillagerUuids) {
                Entity e = sl.getEntity(id);
                if (e != null) {
                    e.discard();
                }
            }
            this.storyVillagerUuids.clear();
        }
        broadcastStoryLine("[村民] ", "「哈哈哈！多谢勇士除害！今晚全村烤大鸟，这份丰盛谢礼请务必收下！」", ChatFormatting.GREEN, ChatFormatting.YELLOW);
        grantNearbyAdvancement("crazy_bird/ending2_feast");
        recordNearbyEnding(2);
        this.spawnAtLocation(ModItems.VILLAGER_FEAST_BUNDLE.get());
        this.spawnAtLocation(new ItemStack(Items.COOKED_CHICKEN, 16));
        this.spawnAtLocation(new ItemStack(Items.EMERALD, 8));
        this.playSound(SoundEvents.VILLAGER_CELEBRATE, 1.5F, 1.0F);
        this.kill();
    }

    private Vec3 findDensestPlayerCluster(LivingEntity fallbackTarget) {
        List<Player> players = this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(32.0),
                p -> p.isAlive() && !p.isSpectator());
        if (players.isEmpty()) {
            return fallbackTarget != null ? fallbackTarget.position() : this.position();
        }
        if (players.size() == 1) {
            return players.get(0).position();
        }
        int bestCount = -1;
        Vec3 bestCenter = players.get(0).position();
        for (Player anchor : players) {
            int count = 0;
            double sx = 0, sy = 0, sz = 0;
            for (Player other : players) {
                if (anchor.distanceToSqr(other) <= 64.0) { // 8 格半径内算聚集
                    count++;
                    sx += other.getX();
                    sy += other.getY();
                    sz += other.getZ();
                }
            }
            if (count > bestCount) {
                bestCount = count;
                bestCenter = new Vec3(sx / count, sy / count, sz / count);
            }
        }
        return bestCenter;
    }

    private void tickCurrentAction(int state, LivingEntity target) {
        actionTimer--;
        ServerLevel sl = (this.level() instanceof ServerLevel s) ? s : null;

        switch (state) {
            case STATE_EGG_LAY -> {
                int elapsed = 32 - actionTimer;
                if (elapsed == 12 || elapsed == 22 || (isPhase2() && elapsed == 28)) {
                    layCrazyEgg();
                }
            }
            case STATE_SPRAY_ATTACK -> {
                int elapsed = 60 - actionTimer;
                // 缓慢角速度追踪玩家，迫使玩家持续横向移动躲避
                if (target != null && elapsed >= 10 && elapsed <= 50) {
                    float desiredYaw = (float) (Mth.atan2(target.getZ() - this.getZ(), target.getX() - this.getX()) * (180.0 / Math.PI)) - 90.0F;
                    float delta = Mth.wrapDegrees(desiredYaw - this.sprayAimYaw);
                    float maxTurn = isPhase2() ? 2.6F : 2.0F; // 缓慢追踪，横向疾跑可稳定躲开
                    this.sprayAimYaw += Mth.clamp(delta, -maxTurn, maxTurn);
                }
                this.setYRot(this.sprayAimYaw);
                this.yBodyRot = this.sprayAimYaw;
                this.yHeadRot = this.sprayAimYaw;

                // 0~15 tick: 180°转身撅尾蓄力预警
                if (elapsed < 15) {
                    if (elapsed == 6) {
                        this.playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1.4F, 0.6F);
                    }
                    if (sl != null && elapsed % 3 == 0) {
                        Vec3 aim = Vec3.directionFromRotation(0.0F, this.sprayAimYaw);
                        sl.sendParticles(ParticleTypes.CLOUD,
                                this.getX() + aim.x * 1.1, this.getY() + 1.5, this.getZ() + aim.z * 1.1,
                                4, 0.25, 0.2, 0.25, 0.03);
                    }
                } else if (elapsed <= 51 && elapsed % 3 == 0) {
                    // 高压喷射白色排泄物弹丸（向目标方向喷射；模型 root 已旋转 180° 所以视觉上是尾部对准玩家！）
                    fireDroppings(target);
                }
            }
            case STATE_MAD_SCREECH -> {
                int elapsed = 36 - actionTimer;
                if (target != null && elapsed < 18) {
                    this.getLookControl().setLookAt(target, 40.0F, 40.0F);
                }
                if (elapsed == 18) {
                    performMadScreech();
                }
            }
            case STATE_WING_FLAP -> {
                int elapsed = 32 - actionTimer;
                if (target != null) {
                    this.getLookControl().setLookAt(target, 35.0F, 35.0F);
                }
                if (elapsed == 10 || elapsed == 19 || elapsed == 27) {
                    performWingGust();
                }
            }
            case STATE_RAMPAGE_CHARGE -> {
                int elapsed = 52 - actionTimer;
                if (elapsed < 20) {
                    // 蓄力刨地，前 14 tick 轻微修正方向
                    if (target != null && elapsed < 14) {
                        Vec3 diff = target.position().subtract(this.position());
                        Vec3 horiz = new Vec3(diff.x, 0, diff.z);
                        if (horiz.lengthSqr() > 1e-4) this.chargeDir = horiz.normalize();
                    }
                    float yaw = (float) (Mth.atan2(chargeDir.z, chargeDir.x) * (180.0 / Math.PI)) - 90.0F;
                    this.setYRot(yaw);
                    this.yBodyRot = yaw;
                    this.yHeadRot = yaw;
                    if (sl != null && elapsed % 4 == 0) {
                        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2, this.getZ(), 6, 0.6, 0.1, 0.6, 0.04);
                        this.playSound(SoundEvents.GRASS_STEP, 1.2F, 0.7F);
                    }
                } else {
                    // 高速直冲！
                    double spd = isPhase2() ? 1.15 : 0.95;
                    this.setDeltaMovement(chargeDir.x * spd, this.getDeltaMovement().y, chargeDir.z * spd);
                    float yaw = (float) (Mth.atan2(chargeDir.z, chargeDir.x) * (180.0 / Math.PI)) - 90.0F;
                    this.setYRot(yaw);
                    this.yBodyRot = yaw;
                    this.yHeadRot = yaw;

                    if (sl != null && elapsed % 2 == 0) {
                        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.3, this.getZ(), 3, 0.4, 0.2, 0.4, 0.02);
                    }

                    // 撞墙触发 2 秒晕眩！
                    if (this.horizontalCollision && elapsed > 23) {
                        enterStunned();
                        return;
                    }

                    // 冲撞命中判定
                    AABB hitBox = this.getBoundingBox().inflate(0.7, 0.2, 0.7);
                    List<LivingEntity> victims = this.level().getEntitiesOfClass(LivingEntity.class, hitBox,
                            e -> e != this && !(e instanceof CrazyChickEntity) && !(e instanceof CrazyEggEntity)
                                    && (!this.allyMode || !(e instanceof Player))
                                    && !chargeHitIds.contains(e.getUUID()));
                    for (LivingEntity v : victims) {
                        chargeHitIds.add(v.getUUID());
                        if (v instanceof Player player && player.isBlocking()) {
                            // 玩家举盾精准格挡：格挡伤害并让大鸟晕眩 2 秒！
                            player.getUseItem().hurtAndBreak(8, player, p -> p.broadcastBreakEvent(p.getUsedItemHand()));
                            this.playSound(SoundEvents.SHIELD_BLOCK, 1.4F, 0.85F);
                            enterStunned();
                            return;
                        }
                        v.hurt(this.damageSources().mobAttack(this), 14.0F);
                        v.push(chargeDir.x * 1.4, 0.55, chargeDir.z * 1.4);
                        v.hurtMarked = true;
                    }
                }
            }
            case STATE_STUNNED -> {
                if (sl != null && actionTimer % 4 == 0) {
                    double angle = (actionTimer * 0.55);
                    sl.sendParticles(ParticleTypes.CRIT,
                            this.getX() + Math.cos(angle) * 0.9,
                            this.getY() + 3.9,
                            this.getZ() + Math.sin(angle) * 0.9,
                            2, 0.05, 0.05, 0.05, 0.01);
                }
            }
            case STATE_WHIRLWIND_SPIN -> {
                int elapsed = 56 - actionTimer;
                // 朝目标方向高速陀螺追击（移速适中，玩家疾跑可拉扯躲避）
                if (target != null && target.isAlive()) {
                    Vec3 diff = target.position().subtract(this.position());
                    Vec3 horiz = new Vec3(diff.x, 0, diff.z);
                    if (horiz.lengthSqr() > 0.25) {
                        Vec3 dir = horiz.normalize();
                        double spinSpeed = isPhase2() ? 0.33 : 0.26;
                        this.setDeltaMovement(dir.x * spinSpeed, this.getDeltaMovement().y, dir.z * spinSpeed);
                    }
                }
                if (elapsed % 6 == 0) {
                    this.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.3F, 1.25F);
                    this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 0.9F, 1.7F);
                }
                if (sl != null && elapsed % 2 == 0) {
                    for (int i = 0; i < 6; i++) {
                        double a = (elapsed * 0.9) + (i * Math.PI / 3.0);
                        sl.sendParticles(ParticleTypes.CLOUD,
                                this.getX() + Math.cos(a) * 2.4,
                                this.getY() + 1.0 + (i % 3) * 0.55,
                                this.getZ() + Math.sin(a) * 2.4,
                                1, 0.08, 0.05, 0.08, 0.04);
                    }
                    sl.sendParticles(
                            new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)),
                            this.getX(), this.getY() + 1.8, this.getZ(),
                            4, 1.8, 0.7, 1.8, 0.16
                    );
                }
                // 旋转碰撞击飞（每 10 tick 可再次命中同一目标）
                spinHitCooldowns.replaceAll((id, cd) -> cd - 1);
                spinHitCooldowns.entrySet().removeIf(e -> e.getValue() <= 0);
                AABB spinBox = this.getBoundingBox().inflate(1.35, 0.25, 1.35);
                List<LivingEntity> hitList = this.level().getEntitiesOfClass(LivingEntity.class, spinBox,
                        e -> e != this && !(e instanceof CrazyChickEntity) && !(e instanceof CrazyEggEntity)
                                && (!this.allyMode || !(e instanceof Player))
                                && !spinHitCooldowns.containsKey(e.getUUID()));
                for (LivingEntity victim : hitList) {
                    spinHitCooldowns.put(victim.getUUID(), 10);
                    Vec3 away = victim.position().subtract(this.position());
                    Vec3 out = new Vec3(away.x, 0, away.z);
                    out = out.lengthSqr() > 1e-4 ? out.normalize() : new Vec3(1, 0, 0);
                    victim.hurt(this.damageSources().mobAttack(this), 8.0F);
                    victim.push(out.x * 1.65, 0.72, out.z * 1.65);
                    victim.hurtMarked = true;
                }
            }
            case STATE_SKY_SLAM -> {
                int elapsed = 88 - actionTimer;
                if (elapsed < 8) {
                    // 0~7 tick: 蹲身收缩翅膀蓄力
                    this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                    if (sl != null && elapsed % 3 == 0) {
                        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.2, this.getZ(), 6, 0.6, 0.1, 0.6, 0.05);
                    }
                } else if (elapsed == 8) {
                    // 8 tick: 收缩翅膀猛然高高跃向空中！
                    this.setDeltaMovement(0, 1.45, 0);
                    this.hasImpulse = true;
                    this.playSound(SoundEvents.HORSE_JUMP, 1.5F, 0.85F);
                    this.playSound(SoundEvents.CHICKEN_HURT, 1.5F, 1.45F);
                    if (sl != null) {
                        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.3, this.getZ(), 18, 1.0, 0.2, 1.0, 0.12);
                    }
                } else if (elapsed >= 14 && elapsed <= 51) {
                    // 14~51 tick: 在空中张开翅膀努力挥动几下，朝着玩家密集处飞去
                    this.setNoGravity(true);
                    if (elapsed % 8 == 0) {
                        this.skyTargetPos = findDensestPlayerCluster(target);
                    }
                    Vec3 toTarget = new Vec3(this.skyTargetPos.x - this.getX(), 0, this.skyTargetPos.z - this.getZ());
                    double hDist = toTarget.length();
                    double flySpd = Math.min(isPhase2() ? 0.68 : 0.55, hDist * 0.22);
                    Vec3 moveXZ = hDist > 0.35 ? toTarget.normalize().scale(flySpd) : Vec3.ZERO;

                    // 目标悬停高度：目标地面上方约 8.5 格，随拍翅轻微上下起伏
                    double desiredY = this.skyTargetPos.y + 8.5 + Math.sin(elapsed * 0.65) * 0.6;
                    double vy = Mth.clamp((desiredY - this.getY()) * 0.22, -0.35, 0.45);
                    this.setDeltaMovement(moveXZ.x, vy, moveXZ.z);

                    if (hDist > 0.35) {
                        float yaw = (float) (Mth.atan2(toTarget.z, toTarget.x) * (180.0 / Math.PI)) - 90.0F;
                        this.setYRot(yaw);
                        this.yBodyRot = yaw;
                        this.yHeadRot = yaw;
                    }

                    // 4 次努力挥翅音效与羽毛粒子
                    if (elapsed == 18 || elapsed == 26 || elapsed == 35 || elapsed == 44) {
                        this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.5F, 1.35F);
                        if (sl != null) {
                            sl.sendParticles(
                                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)),
                                    this.getX(), this.getY() + 1.4, this.getZ(),
                                    16, 1.8, 0.6, 1.8, 0.14
                            );
                            sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.6, this.getZ(), 10, 1.4, 0.3, 1.4, 0.08);
                        }
                    }

                    // 地面目标落点预警圆环
                    if (sl != null && elapsed % 3 == 0) {
                        int groundY = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                Mth.floor(this.skyTargetPos.x), Mth.floor(this.skyTargetPos.z));
                        for (int i = 0; i < 16; i++) {
                            double a = (i / 16.0) * Math.PI * 2.0;
                            sl.sendParticles(ParticleTypes.CRIT,
                                    this.skyTargetPos.x + Math.cos(a) * 5.0,
                                    groundY + 0.15,
                                    this.skyTargetPos.z + Math.sin(a) * 5.0,
                                    1, 0, 0, 0, 0);
                        }
                    }
                } else if (elapsed >= 52 && elapsed <= 71) {
                    // 52~71 tick (整整 1.0 秒): 空中悬停蓄力停顿！锁死当前落点，表现力量感并给足玩家躲避时间！
                    this.setNoGravity(true);
                    this.setDeltaMovement(0, 0.02, 0);
                    if (elapsed == 52) {
                        this.skyTargetPos = new Vec3(this.getX(), this.skyTargetPos.y, this.getZ());
                        this.playSound(SoundEvents.WARDEN_SONIC_CHARGE, 1.1F, 1.35F);
                    }
                    if (sl != null) {
                        // 身体四周爆发蓄力力量感粒子（火焰+暴击星+气浪）
                        if (elapsed % 2 == 0) {
                            sl.sendParticles(ParticleTypes.FLAME, this.getX(), this.getY() + 1.6, this.getZ(), 6, 1.0, 0.8, 1.0, 0.03);
                            sl.sendParticles(ParticleTypes.CRIT, this.getX(), this.getY() + 1.5, this.getZ(), 5, 1.2, 0.8, 1.2, 0.08);
                        }
                        // 地面落点双圈醒目红色/火焰预警（随蓄力进度略微收缩，清晰提示马上砸下！）
                        int groundY = this.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                Mth.floor(this.getX()), Mth.floor(this.getZ()));
                        double progress = (elapsed - 52) / 20.0;
                        double innerR = 6.0 * (1.0 - progress * 0.75);
                        if (elapsed % 2 == 0) {
                            for (int i = 0; i < 20; i++) {
                                double a = (i / 20.0) * Math.PI * 2.0;
                                sl.sendParticles(ParticleTypes.FLAME,
                                        this.getX() + Math.cos(a) * 6.0, groundY + 0.18, this.getZ() + Math.sin(a) * 6.0,
                                        1, 0, 0, 0, 0);
                                sl.sendParticles(ParticleTypes.CRIT,
                                        this.getX() + Math.cos(a) * innerR, groundY + 0.22, this.getZ() + Math.sin(a) * innerR,
                                        1, 0, 0, 0, 0);
                            }
                        }
                    }
                } else if (elapsed >= 72) {
                    // 72~87 tick: 蓄力完毕，带着千钧之力垂直猛然砸地！
                    this.setNoGravity(false);
                    if (elapsed == 72) {
                        this.playSound(SoundEvents.ENDER_DRAGON_GROWL, 1.5F, 1.45F);
                    }
                    if (!this.skySlamImpacted) {
                        this.setDeltaMovement(0, -2.35, 0);
                        if (this.onGround() || elapsed >= 82) {
                            performSkySlamImpact();
                        }
                    } else {
                        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                    }
                }
            }
            case STATE_COURTSHIP -> {
                int elapsed = 90 - actionTimer;
                ServerPlayer prey = findCourtshipTarget();
                if (prey == null) {
                    actionTimer = 0;
                    break;
                }
                Vec3 diff = prey.position().subtract(this.position());
                Vec3 horiz = new Vec3(diff.x, 0, diff.z);
                if (horiz.lengthSqr() > 0.04) {
                    Vec3 dir = horiz.normalize();
                    double chaseSpd = isPhase2() ? 0.34 : 0.29; // 比步行快、略慢于疾跑，必须不停跑！
                    this.setDeltaMovement(dir.x * chaseSpd, this.getDeltaMovement().y, dir.z * chaseSpd);
                    float yaw = (float) (Mth.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
                    this.setYRot(yaw);
                    this.yBodyRot = yaw;
                    this.yHeadRot = yaw;
                }
                if (elapsed % 8 == 0) {
                    this.playSound(SoundEvents.CHICKEN_AMBIENT, 1.3F, 1.35F + this.random.nextFloat() * 0.25F);
                    if (sl != null) {
                        sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 3.2, this.getZ(), 4, 0.8, 0.5, 0.8, 0.05);
                    }
                }
                // 接触到被求偶玩家：立刻举起定住，进入抽搐 -> 一起飞天！
                if (this.getBoundingBox().inflate(0.85, 0.4, 0.85).intersects(prey.getBoundingBox())) {
                    this.courtshipLaunched = false;
                    startAction(STATE_COURTSHIP_GRAB, 42); // 30 tick 举起抽搐 + 12 tick 一起飞天
                    this.playSound(SoundEvents.CHICKEN_HURT, 1.6F, 1.55F);
                    broadcastSkillShout(
                            "爱的抱抱·抓到 " + prey.getName().getString() + " 啦！！！",
                            "抓到你了！虽然你长得比她方了点，但真爱不在乎棱角！颤抖吧，随本王一同私奔上青天！！（举起抽搐后一同升空，落地吃高额摔伤！）",
                            ChatFormatting.LIGHT_PURPLE
                    );
                    return;
                }
                if (actionTimer <= 0) {
                    broadcastSkillShout(
                            "失恋大鸟·被拒绝了……",
                            "呜呜呜……连长得这么方的 " + prey.getName().getString() + " 都不肯答应本王，俺果然还是太差劲了……",
                            ChatFormatting.GRAY
                    );
                }
            }
            case STATE_COURTSHIP_GRAB -> {
                int elapsed = 42 - actionTimer;
                ServerPlayer prey = findCourtshipTarget();
                if (elapsed < 30) {
                    // 0~29 tick (1.5秒): 举起定住玩家并一阵剧烈抽搐！
                    this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                    if (prey != null) {
                        // 把玩家举起定在大鸟头顶上方并微微抖动
                        double shakeX = (this.random.nextDouble() - 0.5) * 0.25;
                        double shakeZ = (this.random.nextDouble() - 0.5) * 0.25;
                        prey.teleportTo(this.getX() + shakeX, this.getY() + 3.6, this.getZ() + shakeZ);
                        prey.setDeltaMovement(0, 0, 0);
                        prey.fallDistance = 0.0F;
                        prey.hurtMarked = true;
                    }
                    if (elapsed % 4 == 0) {
                        this.playSound(SoundEvents.CHICKEN_AMBIENT, 1.4F, 1.5F + this.random.nextFloat() * 0.4F);
                        if (sl != null) {
                            sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 3.8, this.getZ(), 6, 0.9, 0.6, 0.9, 0.06);
                        }
                    }
                } else if (elapsed == 30 && !this.courtshipLaunched) {
                    // 第 30 tick: 抽搐结束，两人一起猛然飞向高空！（玩家自由落体承受掉落伤害！）
                    this.courtshipLaunched = true;
                    this.setDeltaMovement(0, 1.65, 0);
                    this.hasImpulse = true;
                    this.playSound(SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.6F, 1.0F);
                    this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.5F, 1.45F);
                    if (prey != null) {
                        prey.fallDistance = 0.0F;
                        prey.setDeltaMovement(0, 1.65, 0);
                        prey.hurtMarked = true;
                    }
                    if (sl != null) {
                        sl.sendParticles(ParticleTypes.HEART, this.getX(), this.getY() + 2.5, this.getZ(), 24, 1.2, 1.0, 1.2, 0.15);
                        sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 0.5, this.getZ(), 22, 1.0, 0.4, 1.0, 0.18);
                    }
                }
            }
            case STATE_PECK_HEAL -> {
                int elapsed = 100 - actionTimer;
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                // 每 0.5 秒啄一口米回 10 HP，冒绿星和种子碎屑粒子
                if (elapsed > 0 && elapsed % 10 == 0) {
                    this.heal(10.0F);
                    this.playSound(SoundEvents.GENERIC_EAT, 1.4F, 1.1F + this.random.nextFloat() * 0.25F);
                    if (sl != null) {
                        Vec3 look = this.getLookAngle().multiply(1, 0, 1);
                        Vec3 beakPos = this.position().add(look.lengthSqr() > 1e-4 ? look.normalize().scale(1.3) : Vec3.ZERO);
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                                this.getX(), this.getY() + 2.2, this.getZ(),
                                8, 1.0, 0.8, 1.0, 0.04);
                        sl.sendParticles(
                                new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.WHEAT_SEEDS)),
                                beakPos.x, this.getY() + 0.25, beakPos.z,
                                10, 0.35, 0.15, 0.35, 0.08
                        );
                    }
                    // 血回满则提前心满意足收工
                    if (this.getHealth() >= this.getMaxHealth()) {
                        actionTimer = 0;
                    }
                }
            }
            case STATE_DEFEATED -> {
                int elapsed = 110 - actionTimer;
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                if (elapsed == 5) {
                    broadcastStoryLine("[疯狂大鸟] ", "「咕……够了……我再也飞不动了……」", ChatFormatting.GOLD, ChatFormatting.GRAY);
                } else if (elapsed == 45) {
                    broadcastStoryLine("[疯狂大鸟] ", "「我突然想起来了……曾经在山里啄野果、喝露水、每日去给她高歌起舞的日子……明明那么快乐……」", ChatFormatting.GOLD, ChatFormatting.YELLOW);
                } else if (elapsed == 90) {
                    broadcastStoryLine("[疯狂大鸟] ", "「我沉溺愤怒迁怒整个村庄，又有什么意义呢……对不起……」", ChatFormatting.GOLD, ChatFormatting.GRAY);
                }
                if (actionTimer <= 0) {
                    enterChoppingBlockScene();
                    return;
                }
            }
            case STATE_CHOPPING_BLOCK -> {
                int elapsed = 460 - actionTimer;
                this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
                if (elapsed == 45) {
                    broadcastStoryLine("[疯狂大鸟] ", "「救……救救我！！我还没有死！我还不想死在案板上……冒险者，求求你救救我！！」", ChatFormatting.GOLD, ChatFormatting.RED);
                    this.playSound(SoundEvents.CHICKEN_HURT, 1.5F, 1.3F);
                } else if (elapsed == 60) {
                    broadcastStoryLine("[命运抉择] ", "【结局一 · 救下大鸟】攻击任意一名「围观的村民」，与大鸟联手反杀村民！", ChatFormatting.YELLOW, ChatFormatting.GREEN);
                    broadcastStoryLine("[命运抉择] ", "【结局二 · 袖手旁观】右键点击大鸟（或等待 20 秒不动手），任由村民处决并领取谢礼。", ChatFormatting.YELLOW, ChatFormatting.RED);
                }
                // 检测玩家是否攻击了任意一名围观村民 -> 立即触发结局一！
                if (sl != null && elapsed >= 10) {
                    for (UUID id : this.storyVillagerUuids) {
                        Entity e = sl.getEntity(id);
                        if (e == null || !e.isAlive() || (e instanceof LivingEntity lv && (lv.getHealth() < lv.getMaxHealth() || lv.hurtTime > 0))) {
                            triggerEnding1Rescue();
                            return;
                        }
                    }
                }
                if (actionTimer <= 0) {
                    triggerEnding2Villagers();
                    return;
                }
            }
        }

        if (actionTimer <= 0) {
            this.setNoGravity(false);
            // 二阶段冲撞结束可衔接第 2 段折返冲锋
            if (state == STATE_RAMPAGE_CHARGE && chargeRemainingChains > 0 && target != null && target.isAlive()) {
                startRampageCharge(target, chargeRemainingChains - 1);
                return;
            }
            this.setActionState(STATE_IDLE);
            this.actionCooldown = isPhase2() ? 24 : 34;
        }
    }

    private void performSkySlamImpact() {
        this.skySlamImpacted = true;
        this.playSound(SoundEvents.GENERIC_EXPLODE, 1.5F, 0.85F);
        this.playSound(SoundEvents.ANVIL_LAND, 1.1F, 0.75F);

        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.getX(), this.getY() + 0.5, this.getZ(), 1, 0, 0, 0, 0);
            for (int r = 2; r <= 6; r += 2) {
                for (int i = 0; i < 24; i++) {
                    double a = (i / 24.0) * Math.PI * 2.0;
                    sl.sendParticles(ParticleTypes.CLOUD,
                            this.getX() + Math.cos(a) * r, this.getY() + 0.3, this.getZ() + Math.sin(a) * r,
                            2, 0.15, 0.1, 0.15, 0.08);
                }
            }
            sl.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)),
                    this.getX(), this.getY() + 1.0, this.getZ(),
                    40, 2.5, 0.8, 2.5, 0.28
            );
        }

        // 范围 6.5 格高额砸地伤害 + 强力震飞
        List<LivingEntity> victims = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(6.5, 2.5, 6.5),
                e -> e != this && !(e instanceof CrazyChickEntity) && !(e instanceof CrazyEggEntity)
                        && (!this.allyMode || !(e instanceof Player)));
        for (LivingEntity v : victims) {
            double d = this.distanceTo(v);
            if (d > 7.0) continue;
            float dmg = d <= 3.5 ? 15.0F : 10.0F;
            Vec3 away = v.position().subtract(this.position());
            Vec3 out = new Vec3(away.x, 0, away.z);
            out = out.lengthSqr() > 1e-4 ? out.normalize() : new Vec3(1, 0, 0);
            v.hurt(this.damageSources().mobAttack(this), dmg);
            v.push(out.x * 1.8, 0.88, out.z * 1.8);
            v.hurtMarked = true;
        }
    }

    private void layCrazyEgg() {
        if (!(this.level() instanceof ServerLevel sl)) return;
        CrazyEggEntity egg = ModEntities.CRAZY_EGG.get().create(sl);
        if (egg != null) {
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            double ox = Math.cos(angle) * 1.3;
            double oz = Math.sin(angle) * 1.3;
            egg.moveTo(this.getX() + ox, this.getY() + 0.8, this.getZ() + oz, this.random.nextFloat() * 360.0F, 0.0F);
            egg.setDeltaMovement(Math.cos(angle) * 0.35, 0.38, Math.sin(angle) * 0.35);
            sl.addFreshEntity(egg);
            sl.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.SNOWBALL)),
                    this.getX() + ox, this.getY() + 0.7, this.getZ() + oz,
                    12, 0.35, 0.2, 0.35, 0.06
            );
            this.playSound(SoundEvents.CHICKEN_EGG, 1.5F, 0.75F + this.random.nextFloat() * 0.25F);
        }
    }

    private void fireDroppings(LivingEntity target) {
        if (!(this.level() instanceof ServerLevel sl)) return;
        Vec3 dir = Vec3.directionFromRotation(0.0F, this.sprayAimYaw);
        double spawnX = this.getX() + dir.x * 1.15;
        double spawnY = this.getY() + 1.45;
        double spawnZ = this.getZ() + dir.z * 1.15;

        BirdDroppingsEntity proj = new BirdDroppingsEntity(this.level(), this);
        proj.setPos(spawnX, spawnY, spawnZ);

        double dy = 0.04;
        if (target != null) {
            double hDist = Math.max(1.0, Math.hypot(target.getX() - spawnX, target.getZ() - spawnZ));
            dy = Mth.clamp((target.getY() + target.getBbHeight() * 0.5 - spawnY) / hDist, -0.35, 0.35);
        }
        // 窄束高压喷射（极小随机抖动，玩家需横向走位躲避）
        proj.shoot(dir.x, dy, dir.z, 1.35F, 2.2F);
        sl.addFreshEntity(proj);
        sl.sendParticles(ParticleTypes.CLOUD, spawnX, spawnY, spawnZ, 3, 0.2, 0.15, 0.2, 0.04);
        this.playSound(SoundEvents.LLAMA_SPIT, 1.2F, 0.75F + this.random.nextFloat() * 0.3F);
    }

    private void performMadScreech() {
        this.playSound(SoundEvents.PARROT_IMITATE_ENDER_DRAGON, 1.6F, 1.65F);
        this.playSound(SoundEvents.CHICKEN_HURT, 2.0F, 1.85F);
        if (this.level() instanceof ServerLevel sl) {
            for (int r = 2; r <= 12; r += 2) {
                for (int i = 0; i < 20; i++) {
                    double a = (i / 20.0) * Math.PI * 2.0;
                    sl.sendParticles(ParticleTypes.SONIC_BOOM,
                            this.getX() + Math.cos(a) * r, this.getY() + 1.8, this.getZ() + Math.sin(a) * r,
                            1, 0, 0, 0, 0);
                }
            }
            sl.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)),
                    this.getX(), this.getY() + 2.4, this.getZ(),
                    32, 1.5, 1.0, 1.5, 0.2
            );
        }

        List<Player> players = this.level().getEntitiesOfClass(Player.class, this.getBoundingBox().inflate(12.0));
        for (Player p : players) {
            if (p.isCreative() || p.isSpectator()) continue;
            if (p.distanceTo(this) > 12.0) continue;
            boolean blocked = p.isBlocking();
            float mult = blocked ? 0.5F : 1.0F;
            if (!blocked) {
                p.hurt(this.damageSources().mobAttack(this), 5.0F);
            } else {
                this.playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.1F);
            }
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, (int) (100 * mult), 0));
            p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, (int) (120 * mult), 0));
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, (int) (80 * mult), 0));
            if (isPhase2()) {
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) (40 * mult), 0));
            }
        }
    }

    private void performWingGust() {
        this.playSound(SoundEvents.ENDER_DRAGON_FLAP, 1.5F, 1.25F);
        if (this.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.CLOUD, this.getX(), this.getY() + 1.8, this.getZ(), 24, 2.2, 0.8, 2.2, 0.18);
            sl.sendParticles(
                    new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)),
                    this.getX(), this.getY() + 2.0, this.getZ(), 20, 2.0, 0.9, 2.0, 0.22
            );
        }

        // 吹飞 7 格内生物
        List<LivingEntity> nearby = this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox().inflate(7.0),
                e -> e != this && !(e instanceof CrazyChickEntity) && !(e instanceof CrazyEggEntity)
                        && (!this.allyMode || !(e instanceof Player)));
        for (LivingEntity e : nearby) {
            if (e.distanceTo(this) > 7.5) continue;
            Vec3 away = e.position().subtract(this.position());
            Vec3 push = away.lengthSqr() > 1e-4 ? away.normalize() : new Vec3(1, 0, 0);
            e.hurt(this.damageSources().mobAttack(this), 7.0F);
            e.push(push.x * 1.45, 0.55, push.z * 1.45);
            e.hurtMarked = true;
        }

        // 吹散/反弹近身飞来的箭矢等投射物
        List<Projectile> projectiles = this.level().getEntitiesOfClass(Projectile.class, this.getBoundingBox().inflate(5.5),
                p -> !(p instanceof BirdDroppingsEntity));
        for (Projectile p : projectiles) {
            Vec3 away = p.position().subtract(this.position()).normalize();
            p.setDeltaMovement(away.scale(1.4).add(0, 0.35, 0));
            p.hurtMarked = true;
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.CHICKEN_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CHICKEN_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CHICKEN_DEATH;
    }

    @Override
    public float getVoicePitch() {
        return 0.65F + this.random.nextFloat() * 0.25F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Phase2Announced", this.phase2Announced);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.phase2Announced = tag.getBoolean("Phase2Announced");
        if (this.hasCustomName()) {
            this.bossEvent.setName(this.getDisplayName());
        }
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "bird_ctrl", 3, state -> {
            int act = this.getActionState();
            return switch (act) {
                case STATE_EGG_LAY -> state.setAndContinue(ANIM_EGG_LAY);
                case STATE_SPRAY_ATTACK -> state.setAndContinue(ANIM_SPRAY);
                case STATE_MAD_SCREECH -> state.setAndContinue(ANIM_SCREECH);
                case STATE_WING_FLAP -> state.setAndContinue(ANIM_WING_FLAP);
                case STATE_RAMPAGE_CHARGE -> state.setAndContinue(ANIM_CHARGE);
                case STATE_STUNNED -> state.setAndContinue(ANIM_STUNNED);
                case STATE_WHIRLWIND_SPIN -> state.setAndContinue(ANIM_WHIRLWIND);
                case STATE_SKY_SLAM -> state.setAndContinue(ANIM_SKY_SLAM);
                case STATE_COURTSHIP -> state.setAndContinue(ANIM_COURTSHIP);
                case STATE_COURTSHIP_GRAB -> state.setAndContinue(ANIM_COURTSHIP_GRAB);
                case STATE_PECK_HEAL -> state.setAndContinue(ANIM_PECK_HEAL);
                case STATE_DEFEATED, STATE_CHOPPING_BLOCK -> state.setAndContinue(ANIM_STUNNED);
                default -> state.isMoving()
                        ? state.setAndContinue(ANIM_WALK)
                        : state.setAndContinue(ANIM_IDLE);
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
