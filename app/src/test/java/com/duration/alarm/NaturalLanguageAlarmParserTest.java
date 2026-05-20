package com.duration.alarm;

public class NaturalLanguageAlarmParserTest {
    public static void main(String[] args) {
        check("帮我设置一个早上7:55，8:00的闹钟", "语音闹钟 07:55,语音闹钟 08:00");
        check("帮我设置一个晚上7:55，8:00的闹钟", "语音闹钟 19:55,语音闹钟 20:00");
        check("明天早上七点五十五，八点钟叫醒我", "语音闹钟 07:55,语音闹钟 08:00");
        check("下午三点半和四点提醒我", "语音闹钟 15:30,语音闹钟 16:00");
        check("10秒钟之后提醒我", "语音提醒 10秒后");
        check("1个小时之后提醒我", "语音提醒 1小时后");
        check("25分钟之后提醒我休息", "语音提醒 25分钟后");
    }

    private static void check(String input, String expected) {
        String actual = String.join(",", NaturalLanguageAlarmParser.previewTimes(input));
        if (!expected.equals(actual)) {
            throw new AssertionError(input + " expected " + expected + " but got " + actual);
        }
        System.out.println(input + " -> " + actual);
    }
}
