package game.game.modules.map.engine.skill;

import game.common.modules.combat.config.CombatConfigModule;
import game.common.modules.combat.config.NumericType;
import game.common.xls.SkillConfig;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.game.modules.map.engine.buff.BuffAddResult;
import game.game.modules.map.engine.effect.EffectContext;
import game.proto.ErrorCode;
import game.proto.MapSkillCastPush;
import game.proto.MapSkillEffectPush;
import game.proto.MapSkillOverPush;
import game.proto.MapSkillTickPush;
import game.proto.SkillEffectKind;
import game.proto.SkillHitEffect;
import game.rpc.proto.MapActorUseSkillAnswer;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;

/*
 功能：统一技能施法管线（支持瞬发/前摇/弹道飞行/可打断引导/限时多段连招/多充能与 Self+Target 效果和 Buff 结算）。
 */
public final class SkillPipeline {
    private final SkillConditionChecker conditionChecker = new SkillConditionChecker();
    @Getter
    private final SkillTargetSelector targetSelector = new SkillTargetSelector();

    /*
     功能：执行玩家技能释放全流程（连招解析 → 条件校验 → 消耗/CD/充能 → 形态调度 → 命中结算与回包）。
     */
    public MapActorUseSkillAnswer castPlayerSkill(
            MapWorldEngine scene,
            MapPlayerEntity caster,
            int baseSkillId,
            int targetEntityId,
            int rawX,
            int rawY,
            long nowMillis
    ) {
        // 1. 解析连招段（客户端始终发送槽位基础技能 ID，服务端按窗口自动解析当前段）
        int castSkillId = caster.getSkillState().resolveComboSkillId(baseSkillId, nowMillis);
        SkillConfig castSkill = CombatConfigModule.getSkill(castSkillId);
        if (castSkill == null) {
            return MapActorUseSkillAnswer.newBuilder().setCode(ErrorCode.ErrInvalidParam).build();
        }

        // 2. 校验全部施法条件与落点
        SkillConditionChecker.CheckResult check = conditionChecker.checkPlayerCast(
                scene, caster, baseSkillId, castSkill, targetEntityId, rawX, rawY, nowMillis
        );
        if (!check.isOk()) {
            return MapActorUseSkillAnswer.newBuilder()
                    .setCode(check.code())
                    .setCdEndMillis(check.cdEndMillis())
                    .build();
        }

        // 3. 扣除消耗、写入冷却或消耗充能、推进连招窗口
        int cdrPct = caster.getNumeric().getFinal(NumericType.CDR_PCT);
        if (castSkill.mpCost > 0) {
            caster.setMp(caster.getMp() - castSkill.mpCost);
        }
        if (castSkill.hpCostPct > 0) {
            int hpCost = Math.max(1, (caster.getHpMax() * castSkill.hpCostPct) / 1000);
            caster.setHp(Math.max(1, caster.getHp() - hpCost));
        }

        long cdEndMillis = 0L;
        int chargesLeft = 0;
        long chargeRecoverEndMillis = 0L;
        if (castSkill.maxCharges > 1) {
            SkillRuntimeState.ChargeState cs = caster.getSkillState().consumeCharge(castSkill, nowMillis, cdrPct);
            chargesLeft = cs.getCharges();
            chargeRecoverEndMillis = cs.getNextRecoverAtMillis();
        } else if (castSkill.category != 5) {
            long effectiveCd = SkillRuntimeState.computeEffectiveDuration(castSkill.cdMs, cdrPct);
            cdEndMillis = effectiveCd > 0L ? nowMillis + effectiveCd : 0L;
            caster.getSkillState().setSkillCdEnd(baseSkillId, cdEndMillis);
        } else {
            cdEndMillis = caster.getSkillState().getSkillCdEnd(baseSkillId);
        }
        if (castSkill.gcdMs > 0) {
            caster.getSkillState().setGcdEndMillis(nowMillis + castSkill.gcdMs);
        }
        SkillRuntimeState.ComboState nextCombo = caster.getSkillState().advanceCombo(baseSkillId, castSkill, nowMillis);
        scene.getModAoi().broadcastEntityStat(caster);

        // 4. 分发到统一时间轴形态执行（瞬发 / 前摇 / 弹道 / 引导）
        launchSkill(scene, caster, castSkill, check.resolvedTarget(), check.castX(), check.castY(), nowMillis);

        return MapActorUseSkillAnswer.newBuilder()
                .setCode(ErrorCode.ErrOk)
                .setCdEndMillis(cdEndMillis)
                .setChargesLeft(chargesLeft)
                .setChargeRecoverEndMillis(chargeRecoverEndMillis)
                .setComboNextSkillId(nextCombo != null ? nextCombo.getNextSkillId() : 0)
                .setComboExpireAtMillis(nextCombo != null ? nextCombo.getExpireAtMillis() : 0L)
                .setCastSkillId(castSkill.id)
                .build();
    }

    /*
     功能：怪物或召唤物复用同一套技能管线释放技能（跳过拥有权与扣蓝校验）。
     */
    public void castNpcSkill(
            MapWorldEngine scene,
            MapEntityBase caster,
            SkillConfig skill,
            MapEntityBase target,
            double castX,
            double castY,
            long nowMillis
    ) {
        if (caster == null || skill == null || caster.isDead() || caster.getSkillState().isBusyCasting()) {
            return;
        }
        launchSkill(scene, caster, skill, target, castX, castY, nowMillis);
    }

    /*
     功能：中断实体当前正在进行的前摇或引导施法并广播结束事件。
     */
    public boolean interruptCast(MapWorldEngine scene, MapEntityBase entity, boolean byMove, boolean byControl, boolean manual) {
        SkillRuntimeState state = entity.getSkillState();
        if (!state.isBusyCasting()) {
            return false;
        }
        if (byMove && !state.isActiveInterruptByMove()) {
            return false;
        }
        if (byControl && !state.isActiveInterruptByControl()) {
            return false;
        }
        int skillId = state.getActiveCastSkillId();
        boolean wasChanneling = state.isActiveCastChanneling();
        scene.getScheduler().cancel(state.getActiveCastTaskId());
        scene.getScheduler().cancel(state.getActiveChannelEndTaskId());
        state.clearActiveCast();

        if (wasChanneling) {
            scene.getModAoi().sendToAoi(entity, MapSkillEffectPush.newBuilder()
                    .setKind(SkillEffectKind.FxChannelEnd)
                    .setCasterId(entity.getEntityId())
                    .setSkillId(skillId)
                    .build());
            scene.getModAoi().sendToAoi(entity, MapSkillOverPush.newBuilder()
                    .setCasterId(entity.getEntityId())
                    .setSkillId(skillId)
                    .build());
        }
        return true;
    }

    private void launchSkill(
            MapWorldEngine scene,
            MapEntityBase caster,
            SkillConfig skill,
            MapEntityBase lockedTarget,
            double castX,
            double castY,
            long nowMillis
    ) {
        int targetId = lockedTarget != null ? lockedTarget.getEntityId() : 0;
        int intCastX = (int) Math.round(castX);
        int intCastY = (int) Math.round(castY);

        // 分支 A：可打断持续引导技能（如神官圣光洪流 1501）
        if (skill.channelDurationMs > 0 && skill.channelTickMs > 0) {
            scene.getModAoi().sendToAoi(caster, MapSkillCastPush.newBuilder()
                    .setCasterId(caster.getEntityId())
                    .setSkillId(skill.id)
                    .setTargetEntityId(targetId)
                    .setX(intCastX)
                    .setY(intCastY)
                    .setDirX(intCastX)
                    .setDirY(intCastY)
                    .setActionTimeMs(skill.actionTimeMs)
                    .setIsHit(false)
                    .build());
            scene.getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                    .setKind(SkillEffectKind.FxChannelStart)
                    .setCasterId(caster.getEntityId())
                    .setSkillId(skill.id)
                    .setTargetEntityId(targetId)
                    .setFromX((int) Math.round(caster.getX()))
                    .setFromY((int) Math.round(caster.getY()))
                    .setToX(intCastX)
                    .setToY(intCastY)
                    .setDurationMs(skill.channelDurationMs)
                    .build());

            long channelEndAt = nowMillis + skill.channelDurationMs;
            int casterEntityId = caster.getEntityId();
            long endTaskId = scene.getScheduler().scheduleAt(channelEndAt, () -> {
                MapEntityBase currentCaster = scene.getModObjs().getEntity(casterEntityId);
                if (currentCaster != null) {
                    interruptCast(scene, currentCaster, false, false, true);
                }
            });
            caster.getSkillState().startActiveCast(
                    skill.id, true, skill.interruptByMove, skill.interruptByControl, 0L, endTaskId
            );
            scheduleChannelTick(scene, casterEntityId, skill, targetId, castX, castY, nowMillis + skill.channelTickMs, channelEndAt);
            return;
        }

        // 分支 B：带前摇延迟（actionTimeMs > 0）
        if (skill.actionTimeMs > 0) {
            scene.getModAoi().sendToAoi(caster, MapSkillCastPush.newBuilder()
                    .setCasterId(caster.getEntityId())
                    .setSkillId(skill.id)
                    .setTargetEntityId(targetId)
                    .setX(intCastX)
                    .setY(intCastY)
                    .setDirX(intCastX)
                    .setDirY(intCastY)
                    .setActionTimeMs(skill.actionTimeMs)
                    .setIsHit(false)
                    .build());
            int casterEntityId = caster.getEntityId();
            long releaseAt = nowMillis + skill.actionTimeMs;
            long taskId = scene.getScheduler().scheduleAt(releaseAt, () -> {
                MapEntityBase currentCaster = scene.getModObjs().getEntity(casterEntityId);
                if (currentCaster == null || currentCaster.isDead()) {
                    return;
                }
                currentCaster.getSkillState().clearActiveCast();
                MapEntityBase currentTarget = targetId > 0 ? scene.getModObjs().getEntity(targetId) : null;
                double resolvedX = (skill.releaseType == 2 && currentTarget != null) ? currentTarget.getX() : castX;
                double resolvedY = (skill.releaseType == 2 && currentTarget != null) ? currentTarget.getY() : castY;
                releaseOrFlyProjectile(scene, currentCaster, skill, currentTarget, resolvedX, resolvedY, releaseAt);
            });
            caster.getSkillState().startActiveCast(
                    skill.id, false, skill.interruptByMove, true, taskId, 0L
            );
            return;
        }

        // 分支 C：无前摇（立即弹道飞行或瞬发结算）
        releaseOrFlyProjectile(scene, caster, skill, lockedTarget, castX, castY, nowMillis);
    }

    private void releaseOrFlyProjectile(
            MapWorldEngine scene,
            MapEntityBase caster,
            SkillConfig skill,
            MapEntityBase target,
            double castX,
            double castY,
            long nowMillis
    ) {
        if (skill.flySpeed > 0) {
            double destX = (target != null && skill.releaseType == 2) ? target.getX() : castX;
            double destY = (target != null && skill.releaseType == 2) ? target.getY() : castY;
            double dist = MapWorldEngine.dist(caster.getX(), caster.getY(), destX, destY);
            int flyMs = (int) Math.max(80L, Math.min(2000L, Math.round((dist / skill.flySpeed) * 1000.0)));
            int targetId = target != null ? target.getEntityId() : 0;

            scene.getModAoi().sendToAoi(caster, MapSkillEffectPush.newBuilder()
                    .setKind(SkillEffectKind.FxProjectile)
                    .setCasterId(caster.getEntityId())
                    .setSkillId(skill.id)
                    .setTargetEntityId(targetId)
                    .setFromX((int) Math.round(caster.getX()))
                    .setFromY((int) Math.round(caster.getY()))
                    .setToX((int) Math.round(destX))
                    .setToY((int) Math.round(destY))
                    .setDurationMs(flyMs)
                    .build());

            int casterEntityId = caster.getEntityId();
            long hitAt = nowMillis + flyMs;
            scene.getScheduler().scheduleAt(hitAt, () -> {
                MapEntityBase currentCaster = scene.getModObjs().getEntity(casterEntityId);
                if (currentCaster == null) {
                    return;
                }
                MapEntityBase currentTarget = targetId > 0 ? scene.getModObjs().getEntity(targetId) : null;
                double hitX = (currentTarget != null && skill.releaseType == 2) ? currentTarget.getX() : destX;
                double hitY = (currentTarget != null && skill.releaseType == 2) ? currentTarget.getY() : destY;
                settleSkillImpact(scene, currentCaster, skill, currentTarget, hitX, hitY, hitAt);
            });
            return;
        }

        settleSkillImpact(scene, caster, skill, target, castX, castY, nowMillis);
    }

    private void scheduleChannelTick(
            MapWorldEngine scene,
            int casterEntityId,
            SkillConfig skill,
            int lockedTargetId,
            double castX,
            double castY,
            long tickAt,
            long channelEndAt
    ) {
        if (tickAt > channelEndAt) {
            return;
        }
        MapEntityBase casterRef = scene.getModObjs().getEntity(casterEntityId);
        if (casterRef == null || !casterRef.getSkillState().isActiveCastChanneling()) {
            return;
        }
        long taskId = scene.getScheduler().scheduleAt(tickAt, () -> {
            MapEntityBase currentCaster = scene.getModObjs().getEntity(casterEntityId);
            if (currentCaster == null || currentCaster.isDead() || !currentCaster.getSkillState().isActiveCastChanneling()) {
                return;
            }
            MapEntityBase currentTarget = lockedTargetId > 0 ? scene.getModObjs().getEntity(lockedTargetId) : null;
            double dirX = (currentTarget != null && !currentTarget.isDead()) ? currentTarget.getX() : castX;
            double dirY = (currentTarget != null && !currentTarget.isDead()) ? currentTarget.getY() : castY;

            List<SkillHitEffect> hits = new ArrayList<>();
            List<MapEntityBase> targets = targetSelector.selectTargets(scene, currentCaster, skill, currentTarget, dirX, dirY);
            for (MapEntityBase t : targets) {
                EffectContext targetCtx = EffectContext.forSkill(
                        scene, currentCaster, t, currentTarget, skill.id, dirX, dirY, tickAt, hits
                );
                scene.getModCombat().getEffectEngine().executeList(targetCtx, skill.targetEffects, null);
                applyBuffList(scene, currentCaster, t, skill.targetBuffs, tickAt, hits);
            }
            if (!hits.isEmpty()) {
                scene.getModAoi().sendToAoi(currentCaster, MapSkillTickPush.newBuilder()
                        .setCasterId(currentCaster.getEntityId())
                        .setSkillId(skill.id)
                        .setX((int) Math.round(dirX))
                        .setY((int) Math.round(dirY))
                        .addAllHits(hits)
                        .build());
            }
            scene.getModBuff().flushDirtySyncs();
            scheduleChannelTick(scene, casterEntityId, skill, lockedTargetId, dirX, dirY, tickAt + skill.channelTickMs, channelEndAt);
        });
        casterRef.getSkillState().setActiveCastTaskId(taskId);
    }

    /*
     功能：命中结算阶段（固定顺序：selfEffects -> selfBuffs -> 几何选目标 -> targetEffects -> targetBuffs -> 广播）。
     */
    private void settleSkillImpact(
            MapWorldEngine scene,
            MapEntityBase caster,
            SkillConfig skill,
            MapEntityBase lockedTarget,
            double castX,
            double castY,
            long nowMillis
    ) {
        List<SkillHitEffect> hits = new ArrayList<>();

        // 1. 先执行 selfEffects 与 selfBuffs（如野蛮冲撞瞬移、影袭冲锋+霸体、断头斩击杀监听）
        if (!skill.selfEffects.isEmpty()) {
            EffectContext selfCtx = EffectContext.forSkill(
                    scene, caster, caster, lockedTarget, skill.id, castX, castY, nowMillis, hits
            );
            scene.getModCombat().getEffectEngine().executeList(selfCtx, skill.selfEffects, null);
        }
        applyBuffList(scene, caster, caster, skill.selfBuffs, nowMillis, hits);

        // 2. 执行几何选目标并对每个命中目标依次执行 targetEffects 与 targetBuffs
        double effectiveCastX = (skill.releaseType == 3 && skill.selfEffects.contains(115)) ? caster.getX() : castX;
        double effectiveCastY = (skill.releaseType == 3 && skill.selfEffects.contains(115)) ? caster.getY() : castY;
        if (!skill.targetEffects.isEmpty() || !skill.targetBuffs.isEmpty()) {
            List<MapEntityBase> targets = targetSelector.selectTargets(scene, caster, skill, lockedTarget, effectiveCastX, effectiveCastY);
            for (MapEntityBase target : targets) {
                EffectContext targetCtx = EffectContext.forSkill(
                        scene, caster, target, lockedTarget, skill.id, effectiveCastX, effectiveCastY, nowMillis, hits
                );
                scene.getModCombat().getEffectEngine().executeList(targetCtx, skill.targetEffects, null);
                applyBuffList(scene, caster, target, skill.targetBuffs, nowMillis, hits);
            }
        }

        // 3. 向 AOI 视野广播命中结算明细并刷新脏 Buff/属性推送
        scene.getModAoi().sendToAoi(caster, MapSkillCastPush.newBuilder()
                .setCasterId(caster.getEntityId())
                .setSkillId(skill.id)
                .setTargetEntityId(lockedTarget != null ? lockedTarget.getEntityId() : 0)
                .setX((int) Math.round(effectiveCastX))
                .setY((int) Math.round(effectiveCastY))
                .setDirX((int) Math.round(castX))
                .setDirY((int) Math.round(castY))
                .setActionTimeMs(skill.actionTimeMs)
                .setIsHit(true)
                .addAllHits(hits)
                .build());
        scene.getModBuff().flushDirtySyncs();
    }

    private static void applyBuffList(
            MapWorldEngine scene,
            MapEntityBase caster,
            MapEntityBase target,
            List<Integer> buffIds,
            long nowMillis,
            List<SkillHitEffect> hits
    ) {
        if (buffIds == null || buffIds.isEmpty() || target == null || target.isDead()) {
            return;
        }
        for (int buffId : buffIds) {
            BuffAddResult result = target.getBuffs().addBuff(scene, caster, buffId, 1, 0, nowMillis, 0, hits);
            if (result == BuffAddResult.IMMUNE) {
                hits.add(SkillHitEffect.newBuilder()
                        .setTargetEntityId(target.getEntityId())
                        .setIsImmune(true)
                        .setHpAfter(target.getHp())
                        .setSourceEntityId(caster.getEntityId())
                        .build());
            }
        }
    }
}
