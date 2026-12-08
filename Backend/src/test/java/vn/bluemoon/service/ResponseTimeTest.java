package vn.bluemoon.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import vn.bluemoon.TestApp;
import vn.bluemoon.model.Fee;

/**
 * [S3-T31] Đo thời gian phản hồi của các lượt tìm kiếm và danh sách trên bộ dữ liệu giả LỚN (500 hộ, 2.000 nhân khẩu, 2.000 khoản phải thu, hơn 2.600 thanh toán)
 * so với mục tiêu 3 giây (AC-US39-01, AC-US39-02): mỗi lượt chạy 30 lần tuần tự và 30 lần của mỗi người trong 3 người dùng đồng thời. ĐO Ở TẦNG SERVICE trên H2 TRONG BỘ NHỚ:
 * không gồm thời gian dựng bảng Swing, không phải MySQL thật, không có độ trễ mạng. Số đo thật ghi ra {@code Backend/target/response-time-s3.txt} (xem docs/Ket_Qua_Kiem_Thu_S3.md).
 * Ngưỡng của test chính là mục tiêu 3 giây (không đặt khắt khe hơn để máy chậm không làm đỏ test); số đo thật mới là kết quả cần đọc.
 */
class ResponseTimeTest {

    // >>> [S3-T31] bắt đầu: test đo thời gian phản hồi trên dữ liệu lớn (30 lần tuần tự, 3 người dùng đồng thời), ghi số thật ra target/response-time-s3.txt
    private static final long TARGET_MILLIS = 3000;
    private static final int RUNS = 30;
    private static final int USERS = 3;
    private static final double REQUIRED_SHARE = 0.95;

    private static TestApp app;
    private static long loadMillis;

    /** Kết quả đo của một lượt: thời gian từng lần chạy, tính bằng mili giây. */
    private record Measure(String name, double cold, double[] samples) {
        double median() {
            return percentile(0.5);
        }

        double p95() {
            return percentile(0.95);
        }

        double max() {
            return Arrays.stream(samples).max().orElse(0);
        }

        double shareWithinTarget() {
            return Arrays.stream(samples).filter(ms -> ms <= TARGET_MILLIS).count() / (double) samples.length;
        }

        /** Phân vị theo thứ hạng gần nhất (nearest-rank) trên các mẫu đã sắp xếp. */
        private double percentile(double p) {
            double[] sorted = samples.clone();
            Arrays.sort(sorted);
            int rank = (int) Math.ceil(p * sorted.length);
            return sorted[Math.max(rank, 1) - 1];
        }
    }

    @BeforeAll
    static void loadLargeData() {
        long start = System.nanoTime();
        app = LargeDemoTestData.treasurer();
        loadMillis = (System.nanoTime() - start) / 1_000_000;
    }

    private static double timeMillis(Runnable action) {
        long start = System.nanoTime();
        action.run();
        return (System.nanoTime() - start) / 1_000_000.0;
    }

    /** Các lượt đo: tìm hộ, danh sách tất cả hộ, tìm nhân khẩu, hộ chưa đóng, danh sách thanh toán đã lọc, tổng quan hộ, thống kê. Mỗi lượt kiểm kết quả không rỗng. */
    private static List<Object[]> scenarios() {
        Fee november = LargeDemoTestData.fee(app, "Phí vệ sinh", "11/2026");
        Fee security = LargeDemoTestData.fee(app, "Phí an ninh", "11/2026");
        long someHousehold = app.ctx.householdSearch.search("T3-1005").get(0).id();
        List<Object[]> list = new ArrayList<>();
        list.add(new Object[] {"Tìm hộ theo số căn hộ (\"T3-1005\")", (Supplier<Integer>) () -> app.ctx.householdSearch.search("T3-1005").size()});
        list.add(new Object[] {"Tìm hộ theo tên chủ hộ, nhiều kết quả (\"nguyen\")", (Supplier<Integer>) () -> app.ctx.householdSearch.search("nguyen").size()});
        list.add(new Object[] {"Danh sách tất cả hộ (500 hộ kèm tổng nợ)", (Supplier<Integer>) () -> app.ctx.householdSearch.listAll().size()});
        list.add(new Object[] {"Tìm nhân khẩu theo họ tên (\"phong\")", (Supplier<Integer>) () -> app.ctx.residentSearch.search("phong").size()});
        list.add(new Object[] {"Danh sách tất cả nhân khẩu (2.000 người)", (Supplier<Integer>) () -> app.ctx.residentSearch.search("").size()});
        list.add(new Object[] {"Hộ chưa đóng, Phí vệ sinh 11/2026", (Supplier<Integer>) () -> app.ctx.unpaidHouseholds.list(november.id()).rows().size()});
        list.add(new Object[] {"Hộ chưa đóng, Phí an ninh 11/2026", (Supplier<Integer>) () -> app.ctx.unpaidHouseholds.list(security.id()).rows().size()});
        list.add(new Object[] {"Danh sách thanh toán lọc theo khoản thu (Phí vệ sinh 11/2026)", (Supplier<Integer>) () -> app.ctx.payments.history(null, november.id()).size()});
        list.add(new Object[] {"Danh sách thanh toán lọc theo hộ", (Supplier<Integer>) () -> app.ctx.payments.history(someHousehold, null).size()});
        list.add(new Object[] {"Tổng quan khoản thu của một hộ", (Supplier<Integer>) () -> app.ctx.householdFees.overview(someHousehold).lines().size()});
        list.add(new Object[] {"Thống kê thu phí theo khoản thu", (Supplier<Integer>) () -> app.ctx.feeStatistics.byFee().size()});
        list.add(new Object[] {"Thống kê thu phí theo tháng", (Supplier<Integer>) () -> app.ctx.feeStatistics.byMonth().size()});
        list.add(new Object[] {"Thống kê đợt đóng góp tự nguyện", (Supplier<Integer>) () -> app.ctx.contributions.periods().size()});
        return list;
    }

    private static Measure sequential(String name, Supplier<Integer> action) {
        double cold = timeMillis(() -> assertTrue(action.get() > 0, name + ": kết quả rỗng"));
        double[] samples = new double[RUNS];
        for (int i = 0; i < RUNS; i++) {
            samples[i] = timeMillis(() -> action.get());
        }
        return new Measure(name, cold, samples);
    }

    /** {@value #USERS} người dùng cùng bấm một lúc: mỗi người chạy {@value #RUNS} lần, tất cả cùng bắt đầu khi đủ người. */
    private static Measure concurrent(String name, Supplier<Integer> action) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(USERS);
        try {
            CountDownLatch ready = new CountDownLatch(USERS);
            CountDownLatch go = new CountDownLatch(1);
            List<Future<double[]>> futures = new ArrayList<>();
            for (int user = 0; user < USERS; user++) {
                Callable<double[]> task = () -> {
                    ready.countDown();
                    go.await();
                    double[] mine = new double[RUNS];
                    for (int i = 0; i < RUNS; i++) {
                        mine[i] = timeMillis(() -> action.get());
                    }
                    return mine;
                };
                futures.add(pool.submit(task));
            }
            ready.await();
            go.countDown();
            double[] all = new double[USERS * RUNS];
            int at = 0;
            for (Future<double[]> future : futures) {
                for (double ms : future.get()) {
                    all[at++] = ms;
                }
            }
            return new Measure(name, 0, all);
        } finally {
            pool.shutdownNow();
        }
    }

    private static String row(Measure m, boolean showCold) {
        return String.format(Locale.ROOT, "| %s | %d | %s | %.1f | %.1f | %.1f | %.0f%% |", m.name(), m.samples().length,
                showCold ? String.format(Locale.ROOT, "%.1f", m.cold()) : "-", m.median(), m.p95(), m.max(), m.shareWithinTarget() * 100);
    }

    @Test
    @DisplayName("AC-US39-01, AC-US39-02: tìm hộ, tìm nhân khẩu, danh sách hộ chưa đóng, danh sách thanh toán đã lọc, thống kê trả kết quả trong 3 giây (ít nhất 95% số lần), tuần tự và với 3 người dùng đồng thời")
    void response_times_on_large_data_stay_within_three_seconds() throws Exception {
        assertEquals(LargeDemoTestData.HOUSEHOLDS, app.countRows("households"));
        List<String> report = new ArrayList<>();
        report.add("Đo thời gian phản hồi ở tầng service trên H2 trong bộ nhớ (KHÔNG phải MySQL, chưa gồm giao diện Swing). Đơn vị: mili giây.");
        report.add(String.format(Locale.ROOT, "Ngưỡng: %d ms, yêu cầu ít nhất %.0f%% số lần trong ngưỡng. Nạp dữ liệu lớn mất %d ms (không tính vào số đo bên dưới).",
                TARGET_MILLIS, REQUIRED_SHARE * 100, loadMillis));
        report.add(String.format(Locale.ROOT, "Máy: %s %s, Java %s, %d luồng, bộ nhớ tối đa %d MB.", System.getProperty("os.name"), System.getProperty("os.arch"),
                System.getProperty("java.version"), Runtime.getRuntime().availableProcessors(), Runtime.getRuntime().maxMemory() / (1024 * 1024)));
        report.add("");

        List<Measure> sequentialResults = new ArrayList<>();
        List<Measure> concurrentResults = new ArrayList<>();
        for (Object[] scenario : scenarios()) {
            @SuppressWarnings("unchecked")
            Supplier<Integer> action = (Supplier<Integer>) scenario[1];
            sequentialResults.add(sequential((String) scenario[0], action));
        }
        for (Object[] scenario : scenarios()) {
            @SuppressWarnings("unchecked")
            Supplier<Integer> action = (Supplier<Integer>) scenario[1];
            concurrentResults.add(concurrent((String) scenario[0], action));
        }

        report.add("A. Một người dùng, 30 lần liên tiếp (lần đầu tiên, \"nguội\", ghi riêng ở cột Lần đầu và KHÔNG nằm trong 30 mẫu)");
        report.add("| Màn hình / lượt | Số mẫu | Lần đầu | Trung vị | p95 | Lớn nhất | Trong 3 giây |");
        report.add("|---|---:|---:|---:|---:|---:|---:|");
        sequentialResults.forEach(m -> report.add(row(m, true)));
        report.add("");
        report.add("B. Ba người dùng đồng thời, mỗi người 30 lần (90 mẫu)");
        report.add("| Màn hình / lượt | Số mẫu | Lần đầu | Trung vị | p95 | Lớn nhất | Trong 3 giây |");
        report.add("|---|---:|---:|---:|---:|---:|---:|");
        concurrentResults.forEach(m -> report.add(row(m, false)));

        Path out = Path.of("target", "response-time-s3.txt");
        Files.createDirectories(out.getParent());
        Files.write(out, report, StandardCharsets.UTF_8);

        for (Measure m : sequentialResults) {
            assertTrue(m.shareWithinTarget() >= REQUIRED_SHARE, "Một người dùng, " + m.name() + ": chỉ " + m.shareWithinTarget() * 100 + "% số lần trong 3 giây");
        }
        for (Measure m : concurrentResults) {
            assertTrue(m.shareWithinTarget() >= REQUIRED_SHARE, "Ba người dùng, " + m.name() + ": chỉ " + m.shareWithinTarget() * 100 + "% số lần trong 3 giây");
        }
    }
    // <<< [S3-T31] kết thúc
}
