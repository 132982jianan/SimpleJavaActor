package game.robot.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：Portal 区服列表单条区服信息 JSON 模型。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PortalServerItem(
        int sectorId,
        String sectorName,
        String ip,
        int wsPort,
        boolean online,
        String statusText
) {
}
