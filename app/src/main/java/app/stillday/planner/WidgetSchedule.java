package app.stillday.planner;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class WidgetSchedule {
    static final class Event {
        final String title;
        final LocalDateTime starts;
        final LocalDateTime ends;
        final boolean completed;

        Event(String title, LocalDateTime starts, LocalDateTime ends, boolean completed) {
            this.title = title;
            this.starts = starts;
            this.ends = ends;
            this.completed = completed;
        }
    }

    private final List<Event> events;

    private WidgetSchedule(List<Event> events) {
        this.events = events;
    }

    static WidgetSchedule read(String json) {
        if (json == null) return new WidgetSchedule(Collections.emptyList());
        List<Event> events = new ArrayList<>();
        try {
            JSONArray records = new JSONArray(json);
            for (int i = 0; i < records.length(); i++) {
                Event event = readEvent(records.optJSONObject(i));
                if (event != null) events.add(event);
            }
        } catch (JSONException ignored) {
            return new WidgetSchedule(Collections.emptyList());
        }
        events.sort(Comparator.comparing(event -> event.starts));
        return new WidgetSchedule(events);
    }

    private static Event readEvent(JSONObject record) {
        if (record == null) return null;
        try {
            String title = record.getString("title").trim();
            LocalDate date = LocalDate.parse(record.getString("date"));
            LocalDateTime starts = date.atTime(LocalTime.parse(record.getString("start")));
            LocalDateTime ends = date.atTime(LocalTime.parse(record.getString("end")));
            if (title.isEmpty() || !ends.isAfter(starts)) return null;
            return new Event(title, starts, ends, record.optBoolean("done"));
        } catch (JSONException | DateTimeParseException ignored) {
            return null;
        }
    }

    List<Event> agenda(LocalDate date, boolean includeCompleted) {
        List<Event> today = new ArrayList<>();
        for (Event event : events) {
            if (event.starts.toLocalDate().equals(date) && (includeCompleted || !event.completed)) today.add(event);
        }
        return today;
    }

    Event next(LocalDateTime now) {
        for (Event event : events) {
            if (!event.completed && event.ends.isAfter(now)) return event;
        }
        return null;
    }

    int completed(LocalDate date) {
        int count = 0;
        for (Event event : events) {
            if (event.completed && event.starts.toLocalDate().equals(date)) count++;
        }
        return count;
    }

    LocalDateTime refreshAfter(LocalDateTime now, boolean tracksNextEvent) {
        LocalDateTime midnight = now.toLocalDate().plusDays(1).atStartOfDay();
        Event next = tracksNextEvent ? next(now) : null;
        if (next == null) return midnight;
        LocalDateTime change = next.starts.isAfter(now) ? next.starts : next.ends;
        return change.isBefore(midnight) ? change : midnight;
    }
}
