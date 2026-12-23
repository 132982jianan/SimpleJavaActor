package game.common.modules.id;

import game.common.context.NodeContext;
import game.common.db.DbGlobal;
import game.common.modules.id.model.IdGroup;
import game.common.modules.id.model.PlayerId;
import game.common.modules.id.model.SeqType;
import game.common.mongo.Db;
import game.common.mongo.GlobalDb;
import game.common.nacos.NodeInfo;
import game.common.service.IService;
import game.common.service.SingletonFactory;
import java.util.concurrent.locks.ReentrantLock;

/*
 功能：全服与单服发号服务（角色 ID 结合区服编号全局唯一；邮件 ID 本服唯一；跨服队伍与副本 ID 走全局库原子自增；聊天 ID 走进程内 IdGroup）。
 */
public final class IdService implements IService {
    private final ReentrantLock chatIdLock = new ReentrantLock();
    private volatile IdGroup chatIdGroup;

    public static IdService getIns() {
        return SingletonFactory.getInst(IdService.class);
    }

    private IdGroup ensureChatIdGroup() {
        // 1. 快速路径检查：聊天发号器已初始化时直接返回
        IdGroup existing = this.chatIdGroup;
        if (existing != null) {
            return existing;
        }

        // 2. 双重检查加锁，按节点类型与节点编号计算唯一分区号并懒初始化 IdGroup
        chatIdLock.lock();
        try {
            existing = this.chatIdGroup;
            if (existing == null) {
                int group = 0;
                if (NodeContext.isNodeInfoInitialized()) {
                    NodeInfo selfNode = NodeContext.getSelfNodeInfo();
                    int nodeNum = selfNode.nodeId().id();
                    if (nodeNum < 1 || nodeNum > 127) {
                        throw new IllegalArgumentException("节点编号超出聊天发号器支持范围(1..127): " + nodeNum);
                    }
                    group = (selfNode.kind().ordinal() << 7) | nodeNum;
                }
                existing = new IdGroup(group);
                this.chatIdGroup = existing;
            }
            return existing;
        } finally {
            chatIdLock.unlock();
        }
    }

    /*
     功能：从本节点的发号器生成聊天消息 ID。
     */
    public long newChatId() {
        return ensureChatIdGroup().genId();
    }

    /*
     功能：分配本服角色序列并结合区服号生成跨服不冲突的全局唯一角色 ID。
     */
    public PlayerId newRoleId(int sectorId) {
        long seq = Db.dbGlobal.inc(DbGlobal.ID, "seq", SeqType.Role.name(), 1L);
        int partitionCode = sectorId > 0 ? sectorId : GlobalDb.getCode();
        return PlayerId.genPlayerId(seq, partitionCode);
    }

    /*
     功能：原子递增本服邮件序列，返回新邮件 ID。
     */
    public long newMailId() {
        return Db.dbGlobal.inc(DbGlobal.ID, "seq", SeqType.Mail.name(), 1L);
    }

    /*
     功能：原子递增全局跨服队伍 ID。
     */
    public long newTeamId() {
        return Db.dbClusterGlobal.inc(DbGlobal.ID, "seq", SeqType.Team.name(), 1L);
    }

    /*
     功能：原子递增全局跨服副本实例 ID（起始值避开 1~999 常驻大地图编号）。
     */
    public long newCrossMapIndex() {
        long seq = Db.dbClusterGlobal.inc(DbGlobal.ID, "seq", SeqType.CrossMap.name(), 1L);
        return 10_000L + seq;
    }
}
