package com.duration.alarm;

public class AlarmItem {
    public int id;
    public String name;
    public long durationSeconds;
    public long plannedAt;
    public int soundIndex;
    public boolean enabled;

    public AlarmItem(int id, String name, long durationSeconds, long plannedAt, int soundIndex, boolean enabled) {
        this.id = id;
        this.name = name;
        this.durationSeconds = durationSeconds;
        this.plannedAt = plannedAt;
        this.soundIndex = soundIndex;
        this.enabled = enabled;
    }
}
