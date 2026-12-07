package app.stillday.planner;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebView;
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
            result.putString("stream", "\nStillday startup passed.\n");
            finish(Activity.RESULT_OK, result);
        } catch (Exception | AssertionError error) {
            result.putString("stream", "\nStillday startup failed: " + error + "\n");
            finish(Activity.RESULT_CANCELED, result);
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
