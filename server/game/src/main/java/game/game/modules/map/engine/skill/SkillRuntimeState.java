package game.game.modules.map.engine.skill;

import game.common.modules.combat.config.CombatConfigModule;
import game.common.xls.SkillConfig;
import game.proto.SkillRuntimeInfo;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

/*
 功能：实体技能运行态管理（冷却时间、多充能层数与逐层恢复、连招窗口状态、前摇/引导活跃句柄）。
 */
public final class SkillRuntimeState {
    @Getter
    public static final class ChargeState {
        private int charges;
        private long nextRecoverAtMillis;

        public ChargeState(int maxCharges) {
            this.charges = Math.max(1, maxCharges);
            this.nextRecoverAtMillis = 0L;
        }
    }

    @Getter
    @AllArgsConstructor
    public static final class ComboState {
        private final int nextSkillId;
        private final long expireAtMillis;
    }

    // 技能 ID -> 冷却结束时间戳（毫秒）
    private final Map<Integer, Long> skillId2CdEndMillisMap = new HashMap<>();
    // 技能 ID -> 多充能状态
    private final Map<Integer, ChargeState> skillId2ChargeMap = new HashMap<>();
    // 基础技能 ID -> 连招下一段状态
    private final Map<Integer, ComboState> baseSkillId2ComboMap = new HashMap<>();

    // 公共冷却结束时间戳
    @Getter
    @Setter
    private long gcdEndMillis;

    // 当前正在进行的前摇或引导信息
    @Getter
    private int activeCastSkillId;
    @Getter
    private boolean activeCastChanneling;
    @Getter
    private boolean activeInterruptByMove;
    @Getter
    private boolean activeInterruptByControl;
    @Getter
    @Setter
    private long activeCastTaskId;
    @Getter
    private long activeChannelEndTaskId;

    public long getSkillCdEnd(int skillId) {
        return skillId2CdEndMillisMap.getOrDefault(skillId, 0L);
    }

    public void setSkillCdEnd(int skillId, long cdEndMillis) {
        skillId2CdEndMillisMap.put(skillId, cdEndMillis);
    }

    /*
     功能：刷新并返回多充能技能当前可用层数（自动补齐已到期的逐层充能）。
     */
    public ChargeState refreshCharges(SkillConfig skill, long nowMillis, int cdrPct) {
        int maxCharges = Math.max(1, skill.maxCharges);
        ChargeState state = skillId2ChargeMap.computeIfAbsent(skill.id, ignored -> new ChargeState(maxCharges));
        long recoverInterval = computeEffectiveDuration(skill.chargeRecoverMs, cdrPct);
        if (recoverInterval <= 0L) {
            state.charges = maxCharges;
            state.nextRecoverAtMillis = 0L;
            return state;
        }
        while (state.charges < maxCharges && state.nextRecoverAtMillis > 0L && nowMillis >= state.nextRecoverAtMillis) {
            state.charges++;
            if (state.charges >= maxCharges) {
                state.nextRecoverAtMillis = 0L;
            } else {
                state.nextRecoverAtMillis += recoverInterval;
            }
        }
        return state;
    }

    /*
     功能：消耗 1 层充能并在未满层时启动下一层充能恢复计时。
     */
    public ChargeState consumeCharge(SkillConfig skill, long nowMillis, int cdrPct) {
        ChargeState state = refreshCharges(skill, nowMillis, cdrPct);
        int maxCharges = Math.max(1, skill.maxCharges);
        if (state.charges > 0) {
            state.charges--;
        }
        if (state.charges < maxCharges && state.nextRecoverAtMillis <= 0L) {
            long recoverInterval = computeEffectiveDuration(skill.chargeRecoverMs, cdrPct);
            state.nextRecoverAtMillis = nowMillis + Math.max(100L, recoverInterval);
        }
        return state;
    }

    /*
     功能：解析基础技能 ID 当前处于哪个连招段（窗口未过期返回下一段 ID，否则返回基础 ID）。
     */
    public int resolveComboSkillId(int baseSkillId, long nowMillis) {
        ComboState combo = baseSkillId2ComboMap.get(baseSkillId);
        if (combo == null) {
            return baseSkillId;
        }
        if (nowMillis > combo.getExpireAtMillis()) {
            baseSkillId2ComboMap.remove(baseSkillId);
            return baseSkillId;
        }
        return combo.getNextSkillId();
    }

    /*
     功能：施放某段技能后推进连招窗口（有下一段则开启窗口，最后一段则重置）。
     */
    public ComboState advanceCombo(int baseSkillId, SkillConfig castSkill, long nowMillis) {
        if (castSkill.comboNextSkillId > 0 && castSkill.comboWindowMs > 0) {
            ComboState next = new ComboState(castSkill.comboNextSkillId, nowMillis + castSkill.comboWindowMs);
            baseSkillId2ComboMap.put(baseSkillId, next);
            return next;
        }
        baseSkillId2ComboMap.remove(baseSkillId);
        return null;
    }

    /*
     功能：缩减或刷新技能冷却，并补充 1 层充能，返回发生变化的技能运行态列表供前端刷新冷却遮罩。
     */
    public List<SkillRuntimeInfo> reduceCooldown(
            boolean allSkills,
            int targetSkillId,
            int reduceMs,
            int reducePct,
            long nowMillis,
            int cdrPct
    ) {
        List<SkillRuntimeInfo> changed = new ArrayList<>();
        if (allSkills) {
            for (var entry : new ArrayList<>(skillId2CdEndMillisMap.entrySet())) {
                SkillRuntimeInfo info = applyReduceToOne(entry.getKey(), reduceMs, reducePct, nowMillis, cdrPct);
                if (info != null) {
                    changed.add(info);
                }
            }
            for (int skillId : new ArrayList<>(skillId2ChargeMap.keySet())) {
                if (!skillId2CdEndMillisMap.containsKey(skillId)) {
                    SkillRuntimeInfo info = applyReduceToOne(skillId, reduceMs, reducePct, nowMillis, cdrPct);
                    if (info != null) {
                        changed.add(info);
                    }
                }
            }
        } else if (targetSkillId > 0) {
            SkillRuntimeInfo info = applyReduceToOne(targetSkillId, reduceMs, reducePct, nowMillis, cdrPct);
            if (info != null) {
                changed.add(info);
            }
        }
        return changed;
    }

    private SkillRuntimeInfo applyReduceToOne(int skillId, int reduceMs, int reducePct, long nowMillis, int cdrPct) {
        SkillConfig skill = CombatConfigModule.getSkill(skillId);
        boolean modified = false;
        long cdEnd = skillId2CdEndMillisMap.getOrDefault(skillId, 0L);
        if (cdEnd > nowMillis) {
            long remain = cdEnd - nowMillis;
            long reduced = remain;
            if (reducePct >= 1000) {
                reduced = 0L;
            } else {
                if (reducePct > 0) {
                    reduced = Math.max(0L, reduced - (reduced * reducePct) / 1000L);
                }
                if (reduceMs > 0) {
                    reduced = Math.max(0L, reduced - reduceMs);
                }
            }
            cdEnd = reduced > 0L ? nowMillis + reduced : 0L;
            skillId2CdEndMillisMap.put(skillId, cdEnd);
            modified = true;
        }

        int charges = 0;
        long recoverEnd = 0L;
        if (skill != null && skill.maxCharges > 1) {
            ChargeState cs = refreshCharges(skill, nowMillis, cdrPct);
            if (cs.charges < skill.maxCharges) {
                cs.charges = Math.min(skill.maxCharges, cs.charges + 1);
                if (cs.charges >= skill.maxCharges) {
                    cs.nextRecoverAtMillis = 0L;
                }
                modified = true;
            }
            charges = cs.charges;
            recoverEnd = cs.nextRecoverAtMillis;
        }
        if (!modified) {
            return null;
        }
        return SkillRuntimeInfo.newBuilder()
                .setSkillId(skillId)
                .setCdEndMillis(cdEnd)
                .setCharges(charges)
                .setChargeRecoverEndMillis(recoverEnd)
                .build();
    }

    /*
     功能：清空全部冷却、补满所有充能并重置连招（GM 重置技能 CD 使用）。
     */
    public void resetAll() {
        skillId2CdEndMillisMap.clear();
        skillId2ChargeMap.clear();
        baseSkillId2ComboMap.clear();
        gcdEndMillis = 0L;
    }

    public boolean isBusyCasting() {
        return activeCastSkillId > 0;
    }

    public void startActiveCast(
            int skillId,
            boolean channeling,
            boolean interruptByMove,
            boolean interruptByControl,
            long castTaskId,
            long channelEndTaskId
    ) {
        this.activeCastSkillId = skillId;
        this.activeCastChanneling = channeling;
        this.activeInterruptByMove = interruptByMove;
        this.activeInterruptByControl = interruptByControl;
        this.activeCastTaskId = castTaskId;
        this.activeChannelEndTaskId = channelEndTaskId;
    }

    public void clearActiveCast() {
        this.activeCastSkillId = 0;
        this.activeCastChanneling = false;
        this.activeInterruptByMove = false;
        this.activeInterruptByControl = false;
        this.activeCastTaskId = 0L;
        this.activeChannelEndTaskId = 0L;
    }

    public static long computeEffectiveDuration(int baseMs, int cdrPct) {
        if (baseMs <= 0) {
            return 0L;
        }
        int effectiveCdr = Math.max(0, Math.min(500, cdrPct));
        return Math.max(0L, (baseMs * (1000L - effectiveCdr)) / 1000L);
    }
}
