package game.insight.modules.gameTime.manager;

import game.common.modules.gameTime.GameTimeService;
import game.common.modules.gameTime.model.UpdateGameTimeResponse;
import game.common.service.IService;
import game.common.time.GameClock;
import game.insight.modules.gameTime.model.GameTimeResponse;
import game.insight.modules.gameTime.model.UpdateGameTimeRequest;
import java.util.List;

/*
 功能：Insight 分布式逻辑时间运维管理器，经 SingletonFactory 调用公共 GameTimeService。
 */
public final class InsightTimeManager implements IService {
    // 推进或重置全集群分布式逻辑时间偏移并广播各节点同步
    private GameTimeService gameTimeService;

    @Override
    public void onInit() {
        gameTimeService = GameTimeService.getIns();
    }

    /*
     功能：获取当前集群逻辑时间与偏移快照。
     */
    public GameTimeResponse getGameTime() {
        return new GameTimeResponse(
                GameClock.systemNowMillis(),
                GameClock.nowMillis(),
                GameClock.gmTimeOffsetMillis(),
                GameClock.currentDayKey()
        );
    }

    /*
     功能：根据运维指令执行分布式时间推进或重置。
     */
    public UpdateGameTimeResponse updateGameTime(UpdateGameTimeRequest req) {
        // 1. 校验请求及操作类型非空并归一化为大写指令
        if (req == null || req.operation() == null || req.operation().isBlank()) {
            return buildInvalidTimeResponse("operation 不能为空");
        }
        String op = req.operation().trim().toUpperCase();

        // 2. 按指定操作计算目标时间戳并分发至 GameTimeService 执行推进或重置
        return switch (op) {
            case "SET" -> {
                Long targetTimeMillis = req.targetTimeMillis();
                if (targetTimeMillis == null || targetTimeMillis <= 0L) {
                    yield buildInvalidTimeResponse("SET 操作必须传入合法的 targetTimeMillis");
                }
                yield gameTimeService.advanceToTargetMillis(targetTimeMillis);
            }
            case "ADD_HOURS" -> {
                long hours = req.deltaHours() != null ? req.deltaHours() : 0L;
                if (hours <= 0L) {
                    yield buildInvalidTimeResponse("ADD_HOURS 操作必须传入大于 0 的小时数");
                }
                long targetTimeMillis = GameClock.nowMillis() + hours * 3_600_000L;
                yield gameTimeService.advanceToTargetMillis(targetTimeMillis);
            }
            case "NEXT_DAY" -> {
                long targetTimeMillis = GameClock.nextDayStartMillis() + 1_000L;
                yield gameTimeService.advanceToTargetMillis(targetTimeMillis);
            }
            case "NEXT_WEEK" -> {
                long targetTimeMillis = GameClock.nextWeekStartMillis() + 1_000L;
                yield gameTimeService.advanceToTargetMillis(targetTimeMillis);
            }
            case "RESET" -> gameTimeService.resetToSystemTime();
            default -> buildInvalidTimeResponse("不支持的操作类型: " + req.operation());
        };
    }

    private UpdateGameTimeResponse buildInvalidTimeResponse(String message) {
        return new UpdateGameTimeResponse(
                false,
                message,
                GameClock.systemNowMillis(),
                GameClock.nowMillis(),
                GameClock.gmTimeOffsetMillis(),
                GameClock.currentDayKey(),
                List.of()
        );
    }
}
