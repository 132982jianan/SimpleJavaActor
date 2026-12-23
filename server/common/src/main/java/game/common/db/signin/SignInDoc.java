package game.common.db.signin;

import game.common.time.GameClock;
import game.proto.SignInStatus;
import java.util.Objects;

/*
 功能：角色每日签到状态内嵌文档（按上海逻辑业务日 yyyy-MM-dd 判定跨日刷新）。
 */
public final class SignInDoc {
    private int totalDays;
    private String lastSignDay = "";

    public SignInDoc() {
    }

    public SignInDoc(int totalDays, String lastSignDay) {
        this.totalDays = totalDays;
        this.lastSignDay = lastSignDay != null ? lastSignDay : "";
    }

    public int getTotalDays() {
        return totalDays;
    }

    public void setTotalDays(int totalDays) {
        this.totalDays = totalDays;
    }

    public String getLastSignDay() {
        return lastSignDay;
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

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof SignInDoc that)) {
            return false;
        }
        return totalDays == that.totalDays && Objects.equals(lastSignDay, that.lastSignDay);
    }

    @Override
    public int hashCode() {
        return Objects.hash(totalDays, lastSignDay);
    }
}
