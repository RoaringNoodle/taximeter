package com.taximeter.app;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * The current trip as a list of events (button presses and GPS readings), one JSON object per line.
 * The meter screen replays these to work out the fare, so a trip survives the app being closed.
 */
final class TripLog {
    private static TripLog instance;
    private final File file;
    private final List<String> lines = new ArrayList<>();

    static synchronized TripLog get(Context c) {
        if (instance == null) instance = new TripLog(c.getApplicationContext());
        return instance;
    }

    private TripLog(Context c) {
        file = new File(c.getFilesDir(), "trip.jsonl");
        try (BufferedReader r = new BufferedReader(new FileReader(file))) {
            String l;
            while ((l = r.readLine()) != null) if (l.startsWith("{")) lines.add(l);
        } catch (IOException ignored) { }
    }

    synchronized void add(String json) {
        String one = json.replace('\n', ' ');
        lines.add(one);
        try (FileWriter w = new FileWriter(file, true)) {
            w.write(one);
            w.write('\n');
        } catch (IOException ignored) { }
    }

    /** Events from index `from` onwards, as a JSON array. */
    synchronized String since(int from) {
        StringBuilder b = new StringBuilder("[");
        for (int i = Math.max(0, from); i < lines.size(); i++) {
            if (b.length() > 1) b.append(',');
            b.append(lines.get(i));
        }
        return b.append(']').toString();
    }

    synchronized void clear() {
        lines.clear();
        file.delete();
    }
}
