package ru.kraj.sibfu.timetable;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Date notes embedded in the timetable's free-text fields. */
final class LessonDateRules {
    private static final String DATE = "(\\d{1,2})\\s*\\.\\s*(\\d{1,2})\\s*\\.\\s*(\\d{4}|\\d{2})";
    private static final Pattern ONLY = Pattern.compile("(?iu)только\\s+" + DATE);
    private static final Pattern RANGE = Pattern.compile("(?iu)с\\s+" + DATE + "\\.?\\s+(?:по|до)\\s+" + DATE);
    private static final Pattern SHORT_START_RANGE = Pattern.compile(
            "(?iu)с\\s+(\\d{1,2})\\s*\\.\\s*(\\d{1,2})\\s*(?:по|до|-)\\s*" + DATE);

    private final List<LocalDate> onlyDates;
    private final List<DateRange> ranges;

    private LessonDateRules(List<LocalDate> onlyDates, List<DateRange> ranges) {
        this.onlyDates = List.copyOf(onlyDates);
        this.ranges = List.copyOf(ranges);
    }

    static LessonDateRules parse(String... fields) {
        List<LocalDate> onlyDates = new ArrayList<>();
        List<DateRange> ranges = new ArrayList<>();
        for (String field : fields) {
            if (field == null || field.isBlank()) {
                continue;
            }
            Matcher only = ONLY.matcher(field);
            while (only.find()) {
                onlyDates.add(date(only, 1));
            }
            Matcher range = RANGE.matcher(field);
            while (range.find()) {
                ranges.add(new DateRange(date(range, 1), date(range, 4)));
            }
            Matcher shortStartRange = SHORT_START_RANGE.matcher(field);
            while (shortStartRange.find()) {
                LocalDate end = date(shortStartRange, 3);
                int startMonth = Integer.parseInt(shortStartRange.group(2));
                int startYear = end.getYear() - (startMonth > end.getMonthValue() ? 1 : 0);
                LocalDate start = LocalDate.of(startYear, startMonth,
                        Integer.parseInt(shortStartRange.group(1)));
                ranges.add(new DateRange(start, end));
            }
        }
        return new LessonDateRules(onlyDates.stream().distinct().collect(Collectors.toList()),
                ranges.stream().distinct().collect(Collectors.toList()));
    }

    boolean includes(LocalDate date) {
        return (onlyDates.isEmpty() || onlyDates.contains(date))
                && (ranges.isEmpty() || ranges.stream().anyMatch(range -> range.includes(date)));
    }

    private static LocalDate date(Matcher matcher, int firstGroup) {
        try {
            int year = Integer.parseInt(matcher.group(firstGroup + 2));
            return LocalDate.of(
                    year < 100 ? 2000 + year : year,
                    Integer.parseInt(matcher.group(firstGroup + 1)),
                    Integer.parseInt(matcher.group(firstGroup)));
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("Invalid date in timetable note", ex);
        }
    }

    private static final class DateRange {
        private final LocalDate from, to;

        DateRange(LocalDate from, LocalDate to) {
            if (to.isBefore(from)) {
                throw new IllegalArgumentException("Timetable date range ends before it starts");
            }
            this.from = from;
            this.to = to;
        }

        boolean includes(LocalDate date) {
            return !date.isBefore(from) && !date.isAfter(to);
        }

        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof DateRange)) return false;
            DateRange that = (DateRange) other;
            return from.equals(that.from) && to.equals(that.to);
        }

        @Override public int hashCode() { return Objects.hash(from, to); }
    }
}
