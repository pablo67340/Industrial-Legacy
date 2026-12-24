package com.industriallegacy.config;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A small TOML config: sections, comments and typed values declared in code, read from and
 * written back to one file. Plain Java 8 so every Minecraft version and loader shares it.
 * Only the TOML the writer produces is understood: [a.b] headers, key = value lines,
 * single-line string lists and # comments.
 */
public final class TomlConfig {
    private final List<Value<?>> values = new ArrayList<Value<?>>();
    private final List<String> path = new ArrayList<String>();
    private final List<String> header;
    private List<String> comment = Collections.emptyList();

    public TomlConfig(String... header) {
        this.header = Arrays.asList(header);
    }

    public TomlConfig push(String name) {
        path.add(name);
        return this;
    }

    public TomlConfig pop() {
        path.remove(path.size() - 1);
        return this;
    }

    public TomlConfig comment(String... lines) {
        comment = Arrays.asList(lines);
        return this;
    }

    public Value<Boolean> define(String key, boolean def) {
        return add(new Value<Boolean>(key, def, null) {
            @Override
            Boolean parse(String raw) {
                if (raw.equals("true") || raw.equals("false")) {
                    return Boolean.valueOf(raw);
                }
                throw new IllegalArgumentException("expected true or false");
            }

            @Override
            String format(Boolean value) {
                return value.toString();
            }
        });
    }

    public Value<Integer> defineInRange(String key, int def, final int min, final int max) {
        return add(new Value<Integer>(key, def, range(min, max, Integer.MAX_VALUE)) {
            @Override
            Integer parse(String raw) {
                return Math.max(min, Math.min(max, Integer.parseInt(raw)));
            }

            @Override
            String format(Integer value) {
                return value.toString();
            }
        });
    }

    public Value<Double> defineInRange(String key, double def, final double min, final double max) {
        return add(new Value<Double>(key, def, range(min, max, Double.MAX_VALUE)) {
            @Override
            Double parse(String raw) {
                return Math.max(min, Math.min(max, Double.parseDouble(raw)));
            }

            @Override
            String format(Double value) {
                return value.toString();
            }
        });
    }

    public Value<String> define(String key, String def) {
        return add(new Value<String>(key, def, null) {
            @Override
            String parse(String raw) {
                return unquote(raw);
            }

            @Override
            String format(String value) {
                return quote(value);
            }
        });
    }

    public Value<List<String>> defineList(String key, List<String> def) {
        return add(new Value<List<String>>(key, Collections.unmodifiableList(new ArrayList<String>(def)), null) {
            @Override
            List<String> parse(String raw) {
                if (!raw.startsWith("[") || !raw.endsWith("]")) {
                    throw new IllegalArgumentException("expected a [\"...\"] list");
                }
                List<String> out = new ArrayList<String>();
                for (String part : splitList(raw.substring(1, raw.length() - 1))) {
                    out.add(unquote(part));
                }
                return Collections.unmodifiableList(out);
            }

            @Override
            String format(List<String> value) {
                StringBuilder sb = new StringBuilder("[");
                for (int i = 0; i < value.size(); i++) {
                    sb.append(i == 0 ? "" : ", ").append(quote(value.get(i)));
                }
                return sb.append(']').toString();
            }
        });
    }

    /**
     * Reads the file if it exists, then writes it back with every option and comment, so new
     * options appear and removed ones disappear. Unreadable values fall back to their default.
     */
    public List<String> load(File file) {
        List<String> problems = new ArrayList<String>();
        Map<String, String> raw = new LinkedHashMap<String, String>();
        if (file.isFile()) {
            try {
                raw = read(file);
            } catch (IOException | RuntimeException e) {
                problems.add("Could not read " + file + ", using defaults: " + e.getMessage());
            }
        }
        for (Value<?> value : values) {
            value.reset();
            String text = raw.get(value.path);
            if (text != null) {
                try {
                    value.setRaw(text);
                } catch (RuntimeException e) {
                    problems.add(file.getName() + ": " + value.path + " = " + text + " is invalid (" + e.getMessage() + "), using " + value.formatted());
                }
            }
        }
        try {
            write(file);
        } catch (IOException e) {
            problems.add("Could not write " + file + ": " + e.getMessage());
        }
        return problems;
    }

    private <T> Value<T> add(Value<T> value) {
        StringBuilder sb = new StringBuilder();
        for (String p : path) {
            sb.append(p).append('.');
        }
        value.section = sb.length() == 0 ? "" : sb.substring(0, sb.length() - 1);
        value.path = sb + value.key;
        value.comment = comment;
        comment = Collections.emptyList();
        values.add(value);
        return value;
    }

    private static String range(Number min, Number max, Number unbounded) {
        return max.equals(unbounded) ? "Minimum: " + min : "Range: " + min + " ~ " + max;
    }

    private static Map<String, String> read(File file) throws IOException {
        Map<String, String> out = new LinkedHashMap<String, String>();
        BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8));
        try {
            String section = "";
            String line;
            while ((line = in.readLine()) != null) {
                line = stripComment(line).trim();
                if (line.isEmpty()) {
                    continue;
                }
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.substring(1, line.length() - 1).trim();
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                if (key.startsWith("\"")) {
                    key = unquote(key);
                }
                out.put(section.isEmpty() ? key : section + "." + key, line.substring(eq + 1).trim());
            }
        } finally {
            in.close();
        }
        return out;
    }

    private void write(File file) throws IOException {
        File parent = file.getAbsoluteFile().getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("cannot create " + parent);
        }
        Writer out = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8);
        try {
            for (String line : header) {
                out.write("# " + line + "\n");
            }
            String section = null;
            for (Value<?> value : values) {
                if (!value.section.equals(section)) {
                    section = value.section;
                    out.write("\n");
                    if (!section.isEmpty()) {
                        out.write("[" + section + "]\n");
                    }
                }
                String indent = section.isEmpty() ? "" : "\t";
                for (String line : value.comment) {
                    out.write(indent + "# " + line + "\n");
                }
                if (value.range != null) {
                    out.write(indent + "# " + value.range + "\n");
                }
                out.write(indent + key(value.key) + " = " + value.formatted() + "\n");
            }
        } finally {
            out.close();
        }
    }

    private static String key(String key) {
        for (char c : key.toCharArray()) {
            if (!Character.isLetterOrDigit(c) && c != '_' && c != '-') {
                return quote(key);
            }
        }
        return key;
    }

    private static String stripComment(String line) {
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"' && (i == 0 || line.charAt(i - 1) != '\\')) {
                quoted = !quoted;
            } else if (c == '#' && !quoted) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static List<String> splitList(String body) {
        List<String> parts = new ArrayList<String>();
        StringBuilder current = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < body.length(); i++) {
            char c = body.charAt(i);
            if (c == '"' && (i == 0 || body.charAt(i - 1) != '\\')) {
                quoted = !quoted;
            }
            if (c == ',' && !quoted) {
                parts.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        if (current.toString().trim().length() > 0) {
            parts.add(current.toString().trim());
        }
        return parts;
    }

    private static String quote(String s) {
        return "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    private static String unquote(String s) {
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            return s.substring(1, s.length() - 1).replace("\\\"", "\"").replace("\\\\", "\\");
        }
        throw new IllegalArgumentException("expected a quoted string");
    }

    /** One option. Read it with {@link #get()} after the config has been loaded. */
    public abstract static class Value<T> {
        final String key;
        final T def;
        final String range;
        String section;
        String path;
        List<String> comment;
        private T value;

        Value(String key, T def, String range) {
            this.key = key;
            this.def = def;
            this.range = range;
            this.value = def;
        }

        public T get() {
            return value;
        }

        public String path() {
            return path;
        }

        void reset() {
            value = def;
        }

        void setRaw(String raw) {
            value = parse(raw);
        }

        String formatted() {
            return format(value);
        }

        abstract T parse(String raw);

        abstract String format(T value);
    }
}
