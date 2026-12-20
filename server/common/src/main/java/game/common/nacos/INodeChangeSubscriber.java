package game.common.nacos;

/*
 功能：Nacos 节点变更订阅回调接口。
 */
@FunctionalInterface
public interface INodeChangeSubscriber {
    void onNodesChanged(NodeKind kind);
}
