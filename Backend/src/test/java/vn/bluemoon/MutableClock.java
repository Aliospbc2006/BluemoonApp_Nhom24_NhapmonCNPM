package vn.bluemoon;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** [S1-T40][S1-T14] Đồng hồ giả có thể tua nhanh, để kiểm thử khóa tài khoản hết hạn và biến động có ngày tương lai. */
public final class MutableClock extends Clock {

    // >>> [S1-T14][S1-T40] bắt đầu: đồng hồ giả tua nhanh cho khóa tài khoản hết hạn và biến động tương lai
    private final ZoneId zone;
    private Instant instant;

    public MutableClock(Instant instant, ZoneId zone) {
        this.instant = instant;
        this.zone = zone;
    }

    public void advance(Duration duration) {
        instant = instant.plus(duration);
    }

    public void advanceDays(long days) {
        advance(Duration.ofDays(days));
    }

    public LocalDate today() {
        return LocalDate.now(this);
    }

    @Override
    public ZoneId getZone() {
        return zone;
    }

    @Override
    public Clock withZone(ZoneId newZone) {
        return new MutableClock(instant, newZone);
    }

    @Override
    public Instant instant() {
        return instant;
    }
    // <<< [S1-T14][S1-T40] kết thúc
}
