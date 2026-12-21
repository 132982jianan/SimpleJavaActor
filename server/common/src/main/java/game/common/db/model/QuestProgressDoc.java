package game.common.db.model;

import game.proto.QuestProgress;
import java.util.Objects;

/*
 功能：角色单条任务进度内嵌文档（state: 0=进行中 1=可领奖 2=已领奖）。
 */
public final class QuestProgressDoc {
    private int questId;
    private int progress;
    private int state;

    public QuestProgressDoc() {
    }

    public QuestProgressDoc(int questId, int progress, int state) {
        this.questId = questId;
        this.progress = progress;
        this.state = state;
    }

    public int getQuestId() {
        return questId;
    }

    public void setQuestId(int questId) {
        this.questId = questId;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public int getState() {
        return state;
    }

    public void setState(int state) {
        this.state = state;
    }

    public QuestProgressDoc copy() {
        return new QuestProgressDoc(questId, progress, state);
    }

    public QuestProgress toProto() {
        return QuestProgress.newBuilder()
                .setQuestId(questId)
                .setProgress(progress)
                .setState(state)
                .build();
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof QuestProgressDoc that)) {
            return false;
        }
        return questId == that.questId && progress == that.progress && state == that.state;
    }

    @Override
    public int hashCode() {
        return Objects.hash(questId, progress, state);
    }
}
