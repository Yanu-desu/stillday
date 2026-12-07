package app.stillday.planner;

import android.animation.ValueAnimator;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Build;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.SizeF;
import android.view.View;
import android.widget.RemoteViews;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;
import java.util.Objects;

public final class ScheduleWidget extends AppWidgetProvider {
    private static final String REFRESH = "app.stillday.planner.REFRESH_WIDGETS";
    private static final int FLAGS = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
    private static final int[] LINES = { R.id.widget_line_one, R.id.widget_line_two, R.id.widget_line_three };

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (REFRESH.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            refresh(context);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        refresh(context);
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int id, Bundle options) {
        refresh(context);
    }

    @Override
    public void onDeleted(Context context, int[] ids) {
        WidgetSettings.remove(context, ids);
        refresh(context);
    }

    @Override
    public void onRestored(Context context, int[] oldIds, int[] newIds) {
        WidgetSettings.restore(context, oldIds, newIds);
    }

    static void requestRefresh(Context context) {
        context.sendBroadcast(new Intent(context, ScheduleWidget.class).setAction(REFRESH));
    }

    static void refresh(Context context) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int[] ids = manager.getAppWidgetIds(new ComponentName(context, ScheduleWidget.class));
        if (ids.length == 0) {
            cancelRefresh(context);
            return;
        }
        String stored = MainActivity.schedulePreferences(context).getString(MainActivity.EVENTS_KEY, null);
        WidgetSchedule schedule = WidgetSchedule.read(stored);
        int scheduleSignature = Objects.hashCode(stored);
        ZoneId zone = ZoneId.systemDefault();
        LocalDateTime now = LocalDateTime.now(zone);
        boolean tracksNextEvent = false;
        for (int id : ids) {
            WidgetSettings settings = WidgetSettings.read(context, id);
            tracksNextEvent |= settings.mode == WidgetSettings.Mode.NEXT;
            int frame = -1;
            if (ValueAnimator.areAnimatorsEnabled()) {
                int signature = Objects.hash(scheduleSignature, settings.mode, settings.accent,
                    settings.showCompleted, now.toLocalDate(), schedule.refreshAfter(now, settings.mode == WidgetSettings.Mode.NEXT));
                frame = WidgetSettings.animationFrame(context, id, signature);
            }
            manager.updateAppWidget(id, widgetViews(context, manager.getAppWidgetOptions(id), id, settings, schedule, now, zone, frame));
        }
        AlarmManager alarm = context.getSystemService(AlarmManager.class);
        if (alarm != null) {
            long next = Math.max(System.currentTimeMillis() + 60_000,
                schedule.refreshAfter(now, tracksNextEvent).atZone(zone).toInstant().toEpochMilli());
            alarm.set(AlarmManager.RTC, next, refreshAlarm(context));
        }
    }

    private static void cancelRefresh(Context context) {
        AlarmManager alarm = context.getSystemService(AlarmManager.class);
        PendingIntent pending = PendingIntent.getBroadcast(context, 0,
            new Intent(context, ScheduleWidget.class).setAction(REFRESH),
            PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE);
        if (alarm != null && pending != null) alarm.cancel(pending);
    }

    private static PendingIntent refreshAlarm(Context context) {
        return PendingIntent.getBroadcast(context, 0, new Intent(context, ScheduleWidget.class).setAction(REFRESH), FLAGS);
    }

    private static RemoteViews widgetViews(Context context, Bundle options, int id, WidgetSettings settings,
                                           WidgetSchedule schedule, LocalDateTime now, ZoneId zone, int frame) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && settings.mode == WidgetSettings.Mode.AGENDA) {
            Map<SizeF, RemoteViews> variants = new LinkedHashMap<>();
            variants.put(new SizeF(145, 105), render(context, id, settings, schedule, now, zone, 2, frame));
            variants.put(new SizeF(145, 135), render(context, id, settings, schedule, now, zone, 3, frame));
            return new RemoteViews(variants);
        }
        int lines = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 105) >= 135 ? 3 : 2;
        return render(context, id, settings, schedule, now, zone, lines, frame);
    }

    static RemoteViews render(Context context, int id, WidgetSettings settings, WidgetSchedule schedule,
                              LocalDateTime now, ZoneId zone, int maxLines, int frame) {
        boolean animated = frame >= 0;
        RemoteViews views = new RemoteViews(context.getPackageName(),
            animated ? R.layout.stillday_widget_motion : R.layout.stillday_widget);
        views.setTextViewText(R.id.widget_title, context.getString(settings.mode.title));
        views.setTextColor(R.id.widget_title, settings.accent.color);
        Intent open = new Intent(context, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        views.setOnClickPendingIntent(R.id.widget_container, PendingIntent.getActivity(context, 0, open, FLAGS));
        Intent edit = new Intent(context, WidgetConfigurationActivity.class)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        views.setOnClickPendingIntent(R.id.widget_settings, PendingIntent.getActivity(context, id, edit, FLAGS));

        RemoteViews readout = new RemoteViews(context.getPackageName(), R.layout.widget_readout);
        LocalDate today = now.toLocalDate();
        switch (settings.mode) {
            case NEXT:
                showNext(context, readout, schedule.next(now), now, zone);
                break;
            case PROGRESS:
                showProgress(context, readout, schedule, today, settings.accent.color);
                break;
            default:
                showAgenda(context, readout, schedule.agenda(today, settings.showCompleted), schedule.completed(today), zone, maxLines);
        }
        int slot = frame == 1 ? R.id.widget_slot_two : R.id.widget_slot_one;
        views.removeAllViews(slot);
        views.addView(slot, readout);
        if (animated) views.setDisplayedChild(R.id.widget_flipper, frame);
        return views;
    }

    private static void showAgenda(Context context, RemoteViews views, List<WidgetSchedule.Event> events,
                                   int completed, ZoneId zone, int maxLines) {
        if (events.isEmpty()) {
            line(views, 0, context.getString(completed > 0 ? R.string.widget_empty_pending : R.string.widget_empty_today));
            return;
        }
        int visible = events.size() > maxLines ? maxLines - 1 : events.size();
        java.text.DateFormat time = DateFormat.getTimeFormat(context);
        for (int i = 0; i < visible; i++) {
            WidgetSchedule.Event event = events.get(i);
            String title = event.completed ? context.getString(R.string.widget_event_done, event.title) : event.title;
            line(views, i, context.getString(R.string.widget_event_row, formatTime(time, event.starts, zone), title));
        }
        if (events.size() > visible) {
            int remaining = events.size() - visible;
            line(views, visible, context.getResources().getQuantityString(R.plurals.widget_more_events, remaining, remaining));
        }
    }

    private static void showNext(Context context, RemoteViews views, WidgetSchedule.Event event, LocalDateTime now, ZoneId zone) {
        if (event == null) {
            line(views, 0, context.getString(R.string.widget_empty_next));
            return;
        }
        line(views, 0, event.title);
        java.text.DateFormat time = DateFormat.getTimeFormat(context);
        if (!event.starts.isAfter(now)) {
            line(views, 1, context.getString(R.string.widget_running, formatTime(time, event.ends, zone)));
        } else if (event.starts.toLocalDate().equals(now.toLocalDate())) {
            line(views, 1, formatTime(time, event.starts, zone));
        } else {
            String date = event.starts.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()));
            line(views, 1, context.getString(R.string.widget_event_later, date, formatTime(time, event.starts, zone)));
        }
    }

    private static void showProgress(Context context, RemoteViews views, WidgetSchedule schedule, LocalDate today, int accent) {
        int total = schedule.agenda(today, true).size();
        if (total == 0) {
            line(views, 0, context.getString(R.string.widget_empty_today));
            return;
        }
        int completed = schedule.completed(today);
        line(views, 0, context.getString(R.string.widget_progress_count, completed, total));
        views.setViewVisibility(R.id.widget_progress_bar, View.VISIBLE);
        views.setProgressBar(R.id.widget_progress_bar, total, completed, false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(R.id.widget_progress_bar, "setProgressTintList", ColorStateList.valueOf(accent));
        }
    }

    private static String formatTime(java.text.DateFormat formatter, LocalDateTime date, ZoneId zone) {
        return formatter.format(Date.from(date.atZone(zone).toInstant()));
    }

    private static void line(RemoteViews views, int slot, String value) {
        views.setTextViewText(LINES[slot], value);
        views.setViewVisibility(LINES[slot], View.VISIBLE);
    }
}
