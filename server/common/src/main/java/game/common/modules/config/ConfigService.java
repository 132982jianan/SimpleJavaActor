package game.common.modules.config;

import game.common.modules.config.manager.ConfigManager;
import game.common.service.EServiceOrder;
import game.common.service.IService;
import game.common.service.SingletonFactory;

/*
 功能：全局策划配置领域服务唯一入口，委托 ConfigManager 管理启动加载与全集群热重载。
 */
public final class ConfigService implements IService {
    // 执行全套 Luban 策划配置表的启动加载与失败回滚热重载
    private ConfigManager configManager;

    public static ConfigService getIns() {
        return SingletonFactory.getInst(ConfigService.class);
    }

    @Override
    public EServiceOrder getOrder() {
        return EServiceOrder.CONFIG_SERVICE;
    }

    @Override
    public void onInit() {
        configManager = SingletonFactory.getInst(ConfigManager.class);
    }

    /*
     功能：启动期加载全套 Luban 策划配置表。
     */
    public void load() {
        configManager.load();
    }

    /*
     功能：热重载全套 Luban 策划配置表（校验失败自动回滚）。
     */
    public void reload() {
        configManager.reload();
    }
}
