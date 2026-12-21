package game.common.db.model;

import game.proto.MailInfo;
import java.util.Objects;

/*
 功能：角色系统/奖励邮件内嵌文档。
 */
public final class MailDoc {
    private long mailId;
    private String title = "";
    private String content = "";
    private long gold;
    private int itemId;
    private int itemNum;
    private boolean claimed;
    private long createdAtMillis;

    public MailDoc() {
    }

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

    public long getMailId() {
        return mailId;
    }

    public void setMailId(long mailId) {
        this.mailId = mailId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public long getGold() {
        return gold;
    }

    public void setGold(long gold) {
        this.gold = gold;
    }

    public int getItemId() {
        return itemId;
    }

    public void setItemId(int itemId) {
        this.itemId = itemId;
    }

    public int getItemNum() {
        return itemNum;
    }

    public void setItemNum(int itemNum) {
        this.itemNum = itemNum;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public void setClaimed(boolean claimed) {
        this.claimed = claimed;
    }

    public long getCreatedAtMillis() {
        return createdAtMillis;
    }

    public void setCreatedAtMillis(long createdAtMillis) {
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

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MailDoc that)) {
            return false;
        }
        return mailId == that.mailId
                && gold == that.gold
                && itemId == that.itemId
                && itemNum == that.itemNum
                && claimed == that.claimed
                && createdAtMillis == that.createdAtMillis
                && Objects.equals(title, that.title)
                && Objects.equals(content, that.content);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mailId, title, content, gold, itemId, itemNum, claimed, createdAtMillis);
    }
}
