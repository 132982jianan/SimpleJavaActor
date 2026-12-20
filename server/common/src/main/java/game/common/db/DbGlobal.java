package game.common.db;

import game.common.mongo.DbDocument;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：全局序号与开服时间文档（集合名：Global），持久化分区码 code、原子序号 seq 与首次开服时间 firstOpenAt。
 */
public final class DbGlobal implements DbDocument<Integer> {
    public static final int ID = 1;

    @BsonId
    private Integer id = ID;
    private int code;
    private Map<String, Long> seq = new LinkedHashMap<>();
    private Instant firstOpenAt;

    public DbGlobal() {
    }

    public DbGlobal(Integer id, int code, Map<String, Long> seq, Instant firstOpenAt) {
        this.id = id;
        this.code = code;
        this.seq = seq != null ? new LinkedHashMap<>(seq) : new LinkedHashMap<>();
        this.firstOpenAt = firstOpenAt;
    }

    @Override
    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public int getCode() {
        return code;
    }

    public void setCode(int code) {
        this.code = code;
    }

    public Map<String, Long> getSeq() {
        return seq;
    }

    public void setSeq(Map<String, Long> seq) {
        this.seq = seq != null ? seq : new LinkedHashMap<>();
    }

    public Instant getFirstOpenAt() {
        return firstOpenAt;
    }

    public void setFirstOpenAt(Instant firstOpenAt) {
        this.firstOpenAt = firstOpenAt;
    }
}
