package app.stillday.planner;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;
import android.widget.ViewFlipper;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

public final class PlannerStartupTest extends Instrumentation {
    private static final String PLANNER_READY =
        "Boolean(document.querySelector('#content h1') && window.StilldayStorage)";

    @Override
    public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        start();
    }

    @Override
    public void onStart() {
        Bundle result = new Bundle();
        try {
            Intent launch = new Intent(getTargetContext(), MainActivity.class);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Activity activity = startActivitySync(launch);
            if (!waitForPlanner(activity)) {
                throw new AssertionError("Bundled planner did not render with its device storage bridge");
            }
            WidgetScheduleTest.verify();
            verifyWidgetSettings();
            runOnMainSync(this::verifyWidgetLayouts);
            result.putString("stream", "\nStillday startup and widget layouts passed.\n");
            finish(Activity.RESULT_OK, result);
        } catch (Exception | AssertionError error) {
            result.putString("stream", "\nStillday startup failed: " + error + "\n");
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void verifyWidgetLayouts() {
        FrameLayout parent = new FrameLayout(getTargetContext());
        WidgetSchedule schedule = WidgetScheduleTest.fixture();
        LocalDateTime now = LocalDateTime.of(2026, 12, 7, 9, 30);
        ZoneId zone = ZoneId.systemDefault();
        WidgetSettings progress = new WidgetSettings(WidgetSettings.Mode.PROGRESS, WidgetSettings.Accent.MINT, false);
        RemoteViews initial = ScheduleWidget.render(getTargetContext(), 1, progress, schedule, now, zone, 2, 0);
        ViewGroup motion = (ViewGroup) initial.apply(getTargetContext(), parent);
        ViewFlipper flipper = motion.findViewById(R.id.widget_flipper);
        TextView count = flipper.getCurrentView().findViewById(R.id.widget_line_one);
        if (!getTargetContext().getString(R.string.widget_progress_count, 1, 3).contentEquals(count.getText())) {
            throw new AssertionError("Progress did not render");
        }

        WidgetSettings next = new WidgetSettings(WidgetSettings.Mode.NEXT, WidgetSettings.Accent.AMBER, false);
        RemoteViews changed = ScheduleWidget.render(getTargetContext(), 1, next, schedule, now, zone, 2, 1);
        changed.reapply(getTargetContext(), motion);
        TextView nextTitle = flipper.getCurrentView().findViewById(R.id.widget_line_one);
        if (flipper.getDisplayedChild() != 1 || !"Draft".contentEquals(nextTitle.getText())) {
            throw new AssertionError("Animated widget did not switch to the next event");
        }

        RemoteViews still = ScheduleWidget.render(getTargetContext(), 1, next, schedule, now, zone, 2, -1);
        ViewGroup reduced = (ViewGroup) still.apply(getTargetContext(), parent);
        if (reduced.findViewById(R.id.widget_flipper) != null) throw new AssertionError("Reduced-motion layout animates");
    }

    private void verifyWidgetSettings() {
        int first = Integer.MAX_VALUE - 1;
        int second = Integer.MAX_VALUE;
        try {
            new WidgetSettings(WidgetSettings.Mode.NEXT, WidgetSettings.Accent.MINT, false).save(getTargetContext(), first);
            new WidgetSettings(WidgetSettings.Mode.AGENDA, WidgetSettings.Accent.AMBER, true).save(getTargetContext(), second);
            WidgetSettings one = WidgetSettings.read(getTargetContext(), first);
            WidgetSettings two = WidgetSettings.read(getTargetContext(), second);
            if (one.mode != WidgetSettings.Mode.NEXT || one.accent != WidgetSettings.Accent.MINT
                || two.mode != WidgetSettings.Mode.AGENDA || two.accent != WidgetSettings.Accent.AMBER || !two.showCompleted) {
                throw new AssertionError("Widget settings did not stay independent");
            }
            if (WidgetSettings.animationFrame(getTargetContext(), first, 1) != 0
                || WidgetSettings.animationFrame(getTargetContext(), first, 1) != 0
                || WidgetSettings.animationFrame(getTargetContext(), first, 2) != 1) {
                throw new AssertionError("Widget frame should only advance when its content changes");
            }
        } finally {
            WidgetSettings.remove(getTargetContext(), new int[] { first, second });
        }
    }

    private boolean waitForPlanner(Activity activity) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
        while (System.nanoTime() < deadline) {
            AtomicBoolean ready = new AtomicBoolean();
            CountDownLatch evaluated = new CountDownLatch(1);
            runOnMainSync(() -> {
                ViewGroup content = activity.findViewById(android.R.id.content);
                WebView planner = (WebView) content.getChildAt(0);
                planner.evaluateJavascript(PLANNER_READY, value -> {
                    ready.set("true".equals(value));
                    evaluated.countDown();
                });
            });
            if (evaluated.await(1, TimeUnit.SECONDS) && ready.get()) return true;
            Thread.sleep(200);
        }
        return false;
    }
}
