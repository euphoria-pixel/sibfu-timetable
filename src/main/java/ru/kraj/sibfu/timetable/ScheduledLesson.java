package ru.kraj.sibfu.timetable;

import ru.kraj.sibfu.model.Lesson;
import java.time.LocalDate;

final class ScheduledLesson {
    private final int day, week;
    private final Lesson lesson;
    private final LessonDateRules dateRules;

    ScheduledLesson(int day, int week, Lesson lesson, LessonDateRules dateRules) {
        this.day = day;
        this.week = week;
        this.lesson = lesson;
        this.dateRules = dateRules;
    }

    int day() { return day; }
    int week() { return week; }
    Lesson lesson() { return lesson; }
    boolean occursOn(LocalDate date) { return dateRules.includes(date); }
}
