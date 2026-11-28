package ru.kraj.sibfu.timetable;

import ru.kraj.sibfu.exception.GroupNotFoundException;
import ru.kraj.sibfu.model.Day;
import ru.kraj.sibfu.model.Lesson;
import ru.kraj.sibfu.model.Week;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

public final class Timetable {

    public static final ZoneId UNIVERSITY_ZONE = ZoneId.of("Asia/Krasnoyarsk");

    private final String group;
    private final LessonDateRules groupDateRules;
    private final TimetableCatalog catalog;

    private final TimetableClient client =
            new TimetableClient();

    private final TimetableParser parser =
            new TimetableParser();

    private List<ScheduledLesson> timetable;
    private Instant timetableUpdatedAt;
    private String timetableJson;

    public Timetable(String institute, String group) {
        this(institute, group, new TimetableCatalog());
    }

    public Timetable(String institute, String group, TimetableCatalog catalog) {
        this.group = Objects.requireNonNull(group, "group");
        this.groupDateRules = LessonDateRules.parse(group);
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        if (!catalog.containsGroup(Objects.requireNonNull(institute, "institute"), group)) {
            throw new GroupNotFoundException(group + " in " + institute);
        }
    }

    public List<String> getInstitutes() {
        return catalog.getInstitutes();
    }

    public List<String> getCoursesByInstitute(String institute) {
        return catalog.getCoursesByInstitute(institute);
    }

    public List<String> getGroupsByInstitureAndCourse(String institute, String course) {
        return catalog.getGroupsByInstituteAndCourse(institute, course);
    }

    public List<String> getGroupsByInstituteAndCourse(String institute, String course) {
        return catalog.getGroupsByInstituteAndCourse(institute, course);
    }

    private synchronized List<ScheduledLesson> timetable() {
        if (timetable == null) {
            refreshTimetable();
        }
        return timetable;
    }

    /** Refreshes lessons atomically; a failed request leaves the previous snapshot intact. */
    public synchronized void refreshTimetable() {
        loadSnapshot(client.fetchTimetable(group), Instant.now());
    }

    /** Loads a saved response and its original fetch time without a network request. */
    public synchronized void loadSnapshot(String json, Instant fetchedAt) {
        Objects.requireNonNull(fetchedAt, "fetchedAt");
        List<ScheduledLesson> updated = parser.parseTimetable(
                Objects.requireNonNull(json, "json"), group);
        timetable = updated;
        timetableJson = json;
        timetableUpdatedAt = fetchedAt;
    }

    public synchronized Optional<String> snapshotJson() {
        return Optional.ofNullable(timetableJson);
    }

    /** Empty until the first successful timetable load. */
    public synchronized Optional<Instant> getTimetableUpdatedAt() {
        return Optional.ofNullable(timetableUpdatedAt);
    }

    private int timetableWeek(LocalDate date) {
        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate academicStart = LocalDate.of(date.getYear(), 9, 1)
                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        if (monday.isBefore(academicStart)) {
            academicStart = LocalDate.of(date.getYear() - 1, 9, 1)
                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        }
        long weeksSinceStart = ChronoUnit.WEEKS.between(academicStart, monday);
        return weeksSinceStart % 2 == 0 ? 1 : 2;
    }

    private static boolean inCurrentAcademicYear(LocalDate date) {
        LocalDate today = LocalDate.now(UNIVERSITY_ZONE);
        int year = today.getMonthValue() >= 9 ? today.getYear() : today.getYear() - 1;
        LocalDate start = LocalDate.of(year, 9, 1);
        return !date.isBefore(start) && date.isBefore(start.plusYears(1));
    }

    private static void requireCurrentAcademicYear(LocalDate date) {
        if (!inCurrentAcademicYear(date)) {
            throw new IllegalArgumentException(
                    "Timetable is only available for the current academic year");
        }
    }

    public Day getDaySchedule(LocalDate date) {
        Objects.requireNonNull(date, "date");
        return getDaySchedule(date, timetableWeek(date));
    }

    public Day getDaySchedule(LocalDate date, int timetableWeek) {
        Objects.requireNonNull(date, "date");
        requireCurrentAcademicYear(date);
        if (timetableWeek != 1 && timetableWeek != 2) {
            throw new IllegalArgumentException("Timetable week must be 1 or 2");
        }

        return scheduleForDay(date, timetableWeek);
    }

    private Day scheduleForDay(LocalDate date, int timetableWeek) {
        int day = date.getDayOfWeek().getValue();
        List<Lesson> lessons = timetable().stream()
                .filter(entry -> groupDateRules.includes(date)
                        && entry.day() == day && entry.week() == timetableWeek
                        && entry.occursOn(date))
                .map(ScheduledLesson::lesson)
                .sorted(Comparator.comparing(Lesson::startTime)
                        .thenComparing(Lesson::endTime))
                .collect(Collectors.collectingAndThen(Collectors.toList(), List::copyOf));
        return new Day(date, lessons);
    }

    public Week getWeekSchedule(LocalDate date) {
        Objects.requireNonNull(date, "date");
        return getWeekSchedule(date, timetableWeek(date));
    }

    public Week getWeekSchedule(LocalDate date, int timetableWeek) {
        Objects.requireNonNull(date, "date");
        requireCurrentAcademicYear(date);
        if (timetableWeek != 1 && timetableWeek != 2) {
            throw new IllegalArgumentException("Timetable week must be 1 or 2");
        }

        LocalDate monday = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        List<Day> days = java.util.stream.IntStream.range(0, 7)
                .mapToObj(offset -> {
                    LocalDate day = monday.plusDays(offset);
                    return inCurrentAcademicYear(day)
                            ? scheduleForDay(day, timetableWeek)
                            : new Day(day, List.of());
                })
                .collect(Collectors.collectingAndThen(Collectors.toList(), List::copyOf));
        return new Week(monday, timetableWeek, days);
    }
}
