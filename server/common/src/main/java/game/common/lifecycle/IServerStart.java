package game.common.lifecycle;

import game.common.nacos.GameServerType;
import game.common.nacos.NodeId;
import game.common.nacos.NodeKind;

/*
 功能：各类型节点启动类统一生命周期契约。
 */
public interface IServerStart {
    NodeKind getKind();

    void start(NodeId nodeId, GameServerType serverType);

    void stop();
}
