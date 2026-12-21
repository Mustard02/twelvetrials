package com.twelvetrials.bosses.entity;

import com.twelvetrials.bosses.registry.ModEntities;
import com.twelvetrials.bosses.registry.ModItems;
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
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.List;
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

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("animation.crazy_bird.idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("animation.crazy_bird.walk");
    private static final RawAnimation ANIM_EGG_LAY = RawAnimation.begin().thenPlay("animation.crazy_bird.egg_lay");
    private static final RawAnimation ANIM_SPRAY = RawAnimation.begin().thenPlay("animation.crazy_bird.spray_attack");
    private static final RawAnimation ANIM_SCREECH = RawAnimation.begin().thenPlay("animation.crazy_bird.mad_screech");
    private static final RawAnimation ANIM_WING_FLAP = RawAnimation.begin().thenPlay("animation.crazy_bird.wing_flap");
    private static final RawAnimation ANIM_CHARGE = RawAnimation.begin().thenLoop("animation.crazy_bird.rampage_charge");
    private static final RawAnimation ANIM_STUNNED = RawAnimation.begin().thenLoop("animation.crazy_bird.stunned");

    private static final EntityDataAccessor<Integer> DATA_ACTION_STATE =
            SynchedEntityData.defineId(CrazyBirdEntity.class, EntityDataSerializers.INT);

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            this.getDisplayName(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10);

    private int actionTimer = 0;
    private int actionCooldown = 30;
    private int eggCooldown = 80;
    private int sprayCooldown = 65;
    private int screechCooldown = 110;
    private int wingCooldown = 70;
    private int chargeCooldown = 95;

    private float sprayAimYaw = 0.0F;
    private Vec3 chargeDir = new Vec3(0, 0, 1);
    private int chargeRemainingChains = 0;
    private final Set<UUID> chargeHitIds = new HashSet<>();
    private boolean phase2Announced = false;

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
        // 头晕硬直窗口承受 1.25 倍伤害
        if (this.getActionState() == STATE_STUNNED) {
            amount *= 1.25F;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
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

        int state = this.getActionState();
        LivingEntity target = this.getTarget();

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
        // 近身优先考虑拍翅吹飞或尖啸
        if (dist <= 6.0 && wingCooldown <= 0) {
            startAction(STATE_WING_FLAP, 32);
            wingCooldown = isPhase2() ? 85 : 115;
            return;
        }
        if (dist <= 11.0 && screechCooldown <= 0) {
            startAction(STATE_MAD_SCREECH, 36);
            screechCooldown = isPhase2() ? 140 : 185;
            return;
        }
        // 中远距离优先转身喷射排泄物或横冲直撞
        if (dist >= 5.0 && dist <= 22.0 && sprayCooldown <= 0) {
            startSprayAttack(target);
            return;
        }
        if (dist >= 5.5 && dist <= 24.0 && chargeCooldown <= 0) {
            startRampageCharge(target, isPhase2() ? 1 : 0);
            return;
        }
        // 场上蛋与小鸟不多时生蛋
        if (eggCooldown <= 0) {
            int existing = this.level().getEntitiesOfClass(CrazyEggEntity.class, this.getBoundingBox().inflate(28.0)).size()
                    + this.level().getEntitiesOfClass(CrazyChickEntity.class, this.getBoundingBox().inflate(28.0)).size();
            if (existing < 5) {
                startAction(STATE_EGG_LAY, 32);
                eggCooldown = isPhase2() ? 160 : 210;
                return;
            }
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
    }

    private void enterStunned() {
        this.chargeRemainingChains = 0;
        this.setDeltaMovement(0, this.getDeltaMovement().y, 0);
        startAction(STATE_STUNNED, 40); // 2.0 秒晕眩硬直
        this.playSound(SoundEvents.ANVIL_LAND, 0.9F, 1.35F);
        this.playSound(SoundEvents.CHICKEN_HURT, 1.6F, 0.65F);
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
                            e -> e != this && !(e instanceof CrazyChickEntity) && !(e instanceof CrazyEggEntity) && !chargeHitIds.contains(e.getUUID()));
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
        }

        if (actionTimer <= 0) {
            // 二阶段冲撞结束可衔接第 2 段折返冲锋
            if (state == STATE_RAMPAGE_CHARGE && chargeRemainingChains > 0 && target != null && target.isAlive()) {
                startRampageCharge(target, chargeRemainingChains - 1);
                return;
            }
            this.setActionState(STATE_IDLE);
            this.actionCooldown = isPhase2() ? 24 : 34;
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
                e -> e != this && !(e instanceof CrazyChickEntity) && !(e instanceof CrazyEggEntity));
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
