package game.common.db;

import game.common.db.model.BagItemDoc;
import game.common.db.model.EquipSlotsDoc;
import game.common.db.model.MailDoc;
import game.common.db.model.QuestProgressDoc;
import game.common.db.model.QuickPotionDoc;
import game.common.db.model.SignInDoc;
import game.common.mongo.DbDocument;
import game.proto.RoleSummary;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：单服传奇角色持久化文档（集合名：Role，存放在各服独立数据库 mmo_s1~mmo_s5 中），由 PlayerActor 串行维护。
 */
public final class DbRole implements DbDocument<Long> {
    @BsonId
    private Long id;
    private String accountId = "";
    private int sectorId = 1;
    private String nickname = "";
    private int heroId = 1;
    private int level = 1;
    private int exp;
    private long gold = 200L;
    private int power;
    private int hp = 140;
    private int mp = 60;
    private int mapId = 1;
    private int lineId = 1;
    private int x = 1280;
    private int y = 1856;
    private List<BagItemDoc> bag = new ArrayList<>();
    private EquipSlotsDoc equip = new EquipSlotsDoc();
    private List<Integer> learnedSkills = new ArrayList<>();
    private List<Integer> skillSlots = new ArrayList<>();
    private QuickPotionDoc hpSlot = new QuickPotionDoc();
    private QuickPotionDoc mpSlot = new QuickPotionDoc();
    private int equippedTitleId;
    private List<Integer> unlockedTitles = new ArrayList<>();
    private List<QuestProgressDoc> quests = new ArrayList<>();
    private List<MailDoc> mails = new ArrayList<>();
    private SignInDoc signIn = new SignInDoc();
    private boolean deleted;
    private LocalDate lastModuleSyncDay;
    private Instant createdAt;
    private Instant lastLoginAt;

    public DbRole() {
    }

    @Override
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getAccountId() {
        return accountId;
    }

    public void setAccountId(String accountId) {
        this.accountId = accountId;
    }

    public int getSectorId() {
        return sectorId;
    }

    public void setSectorId(int sectorId) {
        this.sectorId = sectorId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public int getHeroId() {
        return heroId;
    }

    public void setHeroId(int heroId) {
        this.heroId = heroId;
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = Math.max(1, level);
    }

    public int getExp() {
        return exp;
    }

    public void setExp(int exp) {
        this.exp = Math.max(0, exp);
    }

    public long getGold() {
        return gold;
    }

    public void setGold(long gold) {
        this.gold = Math.max(0L, gold);
    }

    public int getPower() {
        return power;
    }

    public void setPower(int power) {
        this.power = Math.max(0, power);
    }

    public int getHp() {
        return hp;
    }

    public void setHp(int hp) {
        this.hp = Math.max(0, hp);
    }

    public int getMp() {
        return mp;
    }

    public void setMp(int mp) {
        this.mp = Math.max(0, mp);
    }

    public int getMapId() {
        return mapId;
    }

    public void setMapId(int mapId) {
        this.mapId = mapId;
    }

    public int getLineId() {
        return lineId;
    }

    public void setLineId(int lineId) {
        this.lineId = Math.max(0, lineId);
    }

    public int getX() {
        return x;
    }

    public void setX(int x) {
        this.x = x;
    }

    public int getY() {
        return y;
    }

    public void setY(int y) {
        this.y = y;
    }

    public List<BagItemDoc> getBag() {
        if (bag == null) {
            bag = new ArrayList<>();
        }
        return bag;
    }

    public void setBag(List<BagItemDoc> bag) {
        this.bag = bag != null ? new ArrayList<>(bag) : new ArrayList<>();
    }

    public EquipSlotsDoc getEquip() {
        if (equip == null) {
            equip = new EquipSlotsDoc();
        }
        return equip;
    }

    public void setEquip(EquipSlotsDoc equip) {
        this.equip = equip != null ? equip : new EquipSlotsDoc();
    }

    public List<Integer> getLearnedSkills() {
        if (learnedSkills == null) {
            learnedSkills = new ArrayList<>();
        }
        return learnedSkills;
    }

    public void setLearnedSkills(List<Integer> learnedSkills) {
        this.learnedSkills = learnedSkills != null ? new ArrayList<>(learnedSkills) : new ArrayList<>();
    }

    public List<Integer> getSkillSlots() {
        if (skillSlots == null) {
            skillSlots = new ArrayList<>();
        }
        while (skillSlots.size() < 4) {
            skillSlots.add(0);
        }
        return skillSlots;
    }

    public void setSkillSlots(List<Integer> skillSlots) {
        this.skillSlots = skillSlots != null ? new ArrayList<>(skillSlots) : new ArrayList<>();
        while (this.skillSlots.size() < 4) {
            this.skillSlots.add(0);
        }
    }

    public QuickPotionDoc getHpSlot() {
        if (hpSlot == null) {
            hpSlot = new QuickPotionDoc();
        }
        return hpSlot;
    }

    public void setHpSlot(QuickPotionDoc hpSlot) {
        this.hpSlot = hpSlot != null ? hpSlot : new QuickPotionDoc();
    }

    public QuickPotionDoc getMpSlot() {
        if (mpSlot == null) {
            mpSlot = new QuickPotionDoc();
        }
        return mpSlot;
    }

    public void setMpSlot(QuickPotionDoc mpSlot) {
        this.mpSlot = mpSlot != null ? mpSlot : new QuickPotionDoc();
    }

    public int getEquippedTitleId() {
        return equippedTitleId;
    }

    public void setEquippedTitleId(int equippedTitleId) {
        this.equippedTitleId = equippedTitleId;
    }

    public List<Integer> getUnlockedTitles() {
        if (unlockedTitles == null) {
            unlockedTitles = new ArrayList<>();
        }
        return unlockedTitles;
    }

    public void setUnlockedTitles(List<Integer> unlockedTitles) {
        this.unlockedTitles = unlockedTitles != null ? new ArrayList<>(unlockedTitles) : new ArrayList<>();
    }

    public List<QuestProgressDoc> getQuests() {
        if (quests == null) {
            quests = new ArrayList<>();
        }
        return quests;
    }

    public void setQuests(List<QuestProgressDoc> quests) {
        this.quests = quests != null ? new ArrayList<>(quests) : new ArrayList<>();
    }

    public List<MailDoc> getMails() {
        if (mails == null) {
            mails = new ArrayList<>();
        }
        return mails;
    }

    public void setMails(List<MailDoc> mails) {
        this.mails = mails != null ? new ArrayList<>(mails) : new ArrayList<>();
    }

    public SignInDoc getSignIn() {
        if (signIn == null) {
            signIn = new SignInDoc();
        }
        return signIn;
    }

    public void setSignIn(SignInDoc signIn) {
        this.signIn = signIn != null ? signIn : new SignInDoc();
    }

    public boolean isDeleted() {
        return deleted;
    }

    public void setDeleted(boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDate getLastModuleSyncDay() {
        return lastModuleSyncDay;
    }

    public void setLastModuleSyncDay(LocalDate lastModuleSyncDay) {
        this.lastModuleSyncDay = lastModuleSyncDay;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getLastLoginAt() {
        return lastLoginAt;
    }

    public void setLastLoginAt(Instant lastLoginAt) {
        this.lastLoginAt = lastLoginAt;
    }

    public RoleSummary toSummary() {
        return RoleSummary.newBuilder()
                .setRoleId(id != null ? id : 0L)
                .setHeroId(heroId)
                .setLevel(level)
                .setNickname(nickname != null ? nickname : "")
                .setPower(power)
                .setMapId(mapId)
                .build();
    }

    public DbRole copy() {
        DbRole cloned = new DbRole();
        cloned.id = id;
        cloned.accountId = accountId;
        cloned.sectorId = sectorId;
        cloned.nickname = nickname;
        cloned.heroId = heroId;
        cloned.level = level;
        cloned.exp = exp;
        cloned.gold = gold;
        cloned.power = power;
        cloned.hp = hp;
        cloned.mp = mp;
        cloned.mapId = mapId;
        cloned.lineId = lineId;
        cloned.x = x;
        cloned.y = y;
        cloned.bag = new ArrayList<>(getBag().size());
        for (BagItemDoc item : getBag()) {
            cloned.bag.add(item.copy());
        }
        cloned.equip = getEquip().copy();
        cloned.learnedSkills = new ArrayList<>(getLearnedSkills());
        cloned.skillSlots = new ArrayList<>(getSkillSlots());
        cloned.hpSlot = getHpSlot().copy();
        cloned.mpSlot = getMpSlot().copy();
        cloned.equippedTitleId = equippedTitleId;
        cloned.unlockedTitles = new ArrayList<>(getUnlockedTitles());
        cloned.quests = new ArrayList<>(getQuests().size());
        for (QuestProgressDoc questProgress : getQuests()) {
            cloned.quests.add(questProgress.copy());
        }
        cloned.mails = new ArrayList<>(getMails().size());
        for (MailDoc mail : getMails()) {
            cloned.mails.add(mail.copy());
        }
        cloned.signIn = getSignIn().copy();
        cloned.deleted = deleted;
        cloned.lastModuleSyncDay = lastModuleSyncDay;
        cloned.createdAt = createdAt;
        cloned.lastLoginAt = lastLoginAt;
        return cloned;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof DbRole that)) {
            return false;
        }
        return sectorId == that.sectorId
                && heroId == that.heroId
                && level == that.level
                && exp == that.exp
                && gold == that.gold
                && power == that.power
                && hp == that.hp
                && mp == that.mp
                && mapId == that.mapId
                && lineId == that.lineId
                && x == that.x
                && y == that.y
                && equippedTitleId == that.equippedTitleId
                && deleted == that.deleted
                && Objects.equals(id, that.id)
                && Objects.equals(accountId, that.accountId)
                && Objects.equals(nickname, that.nickname)
                && Objects.equals(getBag(), that.getBag())
                && Objects.equals(getEquip(), that.getEquip())
                && Objects.equals(getLearnedSkills(), that.getLearnedSkills())
                && Objects.equals(getSkillSlots(), that.getSkillSlots())
                && Objects.equals(getHpSlot(), that.getHpSlot())
                && Objects.equals(getMpSlot(), that.getMpSlot())
                && Objects.equals(getUnlockedTitles(), that.getUnlockedTitles())
                && Objects.equals(getQuests(), that.getQuests())
                && Objects.equals(getMails(), that.getMails())
                && Objects.equals(getSignIn(), that.getSignIn())
                && Objects.equals(lastModuleSyncDay, that.lastModuleSyncDay)
                && Objects.equals(createdAt, that.createdAt)
                && Objects.equals(lastLoginAt, that.lastLoginAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id, accountId, sectorId, nickname, heroId, level, exp, gold, power, hp, mp,
                mapId, lineId, x, y, getBag(), getEquip(), getLearnedSkills(), getSkillSlots(),
                getHpSlot(), getMpSlot(), equippedTitleId, getUnlockedTitles(), getQuests(),
                getMails(), getSignIn(), deleted, lastModuleSyncDay, createdAt, lastLoginAt
        );
    }
}
