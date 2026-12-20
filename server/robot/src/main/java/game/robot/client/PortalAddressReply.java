package game.robot.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/*
 功能：Portal 节点 GET /game 返回的 Game 接入地址 JSON 模型。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PortalAddressReply(String ip, int port) {
}
