package game.common.nacos;

/*
 功能：同类型节点的自增编号值对象（从 1 开始）。
 */
public record NodeId(int id) implements Comparable<NodeId> {
    public NodeId {
        if (id <= 0) {
            throw new IllegalArgumentException("NodeId 必须大于 0: " + id);
        }
    }

    @Override
    public int compareTo(NodeId other) {
        return Integer.compare(this.id, other.id);
    }

    @Override
    public String toString() {
        return String.valueOf(id);
    }
}
