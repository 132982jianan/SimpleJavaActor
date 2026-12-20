package game.common.modules.account.config;

import game.common.modules.config.model.IConfigModule;
import game.common.xls.GlobalConfig;
import game.common.xls.Tables;
import game.proto.SectorInfo;

/*
 功能：账号选服默认区服配置模块（固定 1 服）。
 */
public final class AccountConfigModule implements IConfigModule {
    private static volatile SectorInfo defaultSector = SectorInfo.newBuilder()
            .setSectorId(1)
            .setSectorName("1服")
            .setStatus(1)
            .build();

    public static SectorInfo getDefaultSector() {
        return defaultSector;
    }

    @Override
    public void loadConfig(Tables tables) {
        GlobalConfig globalConfig = tables.getTbGlobalConfig().data();
        int sectorIdTmp = globalConfig.defaultSectorId;
        String sectorNameTmp = globalConfig.defaultSectorName;
        if (sectorIdTmp <= 0 || sectorNameTmp == null || sectorNameTmp.isBlank()) {
            throw new IllegalArgumentException("默认区服配置非法: sectorId=" + sectorIdTmp + ", name=" + sectorNameTmp);
        }
        defaultSector = SectorInfo.newBuilder()
                .setSectorId(sectorIdTmp)
                .setSectorName(sectorNameTmp)
                .setStatus(1)
                .build();
    }
}
