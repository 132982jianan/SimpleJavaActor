package game.robot.client;

import java.util.concurrent.atomic.AtomicBoolean;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;

/*
 功能：单个传奇 MMO 压测机器人运行期状态（账号、区服、角色、地图实体坐标与目标怪物）。
 */
@Getter
public final class RobotSessionState {
    private final String loginName;
    private final int heroId;
    @Setter
    private volatile int sectorId = 1;
    @Setter
    private volatile long roleId;
    @Setter
    private volatile boolean loggedIn;
    @Setter
    private volatile boolean inMap;
    @Setter
    private volatile int mapId = 1;
    @Setter
    private volatile int meEntityId;
    @Setter
    private volatile int x = 1000;
    @Setter
    private volatile int y = 1000;
    private volatile int nearestMonsterEntityId;
    private volatile int nearestMonsterX;
    private volatile int nearestMonsterY;
    @Getter(AccessLevel.NONE)
    private final AtomicBoolean actionInFlight = new AtomicBoolean(false);

    public RobotSessionState(String loginName, int heroId) {
        this.loginName = loginName;
        this.heroId = heroId;
    }

    public void updateNearestMonster(int entityId, int mx, int my) {
        this.nearestMonsterEntityId = entityId;
        this.nearestMonsterX = mx;
        this.nearestMonsterY = my;
    }

    public void clearNearestMonster(int entityId) {
        if (this.nearestMonsterEntityId == entityId) {
            this.nearestMonsterEntityId = 0;
        }
    }

    public boolean tryMarkActionInFlight() {
        return actionInFlight.compareAndSet(false, true);
    }

    public void clearActionInFlight() {
        actionInFlight.set(false);
    }
}
