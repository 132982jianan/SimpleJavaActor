package game.common.db.mail;

import game.proto.MailInfo;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：角色系统/奖励邮件内嵌文档。
 */
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode
public final class MailDoc {
    private long mailId;
    private String title = "";
    private String content = "";
    private long gold;
    private int itemId;
    private int itemNum;
    private boolean claimed;
    private long createdAtMillis;

    public MailDoc(
            long mailId,
            String title,
            String content,
            long gold,
            int itemId,
            int itemNum,
            boolean claimed,
            long createdAtMillis
    ) {
        this.mailId = mailId;
        this.title = title != null ? title : "";
        this.content = content != null ? content : "";
        this.gold = gold;
        this.itemId = itemId;
        this.itemNum = itemNum;
        this.claimed = claimed;
        this.createdAtMillis = createdAtMillis;
    }

    public MailDoc copy() {
        return new MailDoc(mailId, title, content, gold, itemId, itemNum, claimed, createdAtMillis);
    }

    public MailInfo toProto() {
        return MailInfo.newBuilder()
                .setMailId(mailId)
                .setTitle(title != null ? title : "")
                .setContent(content != null ? content : "")
                .setGold(gold)
                .setItemId(itemId)
                .setItemNum(itemNum)
                .setClaimed(claimed)
                .setCreatedAtMillis(createdAtMillis)
                .build();
    }
}
