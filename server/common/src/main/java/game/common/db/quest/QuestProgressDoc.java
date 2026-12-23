package game.common.db.quest;

import game.proto.QuestProgress;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：角色单条任务进度内嵌文档（state: 0=进行中 1=可领奖 2=已领奖）。
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public final class QuestProgressDoc {
    private int questId;
    private int progress;
    private int state;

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
}
