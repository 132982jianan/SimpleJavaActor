package game.common.modules.account.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;
import game.proto.SectorInfo;

/*
 功能：账号与 1~10 服区服配置模块。
 */
public final class AccountConfigModule implements IConfigModule {
    private static volatile int serverCount = 10;
    private static volatile int maxRolesPerAccount = 3;
    private static volatile SectorInfo defaultSector = SectorInfo.newBuilder()
            .setSectorId(1)
            .setSectorName("1服")
            .setStatus(1)
            .build();

    public static int getServerCount() {
        return serverCount;
    }

    public static int getMaxRolesPerAccount() {
        return maxRolesPerAccount;
    }

    public static String formatSectorName(int sectorId) {
        return sectorId + "服";
    }

    public static SectorInfo getDefaultSector() {
        return defaultSector;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig globalConfig = tables.getTbGlobalConfig().data();
        int serverCountTmp = globalConfig.serverCount;
        int maxRolesTmp = globalConfig.maxRolesPerAccount;
        int sectorIdTmp = globalConfig.defaultSectorId;
        String sectorNameTmp = globalConfig.defaultSectorName;
        if (serverCountTmp <= 0 || maxRolesTmp <= 0 || sectorIdTmp <= 0
                || sectorNameTmp == null || sectorNameTmp.isBlank()) {
            throw new IllegalArgumentException("区服全局配置非法: serverCount=" + serverCountTmp);
        }
        serverCount = serverCountTmp;
        maxRolesPerAccount = maxRolesTmp;
        defaultSector = SectorInfo.newBuilder()
                .setSectorId(sectorIdTmp)
                .setSectorName(sectorNameTmp)
                .setStatus(1)
                .build();
    }
}
