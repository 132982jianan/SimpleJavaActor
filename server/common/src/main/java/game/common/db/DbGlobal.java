package game.common.db;

import game.common.mongo.DbDocument;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：全局序号与开服时间文档（集合名：Global），持久化分区码 code、原子序号 seq 与首次开服时间 firstOpenAt。
 */
@Getter
@Setter
@NoArgsConstructor
public final class DbGlobal implements DbDocument<Integer> {
    public static final int ID = 1;

    @BsonId
    private Integer id = ID;
    private int code;
    private Map<String, Long> seq = new LinkedHashMap<>();
    private Instant firstOpenAt;

    public DbGlobal(Integer id, int code, Map<String, Long> seq, Instant firstOpenAt) {
        this.id = id;
        this.code = code;
        this.seq = seq != null ? new LinkedHashMap<>(seq) : new LinkedHashMap<>();
        this.firstOpenAt = firstOpenAt;
    }

    public void setSeq(Map<String, Long> seq) {
        this.seq = seq != null ? seq : new LinkedHashMap<>();
    }
}
