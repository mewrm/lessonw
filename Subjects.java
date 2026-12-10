package ru.schoolwidget.core;

import java.util.Locale;

/** Список предметов для выбора и подбор значка-эмодзи. */
public final class Subjects {
    private Subjects() {}

    public static final String[] PRESETS = {
            "Разговоры о важном", "Математика", "Русский язык", "Литература", "Иностранный язык",
            "История", "География", "Биология", "Информатика", "Физкультура", "Музыка", "ИЗО", "Труд",
            "Алгебра", "Геометрия", "Физика", "Химия", "Обществознание", "ОБЗР", "Технология"
    };

    public static String emojiFor(String name) {
        String s = name == null ? "" : name.toLowerCase(Locale.ROOT).trim();
        if (s.contains("разговор")) return "💬";
        if (s.contains("матем") || s.contains("алгебр") || s.contains("геометр")) return "🧮";
        if (s.contains("русск") || s.contains("письм")) return "📝";
        if (s.contains("литер") || s.contains("чтение")) return "📖";
        if (s.contains("иностр") || s.contains("англ") || s.contains("немец") || s.contains("франц")
                || s.contains("испан") || s.contains("китай") || s.contains("язык")) return "🌍";
        if (s.contains("истор")) return "🏛";
        if (s.contains("общество")) return "👥";
        if (s.contains("труд") || s.contains("технолог")) return "🔨";
        if (s.contains("музык")) return "🎵";
        if (s.contains("информ")) return "💻";
        if (s.contains("физкульт") || s.contains("физ-ра") || s.contains("спорт")) return "🏃";
        if (s.contains("физик")) return "⚛";
        if (s.contains("хим")) return "🧪";
        if (s.contains("биолог") || s.contains("природ")) return "🌿";
        if (s.contains("географ")) return "🗺";
        if (s.equals("изо") || s.contains("изобраз") || s.contains("рисов")) return "🎨";
        if (s.contains("обж") || s.contains("обзр")) return "🛟";
        return "📚";
    }
}
