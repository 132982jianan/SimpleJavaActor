package game.common.db.signin;

import game.common.time.GameClock;
import game.proto.SignInStatus;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/*
 功能：角色每日签到状态内嵌文档（按上海逻辑业务日 yyyy-MM-dd 判定跨日刷新）。
 */
@Getter
@Setter
@NoArgsConstructor
@EqualsAndHashCode
public final class SignInDoc {
    private int totalDays;
    private String lastSignDay = "";

    public SignInDoc(int totalDays, String lastSignDay) {
        this.totalDays = totalDays;
        this.lastSignDay = lastSignDay != null ? lastSignDay : "";
    }

    public void setLastSignDay(String lastSignDay) {
        this.lastSignDay = lastSignDay != null ? lastSignDay : "";
    }

    public boolean isSignedToday() {
        String todayKey = GameClock.currentDayKey();
        return todayKey.equals(lastSignDay);
    }

    public SignInDoc copy() {
        return new SignInDoc(totalDays, lastSignDay);
    }

    public SignInStatus toProto() {
        return SignInStatus.newBuilder()
                .setTotalDays(totalDays)
                .setSignedToday(isSignedToday())
                .setLastSignDay(lastSignDay != null ? lastSignDay : "")
                .build();
    }
}
