package game.game.modules.map.engine.skill;

import game.common.modules.combat.config.NumericType;
import game.common.xls.SkillConfig;
import game.game.modules.map.engine.MapEntityBase;
import game.game.modules.map.engine.MapPlayerEntity;
import game.game.modules.map.engine.MapWorldEngine;
import game.proto.ErrorCode;
import game.proto.MapEntityType;

/*
 功能：施法前置条件校验器（校验存活/控场/引导占用/技能拥有/冷却/充能/蓝血消耗/目标阵营/射程与比奇安全区禁 PK）。
 */
public final class SkillConditionChecker {
    public record CheckResult(
            ErrorCode code,
            long cdEndMillis,
            MapEntityBase resolvedTarget,
            double castX,
            double castY
    ) {
        public boolean isOk() {
            return code == ErrorCode.ErrOk;
        }
    }

    /*
     功能：校验玩家释放指定技能的全部前置条件并解析最终目标与落点。
     */
    public CheckResult checkPlayerCast(
            MapWorldEngine scene,
            MapPlayerEntity caster,
            int baseSkillId,
            SkillConfig castSkill,
            int targetEntityId,
            int rawX,
            int rawY,
            long nowMillis
    ) {
        // 1. 存活、引导/前摇占用与控场状态校验
        if (caster.isDead()) {
            return fail(ErrorCode.MapRoleDead);
        }
        if (caster.getSkillState().isBusyCasting()) {
            return fail(ErrorCode.MapSkillChanneling);
        }
        if (caster.isStunned() && !castSkill.allowInStun) {
            return fail(ErrorCode.MapRoleStunned);
        }
        if (caster.isSilenced() && castSkill.category != 1 && !castSkill.allowInSilence) {
            return fail(ErrorCode.MapRoleSilenced);
        }
        if (caster.isDisarmed() && castSkill.category == 1) {
            return fail(ErrorCode.MapRoleDisarmed);
        }

        // 2. 技能拥有权、非被动校验、冷却与多充能校验
        if (castSkill.category == 3 || castSkill.category == 4) {
            return fail(ErrorCode.ErrInvalidParam);
        }
        if (!caster.hasSkillAvailable(baseSkillId)) {
            return fail(ErrorCode.SkillNotUnlocked);
        }

        int cdrPct = caster.getNumeric().getFinal(NumericType.CDR_PCT);
        if (castSkill.maxCharges > 1) {
            SkillRuntimeState.ChargeState cs = caster.getSkillState().refreshCharges(castSkill, nowMillis, cdrPct);
            if (cs.getCharges() <= 0) {
                return new CheckResult(ErrorCode.MapSkillNoCharges, cs.getNextRecoverAtMillis(), null, 0, 0);
            }
        } else if (castSkill.category != 5) {
            long cdEnd = caster.getSkillState().getSkillCdEnd(baseSkillId);
            if (cdEnd > nowMillis) {
                return new CheckResult(ErrorCode.MapSkillOnCooldown, cdEnd, null, 0, 0);
            }
        }
        if (castSkill.gcdMs > 0 && caster.getSkillState().getGcdEndMillis() > nowMillis) {
            return new CheckResult(ErrorCode.MapSkillOnCooldown, caster.getSkillState().getGcdEndMillis(), null, 0, 0);
        }

        // 3. 蓝量与耗血校验
        if (caster.getMp() < castSkill.mpCost) {
            return fail(ErrorCode.MapMpNotEnough);
        }
        if (castSkill.hpCostPct > 0) {
            int hpCost = Math.max(1, (caster.getHpMax() * castSkill.hpCostPct) / 1000);
            if (caster.getHp() <= hpCost) {
                return fail(ErrorCode.ErrInvalidParam);
            }
        }

        // 4. 按 releaseType 解析目标、校验阵营/比奇安全区禁 PK 与施法距离
        int rangeBonus = caster.getNumeric().getFinal(NumericType.CAST_RANGE_ADD);
        int effectiveRange = castSkill.castRange > 0 ? castSkill.castRange + rangeBonus : 0;
        MapEntityBase target = targetEntityId > 0 ? scene.getModObjs().getEntity(targetEntityId) : null;
        double castX = rawX > 0 ? scene.getModAoi().clampX(rawX) : caster.getX();
        double castY = rawY > 0 ? scene.getModAoi().clampY(rawY) : caster.getY();

        if (castSkill.releaseType == 1) {
            // 自身瞬发
            return new CheckResult(ErrorCode.ErrOk, 0L, caster, caster.getX(), caster.getY());
        }
        if (castSkill.releaseType == 2) {
            // 锁定单体目标（友方技能无目标或选中敌人时自动回退到自己）
            if (castSkill.targetFaction == 2 || castSkill.targetFaction == 3) {
                if (target == null || target.isDead() || target.getType() == MapEntityType.EntityDropItem
                        || scene.getModCombat().isHostile(caster, target)) {
                    target = caster;
                }
                if (target != caster && effectiveRange > 0
                        && MapWorldEngine.dist(caster.getX(), caster.getY(), target.getX(), target.getY()) > effectiveRange + 80) {
                    return fail(ErrorCode.MapSkillOutOfRange);
                }
                return new CheckResult(ErrorCode.ErrOk, 0L, target, target.getX(), target.getY());
            }
            if (target == null || target.isDead() || target.getType() == MapEntityType.EntityDropItem) {
                return fail(ErrorCode.ErrInvalidParam);
            }
            if (!scene.getModCombat().isHostile(caster, target)) {
                return fail(ErrorCode.ErrInvalidParam);
            }
            if (target.getType() == MapEntityType.EntityPlayer && scene.getModCombat().isPkBlockedBySafeZone(caster, target)) {
                return fail(ErrorCode.MapSafeZoneNoPk);
            }
            if (effectiveRange > 0
                    && MapWorldEngine.dist(caster.getX(), caster.getY(), target.getX(), target.getY()) > effectiveRange + 80) {
                return fail(ErrorCode.MapSkillOutOfRange);
            }
            return new CheckResult(ErrorCode.ErrOk, 0L, target, target.getX(), target.getY());
        }
        if (castSkill.releaseType == 3) {
            // 地面坐标点
            if (effectiveRange > 0
                    && MapWorldEngine.dist(caster.getX(), caster.getY(), castX, castY) > effectiveRange + 100) {
                return fail(ErrorCode.MapSkillOutOfRange);
            }
            return new CheckResult(ErrorCode.ErrOk, 0L, target, castX, castY);
        }
        // releaseType == 4 方向向量：优先朝锁定目标方向，否则朝鼠标落点方向
        if (target != null && !target.isDead() && target != caster) {
            castX = target.getX();
            castY = target.getY();
        }
        return new CheckResult(ErrorCode.ErrOk, 0L, target, castX, castY);
    }

    private static CheckResult fail(ErrorCode code) {
        return new CheckResult(code, 0L, null, 0.0, 0.0);
    }
}
