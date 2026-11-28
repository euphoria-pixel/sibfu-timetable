package ru.kraj.sibfu.model;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class Day {
    private final LocalDate date;
    private final List<Lesson> lessons;

    public Day(LocalDate date, List<Lesson> lessons) {
        this.date = Objects.requireNonNull(date, "date");
        this.lessons = Collections.unmodifiableList(new ArrayList<Lesson>(lessons));
        if (this.lessons.contains(null)) {
            throw new NullPointerException("lessons contains null");
        }
    }

    public LocalDate date() { return date; }
    public List<Lesson> lessons() { return lessons; }
    public DayOfWeek dayOfWeek() { return date.getDayOfWeek(); }
    public boolean isFree() { return lessons.isEmpty(); }
    public int lessonsCount() { return lessons.size(); }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Day)) return false;
        Day that = (Day) other;
        return date.equals(that.date) && lessons.equals(that.lessons);
    }

    @Override public int hashCode() { return Objects.hash(date, lessons); }
    @Override public String toString() { return "Day[" + date + ", lessons=" + lessons + "]"; }
}
