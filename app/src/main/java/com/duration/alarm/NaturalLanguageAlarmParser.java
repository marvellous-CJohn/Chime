package com.duration.alarm;

import android.content.Context;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class NaturalLanguageAlarmParser {
    private static final int AM = 1;
    private static final int PM = 2;

    private NaturalLanguageAlarmParser() {
    }

    public static int createAlarms(Context context, String input) {
        String text = normalize(input);
        List<AlarmPlan> plans = parsePlans(text);
        if (plans.isEmpty()) return 0;

        int created = 0;
        for (AlarmPlan plan : plans) {
            int id = AlarmStore.nextId(context);
            AlarmItem item = new AlarmItem(
                    id,
                    plan.name,
                    Math.max(1, plan.durationSeconds),
                    plan.plannedAt,
                    0,
                    true
            );
            AlarmStore.upsert(context, item);
            AlarmScheduler.schedule(context, item);
            created++;
        }

        if (created > 0) {
            AlarmKeepAliveService.start(context);
        }
        return created;
    }

    public static List<String> previewTimes(String input) {
        List<String> values = new ArrayList<>();
        for (AlarmPlan plan : parsePlans(normalize(input))) {
            values.add(plan.name);
        }
        return values;
    }

    private static List<AlarmPlan> parsePlans(String text) {
        List<AlarmPlan> plans = new ArrayList<>();
        plans.addAll(parseRelativePlans(text));
        plans.addAll(parseClockPlans(text));
        return plans;
    }

    private static List<AlarmPlan> parseRelativePlans(String text) {
        List<AlarmPlan> plans = new ArrayList<>();
        Matcher matcher = Pattern.compile("([零〇一二两三四五六七八九十百0-9]{1,5})\\s*(个)?\\s*(小时|钟头|分钟|分|秒钟|秒)\\s*(之后|以后|后)").matcher(text);
        while (matcher.find()) {
            int value = parseNumber(matcher.group(1));
            String unit = matcher.group(3);
            long seconds;
            if (unit.contains("小时") || unit.contains("钟头")) {
                seconds = value * 3600L;
            } else if (unit.contains("分")) {
                seconds = value * 60L;
            } else {
                seconds = value;
            }
            if (seconds <= 0) continue;
            long plannedAt = System.currentTimeMillis() + seconds * 1000L;
            plans.add(new AlarmPlan("语音提醒 " + formatRelative(value, unit), seconds, plannedAt));
        }
        return plans;
    }

    private static String formatRelative(int value, String unit) {
        if (unit.contains("小时") || unit.contains("钟头")) return value + "小时后";
        if (unit.contains("分")) return value + "分钟后";
        return value + "秒后";
    }

    private static List<AlarmPlan> parseClockPlans(String text) {
        List<TimeMention> mentions = extractTimes(text);
        List<AlarmPlan> plans = new ArrayList<>();
        if (mentions.isEmpty()) return plans;

        boolean tomorrow = containsAny(text, "明天", "次日", "第二天");
        int inheritedPeriod = globalPeriod(text);

        for (TimeMention mention : mentions) {
            int localPeriod = periodNear(text, mention.start, mention.end);
            if (localPeriod != 0) inheritedPeriod = localPeriod;
            int period = localPeriod != 0 ? localPeriod : inheritedPeriod;

            int hour = applyPeriod(mention.hour, period);
            int minute = mention.minute;

            Calendar calendar = Calendar.getInstance(Locale.CHINA);
            calendar.set(Calendar.SECOND, 0);
            calendar.set(Calendar.MILLISECOND, 0);
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            if (tomorrow || calendar.getTimeInMillis() <= System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_MONTH, 1);
            }

            long duration = Math.max(1, (calendar.getTimeInMillis() - System.currentTimeMillis()) / 1000L);
            String name = "语音闹钟 " + String.format(Locale.CHINA, "%02d:%02d", hour, minute);
            plans.add(new AlarmPlan(name, duration, calendar.getTimeInMillis()));
        }
        return plans;
    }

    private static List<TimeMention> extractTimes(String text) {
        List<TimeMention> mentions = new ArrayList<>();
        LinkedHashSet<String> seen = new LinkedHashSet<>();

        Matcher colon = Pattern.compile("(\\d{1,2})\\s*[:：]\\s*(\\d{1,2})").matcher(text);
        while (colon.find()) {
            addMention(mentions, seen, parseInt(colon.group(1)), parseInt(colon.group(2)), colon.start(), colon.end());
        }

        Matcher digitPoint = Pattern.compile("(\\d{1,2})\\s*点\\s*(\\d{1,2})?\\s*(?:分)?").matcher(text);
        while (digitPoint.find()) {
            int minute = digitPoint.group(2) == null || digitPoint.group(2).isEmpty() ? 0 : parseInt(digitPoint.group(2));
            addMention(mentions, seen, parseInt(digitPoint.group(1)), minute, digitPoint.start(), digitPoint.end());
        }

        Matcher chinese = Pattern.compile("([零〇一二两三四五六七八九十0-9]{1,3})点\\s*([零〇一二两三四五六七八九十0-9]{0,3})\\s*(?:分|整)?").matcher(text);
        while (chinese.find()) {
            int hour = parseNumber(chinese.group(1));
            String minuteText = chinese.group(2);
            int minute = minuteText == null || minuteText.isEmpty() ? 0 : parseNumber(minuteText);
            addMention(mentions, seen, hour, minute, chinese.start(), chinese.end());
        }

        mentions.sort((a, b) -> Integer.compare(a.start, b.start));
        return mentions;
    }

    private static void addMention(List<TimeMention> mentions, LinkedHashSet<String> seen, int hour, int minute, int start, int end) {
        if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return;
        String key = String.format(Locale.CHINA, "%02d:%02d@%d", hour, minute, start);
        if (seen.add(key)) {
            mentions.add(new TimeMention(hour, minute, start, end));
        }
    }

    private static int globalPeriod(String text) {
        boolean morning = containsAny(text, "早上", "上午", "清晨", "早晨", "起床");
        boolean evening = containsAny(text, "晚上", "夜里", "夜间", "今晚");
        boolean afternoon = containsAny(text, "下午", "中午");
        if (morning && !evening && !afternoon) return AM;
        if ((evening || afternoon) && !morning) return PM;
        return 0;
    }

    private static int periodNear(String text, int start, int end) {
        int beforeStart = Math.max(0, start - 10);
        int afterEnd = Math.min(text.length(), end + 6);
        String before = text.substring(beforeStart, start);
        String around = text.substring(beforeStart, afterEnd);

        if (containsAny(before, "早上", "上午", "清晨", "早晨") || around.contains("起床")) return AM;
        if (containsAny(before, "晚上", "夜里", "夜间", "今晚", "下午", "中午")) return PM;
        return 0;
    }

    private static int applyPeriod(int hour, int period) {
        if (period == AM) {
            if (hour == 12) return 0;
            return hour;
        }
        if (period == PM && hour < 12) {
            return hour + 12;
        }
        return hour;
    }

    private static boolean containsAny(String text, String... words) {
        for (String word : words) {
            if (text.contains(word)) return true;
        }
        return false;
    }

    private static String normalize(String input) {
        if (input == null) return "";
        return input
                .replace("：", ":")
                .replace("点钟", "点")
                .replace("點鐘", "点")
                .replace("半", "30")
                .replace("一刻", "15")
                .replace("三刻", "45")
                .replace("五十五", "55")
                .replace("五十八", "58")
                .replace("零五", "05")
                .replace("零八", "08");
    }

    private static int parseNumber(String value) {
        if (value == null || value.isEmpty()) return 0;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
        }
        return parseChineseNumber(value);
    }

    private static int parseInt(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private static int parseChineseNumber(String text) {
        if (text == null || text.isEmpty()) return 0;
        if (text.equals("十")) return 10;
        int hundredIndex = text.indexOf("百");
        if (hundredIndex >= 0) {
            String before = text.substring(0, hundredIndex);
            String after = text.substring(hundredIndex + 1);
            int hundreds = before.isEmpty() ? 1 : chineseDigit(before);
            return hundreds * 100 + parseChineseNumber(after);
        }
        int tenIndex = text.indexOf("十");
        if (tenIndex >= 0) {
            String before = text.substring(0, tenIndex);
            String after = text.substring(tenIndex + 1);
            int tens = before.isEmpty() ? 1 : chineseDigit(before);
            int ones = after.isEmpty() ? 0 : chineseDigit(after);
            return tens * 10 + ones;
        }
        if (text.length() > 1) {
            StringBuilder builder = new StringBuilder();
            for (int i = 0; i < text.length(); i++) {
                builder.append(chineseDigit(String.valueOf(text.charAt(i))));
            }
            try {
                return Integer.parseInt(builder.toString());
            } catch (NumberFormatException ignored) {
            }
        }
        return chineseDigit(text);
    }

    private static int chineseDigit(String digit) {
        switch (digit) {
            case "零":
            case "〇":
                return 0;
            case "一":
                return 1;
            case "二":
            case "两":
                return 2;
            case "三":
                return 3;
            case "四":
                return 4;
            case "五":
                return 5;
            case "六":
                return 6;
            case "七":
                return 7;
            case "八":
                return 8;
            case "九":
                return 9;
            default:
                return parseInt(digit);
        }
    }

    private static final class AlarmPlan {
        final String name;
        final long durationSeconds;
        final long plannedAt;

        AlarmPlan(String name, long durationSeconds, long plannedAt) {
            this.name = name;
            this.durationSeconds = durationSeconds;
            this.plannedAt = plannedAt;
        }
    }

    private static final class TimeMention {
        final int hour;
        final int minute;
        final int start;
        final int end;

        TimeMention(int hour, int minute, int start, int end) {
            this.hour = hour;
            this.minute = minute;
            this.start = start;
            this.end = end;
        }
    }
}
