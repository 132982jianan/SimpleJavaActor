package game.common.mapengine;

/*
 功能：持续性 AOE 技能区域（战士烈火旋风 1004 跟随自身、法师火墙术 1104 定点火海、道士群体施毒术 1204 定点毒雾）。
 */
public final class ActiveDotZone {
    private final int casterEntityId;
    private final int skillId;
    private final boolean followCaster;
    private final double fixedX;
    private final double fixedY;
    private final int radius;
    private final int baseDamage;
    private int remainingTicks;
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
