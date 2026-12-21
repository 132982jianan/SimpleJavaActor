package game.robot.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/*
 功能：Portal 节点 GET /servers 返回的 1服~10服区服列表 JSON 模型。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PortalServerListReply(
        List<PortalServerItem> servers,
        boolean crossReady
) {
}
