package game.insight.modules.gameTime.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：Insight 调整分布式时间请求数据模型（operation: SET | ADD_HOURS | NEXT_DAY | NEXT_WEEK | RESET）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UpdateGameTimeRequest(
        String operation,
        Long targetTimeMillis,
        Long deltaHours
) {
}
