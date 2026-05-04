package dev.bagel.bagelrtp.common.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

final class Configs {
    private Configs() {
    }

    static String string(Map<String, Object> root, String key, String fallback) {
        Object value = root.get(key);
        if (value == null) {
            return fallback;
        }
        String text = String.valueOf(value);
        return text.isBlank() ? fallback : text;
    }

    static String nullableString(Map<String, Object> root, String key) {
        Object value = root.get(key);
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value);
        return text.isBlank() ? null : text;
    }

    static int integer(Map<String, Object> root, String key, int fallback) {
        Object value = root.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                return fallback;
            }
        }
        return fallback;
    }

    static Integer nullableInteger(Map<String, Object> root, String key) {
        Object value = root.get(key);
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value instanceof String text && !text.isBlank()) {
            try {
                return Integer.parseInt(text.trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    static boolean bool(Map<String, Object> root, String key, boolean fallback) {
        Object value = root.get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }
        return fallback;
    }

    static List<String> stringList(Map<String, Object> root, String key, List<String> fallback) {
        Object value = root.get(key);
        if (value instanceof Iterable<?> iterable) {
            List<String> values = new ArrayList<>();
            for (Object item : iterable) {
                values.add(String.valueOf(item));
            }
            return List.copyOf(values);
        }
        if (value instanceof String text) {
            return List.of(text);
        }
        return fallback;
    }

    static Map<String, Object> map(Map<String, Object> root, String key) {
        return asMap(root.get(key));
    }

    @SuppressWarnings("unchecked")
    static Map<String, Object> asMap(Object value) {
        if (!(value instanceof Map<?, ?> raw)) {
            return Map.of();
        }
        Map<String, Object> map = new LinkedHashMap<>();
        raw.forEach((key, entryValue) -> map.put(String.valueOf(key), entryValue));
        return map;
    }

    static int inventorySize(int requestedSize, int fallback) {
        int size = requestedSize <= 0 ? fallback : requestedSize;
        size = Math.max(9, Math.min(54, size));
        return size - (size % 9);
    }
}
