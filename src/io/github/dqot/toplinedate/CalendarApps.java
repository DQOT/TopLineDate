package io.github.dqot.toplinedate;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.util.Log;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Opens the calendar app when the date is tapped: the chosen one, else Google Calendar, else ask. */
final class CalendarApps {
    static final String GOOGLE = "com.google.android.calendar";

    private CalendarApps() {}

    /** Today in a calendar app; the standard way calendars take a day to open at. */
    private static Intent today() {
        return new Intent(Intent.ACTION_VIEW,
                Uri.parse("content://com.android.calendar/time/" + System.currentTimeMillis()));
    }

    static boolean installed(Context context, String pkg) {
        try {
            context.getPackageManager().getPackageInfo(pkg, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /** Package to open: the chosen app while installed, otherwise Google Calendar, otherwise "". */
    static String target(Context context) {
        String chosen = Prefs.get(context).getString(Prefs.CALENDAR_APP, "");
        if (!chosen.isEmpty() && installed(context, chosen)) return chosen;
        return installed(context, GOOGLE) ? GOOGLE : "";
    }

    static void open(Context context) {
        String pkg = target(context);
        try {
            if (!pkg.isEmpty()) {
                Intent day = today().setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                if (day.resolveActivity(context.getPackageManager()) != null) {
                    context.startActivity(day);
                    return;
                }
                Intent launch = context.getPackageManager().getLaunchIntentForPackage(pkg);
                if (launch != null) {
                    context.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
                    return;
                }
            }
            // No app picked or found: the system's calendar, or its picker with "always".
            context.startActivity(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        } catch (ActivityNotFoundException | SecurityException e) {
            Log.w(DateService.TAG, "calendar not opened", e);
            Toast.makeText(context, R.string.calendar_none, Toast.LENGTH_SHORT).show();
        }
    }

    /** Calendar apps for the settings list: package -> label. */
    static Map<String, String> list(Context context) {
        PackageManager pm = context.getPackageManager();
        List<ResolveInfo> found = new ArrayList<>(pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR), 0));
        found.addAll(pm.queryIntentActivities(today(), 0));
        Map<String, String> apps = new LinkedHashMap<>();
        for (ResolveInfo r : found) {
            String pkg = r.activityInfo.packageName;
            if (!apps.containsKey(pkg)) apps.put(pkg, r.activityInfo.applicationInfo.loadLabel(pm).toString());
        }
        return apps;
    }
}
