package game.common.db;

import game.common.db.bag.BagItemDoc;
import game.common.db.bag.EquipSlotsDoc;
import game.common.db.bag.QuickPotionDoc;
import game.common.db.combat.SavedBuffDoc;
import game.common.db.mail.MailDoc;
import game.common.db.quest.QuestProgressDoc;
import game.common.db.signin.SignInDoc;
import game.common.mongo.DbDocument;
import game.proto.RoleSummary;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.bson.codecs.pojo.annotations.BsonId;

/*
 功能：单服传奇角色持久化文档（集合名：Role，存放在各服独立数据库 mmo_s1~mmo_s5 中），由 PlayerActor 串行维护。
 */
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode(doNotUseGetters = false)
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
    private List<Integer> disabledPassives = new ArrayList<>();
    private List<SavedBuffDoc> savedBuffs = new ArrayList<>();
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

    public void setLevel(int level) {
        this.level = Math.max(1, level);
    }

    public void setExp(int exp) {
        this.exp = Math.max(0, exp);
    }

    public void setGold(long gold) {
        this.gold = Math.max(0L, gold);
    }

    public void setPower(int power) {
        this.power = Math.max(0, power);
    }

    public void setHp(int hp) {
        this.hp = Math.max(0, hp);
    }

    public void setMp(int mp) {
        this.mp = Math.max(0, mp);
    }

    public void setLineId(int lineId) {
        this.lineId = Math.max(0, lineId);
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
        while (skillSlots.size() < 6) {
            skillSlots.add(0);
        }
        if (skillSlots.size() > 6) {
            skillSlots = new ArrayList<>(skillSlots.subList(0, 6));
        }
        return skillSlots;
    }

    public void setSkillSlots(List<Integer> skillSlots) {
        this.skillSlots = skillSlots != null ? new ArrayList<>(skillSlots) : new ArrayList<>();
        while (this.skillSlots.size() < 6) {
            this.skillSlots.add(0);
        }
        if (this.skillSlots.size() > 6) {
            this.skillSlots = new ArrayList<>(this.skillSlots.subList(0, 6));
        }
    }

    public List<Integer> getDisabledPassives() {
        if (disabledPassives == null) {
            disabledPassives = new ArrayList<>();
        }
        return disabledPassives;
    }

    public void setDisabledPassives(List<Integer> disabledPassives) {
        this.disabledPassives = disabledPassives != null ? new ArrayList<>(disabledPassives) : new ArrayList<>();
    }

    public List<SavedBuffDoc> getSavedBuffs() {
        if (savedBuffs == null) {
            savedBuffs = new ArrayList<>();
        }
        return savedBuffs;
    }

    public void setSavedBuffs(List<SavedBuffDoc> savedBuffs) {
        this.savedBuffs = savedBuffs != null ? new ArrayList<>(savedBuffs) : new ArrayList<>();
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
        cloned.disabledPassives = new ArrayList<>(getDisabledPassives());
        cloned.savedBuffs = new ArrayList<>(getSavedBuffs().size());
        for (SavedBuffDoc savedBuff : getSavedBuffs()) {
            cloned.savedBuffs.add(savedBuff.copy());
        }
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
}
