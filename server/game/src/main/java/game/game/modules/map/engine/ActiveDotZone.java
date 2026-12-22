package game.game.modules.map.engine;

/*
 功能：持续性 AOE 技能区域（战士烈火旋风 1004 跟随自身、法师火墙术 1104 定点火海、道士群体施毒术 1204 定点毒雾）。
 */
public final class ActiveDotZone {
    // 施法者场景实体 ID
    private final int casterEntityId;
    // 持续技能配置 ID（1004/1104/1204）
    private final int skillId;
    // 区域中心是否跟随施法者移动（旋风斩为 true，火墙/毒雾为 false）
    private final boolean followCaster;
    // 定点技能区域中心 X 坐标
    private final double fixedX;
    // 定点技能区域中心 Y 坐标
    private final double fixedY;
    // 持续技能伤害作用半径（像素）
    private final int radius;
    // 单跳基础伤害威力
    private final int baseDamage;
    // 剩余待结算跳伤次数
    private int remainingTicks;
    // 下一次跳伤触发时间戳（毫秒）
    private long nextTickMillis;

    public ActiveDotZone(
            int casterEntityId,
            int skillId,
            boolean followCaster,
            double fixedX,
            double fixedY,
            int radius,
            int baseDamage,
            int totalTicks,
            long firstTickMillis
    ) {
        this.casterEntityId = casterEntityId;
        this.skillId = skillId;
        this.followCaster = followCaster;
        this.fixedX = fixedX;
        this.fixedY = fixedY;
        this.radius = radius;
        this.baseDamage = baseDamage;
        this.remainingTicks = totalTicks;
        this.nextTickMillis = firstTickMillis;
    }

    public int getCasterEntityId() {
        return casterEntityId;
    }

    public int getSkillId() {
        return skillId;
    }

    public boolean isFollowCaster() {
        return followCaster;
    }

    public double getFixedX() {
        return fixedX;
    }

    public double getFixedY() {
        return fixedY;
    }

    public int getRadius() {
        return radius;
    }

    public int getBaseDamage() {
        return baseDamage;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }

    public long getNextTickMillis() {
        return nextTickMillis;
    }

    public void consumeTick(long intervalMillis) {
        remainingTicks--;
        nextTickMillis += intervalMillis;
    }
}
