package ru.kraj.sibfu.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Week {
    private final LocalDate startDate;
    private final int timetableWeek;
    private final List<Day> days;

    public Week(LocalDate startDate, int timetableWeek, List<Day> days) {
        this.startDate = Objects.requireNonNull(startDate, "startDate");
        Objects.requireNonNull(days, "days");
        if (startDate.getDayOfWeek() != DayOfWeek.MONDAY) {
            throw new IllegalArgumentException("Week must start on Monday");
        }
        if (timetableWeek != 1 && timetableWeek != 2) {
            throw new IllegalArgumentException("Timetable week must be 1 or 2");
        }
        if (days.size() != 7) {
            throw new IllegalArgumentException("Week must contain seven days");
        }
        for (int index = 0; index < days.size(); index++) {
            Day day = Objects.requireNonNull(days.get(index), "day");
            if (!day.date().equals(startDate.plusDays(index))) {
                throw new IllegalArgumentException("Week days must be consecutive");
            }
        }
        this.timetableWeek = timetableWeek;
        this.days = Collections.unmodifiableList(new ArrayList<Day>(days));
    }

    public LocalDate startDate() { return startDate; }
    public int timetableWeek() { return timetableWeek; }
    public List<Day> days() { return days; }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Week)) return false;
        Week that = (Week) other;
        return timetableWeek == that.timetableWeek && startDate.equals(that.startDate)
                && days.equals(that.days);
    }

    @Override public int hashCode() { return Objects.hash(startDate, timetableWeek, days); }
    @Override public String toString() { return "Week[" + startDate + ", " + timetableWeek + ", days=" + days + "]"; }
}
