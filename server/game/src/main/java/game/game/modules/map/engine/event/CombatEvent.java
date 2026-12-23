package game.game.modules.map.engine.event;

import game.game.modules.map.engine.MapEntityBase;
import game.proto.SkillHitEffect;
import java.util.List;
import lombok.Getter;

/*
 功能：场景内同步战斗事件上下文（携带伤害来源/受击者/技能 ID/递归深度，并支持 ON_BEFORE_FATAL 致死拦截）。
 */
@Getter
public final class CombatEvent {
    private final CombatEventType type;
    private final MapEntityBase source;
    private final MapEntityBase target;
    private final int skillId;
    private final int damage;
    private final boolean crit;
    private final boolean reflect;
    private final int chainDepth;
    private final long nowMillis;
    private final List<SkillHitEffect> outHits;
    private boolean fatalPrevented;

    public CombatEvent(
            CombatEventType type,
            MapEntityBase source,
            MapEntityBase target,
            int skillId,
            int damage,
            boolean crit,
            boolean reflect,
            int chainDepth,
            long nowMillis,
            List<SkillHitEffect> outHits
    ) {
        this.type = type;
        this.source = source;
        this.target = target;
        this.skillId = skillId;
        this.damage = damage;
        this.crit = crit;
        this.reflect = reflect;
        this.chainDepth = chainDepth;
        this.nowMillis = nowMillis;
        this.outHits = outHits;
    }

    public void preventFatal() {
        this.fatalPrevented = true;
    }
}
