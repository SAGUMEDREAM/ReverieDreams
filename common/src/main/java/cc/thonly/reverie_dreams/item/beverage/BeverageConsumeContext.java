package cc.thonly.reverie_dreams.item.beverage;

import cc.thonly.reverie_dreams.data.accessory.AccessoryEffects;
import cc.thonly.reverie_dreams.registry.content.effect.RDStatusEffects;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 单次饮用饮料的效果收集与统一合并结算管线。
 * <p>
 * 用于解决多 Tag 重复触发单品逻辑、时间相互覆盖问题，并支持：
 * <ul>
 *     <li>同类正面 Buff 在同杯内及跨杯连续饮用时叠加延长，封顶 5 分钟（6000 ticks）；</li>
 *     <li>醉意（{@link RDStatusEffects#TIPSY}）分层积累与醒酒减免；</li>
 *     <li>单品对冲突通用负面的豁免与非药水机制回调。</li>
 * </ul>
 */
public class BeverageConsumeContext {
    /**
     * 正面效果叠加封顶时长：5 分钟 = 6000 ticks。
     */
    public static final int MAX_POSITIVE_DURATION_TICKS = 5 * 60 * 20;
    /**
     * 醉意最大等级索引（0..3 对应 I..IV 级）。
     */
    public static final int MAX_TIPSY_AMPLIFIER = 3;

    private final Map<Holder<MobEffect>, MobEffectInstance> positiveEffects = new LinkedHashMap<>();
    private final Map<Holder<MobEffect>, MobEffectInstance> negativeEffects = new LinkedHashMap<>();
    private final Set<Holder<MobEffect>> cancelledEffects = new HashSet<>();
    private final List<Runnable> postActions = new ArrayList<>();

    private int tipsyDelta = 0;
    private int tipsyBaseDuration = 0;
    private int tipsyReduce = 0;
    private boolean clearAllTipsy = false;
    private boolean suppressAlcoholNegatives = false;
    private boolean suppressBlindness = false;
    private boolean suppressNausea = false;
    private float nauseaScale = 1.0F;
    private boolean clearAllExistingBeforeApply = false;

    /**
     * 向本杯管线追加一个正面效果（与同杯已有同类效果按叠加规则合并，上限 5 分钟）。
     */
    public void addPositive(MobEffectInstance instance) {
        if (instance == null) {
            return;
        }
        Holder<MobEffect> holder = instance.getEffect();
        if (holder.equals(RDStatusEffects.EMPTY.builtInHolder())) {
            return;
        }
        MobEffectInstance current = this.positiveEffects.get(holder);
        this.positiveEffects.put(holder, mergePositive(current, instance));
    }

    /**
     * 向本杯管线追加一个负面效果（单杯内同类型取较高阶与较长时长）。
     */
    public void addNegative(MobEffectInstance instance) {
        if (instance == null) {
            return;
        }
        Holder<MobEffect> holder = instance.getEffect();
        if (holder.equals(RDStatusEffects.EMPTY.builtInHolder())) {
            return;
        }
        MobEffectInstance current = this.negativeEffects.get(holder);
        if (current == null) {
            this.negativeEffects.put(holder, new MobEffectInstance(instance));
            return;
        }
        int amp = Math.max(current.getAmplifier(), instance.getAmplifier());
        int dur = Math.max(current.getDuration(), instance.getDuration());
        this.negativeEffects.put(holder, new MobEffectInstance(
                holder,
                dur,
                amp,
                current.isAmbient() && instance.isAmbient(),
                current.isVisible() || instance.isVisible(),
                current.showIcon() || instance.showIcon()
        ));
    }

    /**
     * 豁免/取消本杯产生的指定负面或冲突效果（不影响实体此前已存在的效果，除非在 postAction 中主动 remove）。
     */
    public void cancelEffect(Holder<MobEffect> effect) {
        this.cancelledEffects.add(effect);
        this.negativeEffects.remove(effect);
    }

    /**
     * 记录酒精 Tag 或烈酒带来的醉意层数增量与基础持续时间。
     */
    public void addTipsy(int deltaLevels, int baseDurationTicks) {
        if (deltaLevels > 0) {
            this.tipsyDelta += deltaLevels;
        }
        if (baseDurationTicks > this.tipsyBaseDuration) {
            this.tipsyBaseDuration = baseDurationTicks;
        }
    }

    /**
     * 减少指定层数的醉意（用于解酒茶/果汁/汽水）。
     */
    public void reduceTipsy(int levels) {
        if (levels > 0) {
            this.tipsyReduce += levels;
        }
    }

    public void clearTipsy() {
        this.clearAllTipsy = true;
    }

    public void suppressAlcoholNegatives() {
        this.suppressAlcoholNegatives = true;
    }

    public void suppressBlindness() {
        this.suppressBlindness = true;
    }

    public void suppressNausea() {
        this.suppressNausea = true;
    }

    public void scaleNausea(float scale) {
        this.nauseaScale = Math.min(this.nauseaScale, Math.max(0.0F, scale));
    }

    public void clearAllExistingBeforeApply() {
        this.clearAllExistingBeforeApply = true;
    }

    public void addPostAction(Runnable action) {
        if (action != null) {
            this.postActions.add(action);
        }
    }

    /**
     * 合并两个正面效果实例，保证同阶叠加、高阶折算并封顶 5 分钟（6000 ticks）。
     */
    public static MobEffectInstance mergePositive(MobEffectInstance existing, MobEffectInstance incoming) {
        Holder<MobEffect> holder = incoming.getEffect();
        if (existing == null) {
            int cappedDur = incoming.isInfiniteDuration()
                    ? MobEffectInstance.INFINITE_DURATION
                    : Math.min(MAX_POSITIVE_DURATION_TICKS, Math.max(1, incoming.getDuration()));
            return new MobEffectInstance(
                    holder,
                    cappedDur,
                    incoming.getAmplifier(),
                    incoming.isAmbient(),
                    incoming.isVisible(),
                    incoming.showIcon()
            );
        }
        if (existing.isInfiniteDuration() || incoming.isInfiniteDuration()) {
            int amp = Math.max(existing.getAmplifier(), incoming.getAmplifier());
            return new MobEffectInstance(
                    holder,
                    MobEffectInstance.INFINITE_DURATION,
                    amp,
                    existing.isAmbient() && incoming.isAmbient(),
                    existing.isVisible() || incoming.isVisible(),
                    existing.showIcon() || incoming.showIcon()
            );
        }

        int exAmp = existing.getAmplifier();
        int inAmp = incoming.getAmplifier();
        int exDur = Math.max(0, existing.getDuration());
        int inDur = Math.max(0, incoming.getDuration());

        int mergedAmp;
        int mergedDur;
        if (exAmp == inAmp) {
            mergedAmp = exAmp;
            mergedDur = Math.min(MAX_POSITIVE_DURATION_TICKS, exDur + inDur);
        } else if (inAmp > exAmp) {
            mergedAmp = inAmp;
            mergedDur = Math.min(MAX_POSITIVE_DURATION_TICKS, inDur + exDur / 2);
        } else {
            mergedAmp = exAmp;
            mergedDur = Math.min(MAX_POSITIVE_DURATION_TICKS, exDur + inDur / 2);
        }

        return new MobEffectInstance(
                holder,
                Math.max(1, mergedDur),
                mergedAmp,
                existing.isAmbient() && incoming.isAmbient(),
                existing.isVisible() || incoming.isVisible(),
                existing.showIcon() || incoming.showIcon()
        );
    }

    /**
     * 统一把收集后的正面效果、醉意节奏、负面效果与扩展动作结算到实体上。
     */
    public void applyTo(ServerLevel world, LivingEntity user) {
        if (this.clearAllExistingBeforeApply) {
            user.removeAllEffects();
        }

        Holder<MobEffect> antiAlcoholHolder = RDStatusEffects.ANTI_ALCOHOL.builtInHolder();
        Holder<MobEffect> tipsyHolder = RDStatusEffects.TIPSY.builtInHolder();
        boolean hadAntiAlcohol = user.hasEffect(antiAlcoholHolder);
        boolean grantsAntiAlcohol = this.positiveEffects.containsKey(antiAlcoholHolder);

        // 1. 先处理醒酒与减醉意
        if (this.clearAllTipsy) {
            user.removeEffect(tipsyHolder);
        } else if (this.tipsyReduce > 0) {
            MobEffectInstance curTipsy = user.getEffect(tipsyHolder);
            if (curTipsy != null) {
                int remainingAmp = curTipsy.getAmplifier() - this.tipsyReduce;
                if (remainingAmp < 0) {
                    user.removeEffect(tipsyHolder);
                } else {
                    MobEffectInstance downgraded = new MobEffectInstance(
                            tipsyHolder,
                            curTipsy.getDuration(),
                            remainingAmp,
                            curTipsy.isAmbient(),
                            curTipsy.isVisible(),
                            curTipsy.showIcon()
                    );
                    user.forceAddEffect(downgraded, null);
                }
            }
        }

        // 2. 结算醉意增量与阶段反馈（处于抗酒精状态时不累积醉意）
        int resultingTipsyAmp = -1;
        if (this.tipsyDelta > 0 && !hadAntiAlcohol) {
            MobEffectInstance curTipsy = user.getEffect(tipsyHolder);
            int nextAmp;
            int nextDur;
            if (curTipsy == null) {
                nextAmp = Math.clamp(this.tipsyDelta - 1, 0, MAX_TIPSY_AMPLIFIER);
                nextDur = Math.min(MAX_POSITIVE_DURATION_TICKS, Math.max(20 * 20, this.tipsyBaseDuration));
            } else {
                nextAmp = Math.clamp(curTipsy.getAmplifier() + this.tipsyDelta, 0, MAX_TIPSY_AMPLIFIER);
                nextDur = Math.min(MAX_POSITIVE_DURATION_TICKS, Math.max(curTipsy.getDuration(), this.tipsyBaseDuration) + 10 * 20);
            }
            resultingTipsyAmp = nextAmp;
            MobEffectInstance newTipsy = new MobEffectInstance(tipsyHolder, nextDur, nextAmp, false, true, true);
            if (user.canBeAffected(newTipsy)) {
                if (curTipsy == null) {
                    user.addEffect(newTipsy);
                } else {
                    user.forceAddEffect(newTipsy, null);
                }
            }
        } else {
            MobEffectInstance curTipsy = user.getEffect(tipsyHolder);
            if (curTipsy != null) {
                resultingTipsyAmp = curTipsy.getAmplifier();
            }
        }

        // 3. 应用全部正面效果（含叠加延长封顶 5 分钟）
        for (Map.Entry<Holder<MobEffect>, MobEffectInstance> entry : this.positiveEffects.entrySet()) {
            Holder<MobEffect> holder = entry.getKey();
            MobEffectInstance incoming = entry.getValue();
            MobEffectInstance current = user.getEffect(holder);
            MobEffectInstance merged = mergePositive(current, incoming);
            if (!user.canBeAffected(merged)) {
                continue;
            }
            if (current == null) {
                user.addEffect(merged);
            } else {
                user.forceAddEffect(merged, null);
            }
        }

        // 4. 根据醉意阶段与抗酒精状态过滤并应用负面效果
        boolean blockAlcoholNegatives = hadAntiAlcohol || grantsAntiAlcohol || this.suppressAlcoholNegatives;
        if (!blockAlcoholNegatives) {
            if (resultingTipsyAmp == 2) {
                // Lv.3 醉意：酒精类反胃与虚弱略微延长 25%
                scaleDurationIfPresent(MobEffects.NAUSEA, 1.25F);
                scaleDurationIfPresent(MobEffects.WEAKNESS, 1.25F);
            } else if (resultingTipsyAmp >= 3 && this.tipsyDelta > 0) {
                // Lv.4 酩酊：继续喝酒会进入显著醉倒阶段
                ensureMinimumNegative(MobEffects.NAUSEA, 10 * 20, 0);
                ensureMinimumNegative(MobEffects.WEAKNESS, 6 * 20, 0);
                ensureMinimumNegative(MobEffects.BLINDNESS, 4 * 20, 0);
            }
        }

        for (Map.Entry<Holder<MobEffect>, MobEffectInstance> entry : this.negativeEffects.entrySet()) {
            Holder<MobEffect> holder = entry.getKey();
            if (this.cancelledEffects.contains(holder)) {
                continue;
            }
            if (blockAlcoholNegatives && isAlcoholNegative(holder)) {
                continue;
            }
            if (this.suppressBlindness && holder.equals(MobEffects.BLINDNESS)) {
                continue;
            }
            if (this.suppressNausea && holder.equals(MobEffects.NAUSEA)) {
                continue;
            }
            MobEffectInstance effect = entry.getValue();
            if (holder.equals(MobEffects.NAUSEA) && this.nauseaScale < 1.0F) {
                int scaledDur = Math.max(1, Math.round(effect.getDuration() * this.nauseaScale));
                effect = new MobEffectInstance(holder, scaledDur, effect.getAmplifier(), effect.isAmbient(), effect.isVisible(), effect.showIcon());
            }
            user.addEffect(effect);
        }

        // 5. 执行非药水特殊动作（回血、清冻伤、灭火、粒子、音效、脉冲等）
        if (this.tipsyDelta > 0 && user instanceof ServerPlayer player) {
            AccessoryEffects.drink(player);
        }
        for (Runnable action : this.postActions) {
            action.run();
        }
    }

    private void scaleDurationIfPresent(Holder<MobEffect> holder, float factor) {
        MobEffectInstance cur = this.negativeEffects.get(holder);
        if (cur == null) {
            return;
        }
        int dur = Math.max(1, Math.round(cur.getDuration() * factor));
        this.negativeEffects.put(holder, new MobEffectInstance(
                holder, dur, cur.getAmplifier(), cur.isAmbient(), cur.isVisible(), cur.showIcon()
        ));
    }

    private void ensureMinimumNegative(Holder<MobEffect> holder, int minDuration, int minAmplifier) {
        if (this.cancelledEffects.contains(holder)) {
            return;
        }
        MobEffectInstance cur = this.negativeEffects.get(holder);
        if (cur == null) {
            this.negativeEffects.put(holder, new MobEffectInstance(holder, minDuration, minAmplifier));
        } else {
            this.negativeEffects.put(holder, new MobEffectInstance(
                    holder,
                    Math.max(cur.getDuration(), minDuration),
                    Math.max(cur.getAmplifier(), minAmplifier),
                    cur.isAmbient(),
                    cur.isVisible(),
                    cur.showIcon()
            ));
        }
    }

    private static boolean isAlcoholNegative(Holder<MobEffect> holder) {
        return holder.equals(MobEffects.NAUSEA)
                || holder.equals(MobEffects.WEAKNESS)
                || holder.equals(MobEffects.BLINDNESS);
    }
}
