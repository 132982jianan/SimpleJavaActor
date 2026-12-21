package game.common.modules.player.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;

/*
 功能：玩家基础成长与复活常量配置模块。
 */
public final class PlayerConfigModule implements IConfigModule {
    private static volatile long initGold = 200L;
    private static volatile int bagCapacity = 16;
    private static volatile int respawnCooldownSec = 5;
    private static volatile long respawnInPlaceGold = 50L;
    private static volatile int teamMaxMembers = 4;

    public static long getInitGold() {
        return initGold;
    }

    public static int getBagCapacity() {
        return bagCapacity;
    }

    public static int getRespawnCooldownSec() {
        return respawnCooldownSec;
    }

    public static long getRespawnInPlaceGold() {
        return respawnInPlaceGold;
    }

    public static int getTeamMaxMembers() {
        return teamMaxMembers;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig global = tables.getTbGlobalConfig().data();
        if (global.initGold < 0 || global.bagCapacity <= 0 || global.teamMaxMembers <= 0) {
            throw new IllegalArgumentException("PlayerConfigModule 配置非法");
        }
        initGold = global.initGold;
        bagCapacity = global.bagCapacity;
        respawnCooldownSec = Math.max(1, global.respawnCooldownSec);
        respawnInPlaceGold = Math.max(0L, global.respawnInPlaceGold);
        teamMaxMembers = global.teamMaxMembers;
    }
}
