package app.stillday.planner;

import android.content.Context;
import android.content.SharedPreferences;

final class WidgetSettings {
    enum Mode {
        AGENDA(R.string.widget_agenda, R.string.widget_agenda_hint),
        NEXT(R.string.widget_next, R.string.widget_next_hint),
        PROGRESS(R.string.widget_progress, R.string.widget_progress_hint);

        final int title;
        final int description;

        Mode(int title, int description) {
            this.title = title;
            this.description = description;
        }
    }

    enum Accent {
        LAVENDER(R.string.widget_lavender, 0xffdcc2f7),
        MINT(R.string.widget_mint, 0xff9de5cc),
        AMBER(R.string.widget_amber, 0xfff8ce92);

        final int title;
        final int color;

        Accent(int title, int color) {
            this.title = title;
            this.color = color;
        }
    }

    final Mode mode;
    final Accent accent;
    final boolean showCompleted;

    WidgetSettings(Mode mode, Accent accent, boolean showCompleted) {
        this.mode = mode;
        this.accent = accent;
        this.showCompleted = showCompleted;
    }

    static WidgetSettings read(Context context, int id) {
        String[] parts = preferences(context).getString(key(id), "AGENDA,LAVENDER,false").split(",", -1);
        if (parts.length == 3) {
            try {
                return new WidgetSettings(Mode.valueOf(parts[0]), Accent.valueOf(parts[1]), Boolean.parseBoolean(parts[2]));
            } catch (IllegalArgumentException ignored) {
                // Fall back to the default presentation if stored options no longer exist.
            }
        }
        return new WidgetSettings(Mode.AGENDA, Accent.LAVENDER, false);
    }

    boolean save(Context context, int id) {
        return preferences(context).edit().putString(key(id), mode.name() + "," + accent.name() + "," + showCompleted).commit();
    }

    static void remove(Context context, int[] ids) {
        SharedPreferences.Editor editor = preferences(context).edit();
        for (int id : ids) clear(editor, id);
        editor.apply();
    }

    static void restore(Context context, int[] oldIds, int[] newIds) {
        SharedPreferences store = preferences(context);
        SharedPreferences.Editor editor = store.edit();
        for (int oldId : oldIds) clear(editor, oldId);
        for (int i = 0; i < Math.min(oldIds.length, newIds.length); i++) {
            String value = store.getString(key(oldIds[i]), null);
            if (value != null) editor.putString(key(newIds[i]), value);
        }
        editor.apply();
    }

    static int animationFrame(Context context, int id, int signature) {
        SharedPreferences store = preferences(context);
        String signatureKey = key(id) + ".signature";
        String frameKey = key(id) + ".frame";
        int frame = store.getInt(frameKey, 0);
        if (!store.contains(signatureKey)) {
            store.edit().putInt(signatureKey, signature).apply();
        } else if (store.getInt(signatureKey, signature) != signature) {
            frame = 1 - frame;
            store.edit().putInt(signatureKey, signature).putInt(frameKey, frame).apply();
        }
        return frame;
    }

    private static void clear(SharedPreferences.Editor editor, int id) {
        editor.remove(key(id)).remove(key(id) + ".signature").remove(key(id) + ".frame");
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("stillday.widgets", Context.MODE_PRIVATE);
    }

    private static String key(int id) {
        return "widget." + id;
    }
}
