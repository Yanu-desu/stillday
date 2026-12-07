package app.stillday.planner;

import java.time.LocalDate;
import java.time.LocalDateTime;

final class WidgetScheduleTest {
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 7);

    static WidgetSchedule fixture() {
        return WidgetSchedule.read("["
            + "{\"title\":\"Tomorrow\",\"date\":\"2026-12-08\",\"start\":\"08:00\",\"end\":\"09:00\"},"
            + "{\"title\":\"Afternoon\",\"date\":\"2026-12-07\",\"start\":\"13:00\",\"end\":\"13:30\"},"
            + "{\"title\":\"Draft\",\"date\":\"2026-12-07\",\"start\":\"09:00\",\"end\":\"10:00\"},"
            + "{\"title\":\"Done\",\"date\":\"2026-12-07\",\"start\":\"08:00\",\"end\":\"08:30\",\"done\":true},"
            + "{\"title\":\"Invalid\",\"date\":\"2026-12-07\",\"start\":\"15:00\",\"end\":\"14:00\"},null]");
    }

    static void verify() {
        WidgetSchedule schedule = fixture();
        require(schedule.agenda(TODAY, false).size() == 2, "Unfinished agenda");
        require(schedule.agenda(TODAY, true).size() == 3 && schedule.completed(TODAY) == 1, "Progress totals");
        require("Draft".equals(schedule.agenda(TODAY, false).get(0).title), "Chronological order");
        require("Draft".equals(schedule.next(TODAY.atTime(9, 30)).title), "Active event must appear first");
        require("Afternoon".equals(schedule.next(TODAY.atTime(10, 0)).title), "Finished event must leave Next up");
        require("Tomorrow".equals(schedule.next(TODAY.atTime(14, 0)).title), "Future day selection");
        require(schedule.next(TODAY.plusDays(2).atStartOfDay()) == null, "No future event");
        require(schedule.refreshAfter(TODAY.atTime(9, 30), true).equals(TODAY.atTime(10, 0)), "Refresh at event end");
        require(schedule.refreshAfter(TODAY.atTime(8, 0), true).equals(TODAY.atTime(9, 0)), "Refresh at start");
        LocalDateTime midnight = TODAY.plusDays(1).atStartOfDay();
        require(schedule.refreshAfter(TODAY.atTime(15, 0), true).equals(midnight), "Refresh at day rollover");
        require(WidgetSchedule.read("invalid").agenda(TODAY, true).isEmpty(), "Malformed saved data");
        require(WidgetSchedule.read(null).next(TODAY.atStartOfDay()) == null, "Fresh installation");
    }

    private static void require(boolean condition, String test) {
        if (!condition) throw new AssertionError(test);
    }

    public static void main(String[] args) {
        verify();
        System.out.println("Widget schedule checks passed.");
    }
}
