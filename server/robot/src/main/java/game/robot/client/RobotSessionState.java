package game.robot.client;

import java.util.concurrent.atomic.AtomicBoolean;

/*
 功能：单个传奇 MMO 压测机器人运行期状态（账号、区服、角色、地图实体坐标与目标怪物）。
 */
public final class RobotSessionState {
    private final String loginName;
    private final int heroId;
    private volatile int sectorId = 1;
    private volatile long roleId;
    private volatile boolean loggedIn;
    private volatile boolean inMap;
    private volatile int mapId = 1;
    private volatile int meEntityId;
    private volatile int x = 1000;
    private volatile int y = 1000;
    private volatile int nearestMonsterEntityId;
    private volatile int nearestMonsterX;
    private volatile int nearestMonsterY;
    private final AtomicBoolean actionInFlight = new AtomicBoolean(false);

    public RobotSessionState(String loginName, int heroId) {
        this.loginName = loginName;
        this.heroId = heroId;
    }

    public String getLoginName() {
        return loginName;
    }

    public int getHeroId() {
        return heroId;
    }

    public int getSectorId() {
        return sectorId;
    }

    public void setSectorId(int sectorId) {
        this.sectorId = sectorId;
    }

    public long getRoleId() {
        return roleId;
    }

    public void setRoleId(long roleId) {
        this.roleId = roleId;
    }

    public boolean isLoggedIn() {
        return loggedIn;
    }

    public void setLoggedIn(boolean loggedIn) {
        this.loggedIn = loggedIn;
    }

    public boolean isInMap() {
        return inMap;
    }

    public void setInMap(boolean inMap) {
        this.inMap = inMap;
    }

    public int getMapId() {
        return mapId;
    }

    public void setMapId(int mapId) {
        this.mapId = mapId;
    }

    public int getMeEntityId() {
        return meEntityId;
    }

    public void setMeEntityId(int meEntityId) {
        this.meEntityId = meEntityId;
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public int getNearestMonsterEntityId() {
        return nearestMonsterEntityId;
    }

    public int getNearestMonsterX() {
        return nearestMonsterX;
    }

    public int getNearestMonsterY() {
        return nearestMonsterY;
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
