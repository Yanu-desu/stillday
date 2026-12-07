package app.stillday.planner;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProviderInfo;
import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

public final class WidgetConfigurationActivity extends Activity {
    private final WidgetSettings.Mode[] modes = WidgetSettings.Mode.values();
    private final WidgetSettings.Accent[] accents = WidgetSettings.Accent.values();
    private int widgetId;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        widgetId = getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
        Intent result = new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        setResult(RESULT_CANCELED, result);
        if (!ownsWidget()) {
            finish();
            return;
        }
        setContentView(R.layout.widget_configuration);
        getWindow().setStatusBarColor(0xff15141c);
        getWindow().setNavigationBarColor(0xff15141c);

        Spinner viewChoice = findViewById(R.id.widget_view_choice);
        Spinner accentChoice = findViewById(R.id.widget_accent_choice);
        TextView hint = findViewById(R.id.widget_view_description);
        CheckBox completed = findViewById(R.id.widget_include_done);
        WidgetSettings saved = WidgetSettings.read(this, widgetId);
        String[] modeLabels = new String[modes.length];
        for (int i = 0; i < modes.length; i++) modeLabels[i] = getString(modes[i].title);
        String[] accentLabels = new String[accents.length];
        for (int i = 0; i < accents.length; i++) accentLabels[i] = getString(accents[i].title);
        setChoices(viewChoice, modeLabels, saved.mode.ordinal());
        setChoices(accentChoice, accentLabels, saved.accent.ordinal());
        completed.setChecked(saved.showCompleted);
        viewChoice.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateHint(hint, completed, modes[position]);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                updateHint(hint, completed, saved.mode);
            }
        });
        updateHint(hint, completed, saved.mode);
        findViewById(R.id.widget_save).setOnClickListener(view -> {
            if (!ownsWidget()) {
                finish();
                return;
            }
            WidgetSettings settings = new WidgetSettings(modes[viewChoice.getSelectedItemPosition()],
                accents[accentChoice.getSelectedItemPosition()], completed.isChecked());
            if (!settings.save(this, widgetId)) {
                Toast.makeText(this, R.string.widget_save_failed, Toast.LENGTH_LONG).show();
                return;
            }
            ScheduleWidget.refresh(this);
            setResult(RESULT_OK, result);
            finish();
        });
    }

    private boolean ownsWidget() {
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return false;
        AppWidgetProviderInfo info = AppWidgetManager.getInstance(this).getAppWidgetInfo(widgetId);
        return info != null && new ComponentName(this, ScheduleWidget.class).equals(info.provider);
    }

    private void setChoices(Spinner spinner, String[] labels, int selected) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        spinner.setSelection(selected);
    }

    private static void updateHint(TextView hint, CheckBox completed, WidgetSettings.Mode mode) {
        hint.setText(mode.description);
        completed.setVisibility(mode == WidgetSettings.Mode.AGENDA ? View.VISIBLE : View.GONE);
    }
}
