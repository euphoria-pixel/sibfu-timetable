package ru.kraj.sibfu.timetable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Browses SFU groups before a student chooses one. */
public final class TimetableCatalog {
    private static final Pattern BACHELOR_GROUP = Pattern.compile("\\d{2}-\\d+(?:[/\\-]\\d+)*Б");

    private static final class CourseLabel {
        private final int number, order;
        private final String level;

        CourseLabel(int number, String level, int order) {
            this.number = number;
            this.level = level;
            this.order = order;
        }

        int number() { return number; }
        int order() { return order; }
        String displayName() {
            return number + " курс (" + level + ")";
        }

        @Override public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof CourseLabel)) return false;
            CourseLabel that = (CourseLabel) other;
            return number == that.number && order == that.order && level.equals(that.level);
        }

        @Override public int hashCode() { return Objects.hash(number, level, order); }
    }

    private final TimetableClient client = new TimetableClient();
    private final TimetableParser parser = new TimetableParser();
    private volatile List<Map<String, String>> groups;
    private volatile String snapshotJson;

    public TimetableCatalog() {
        refresh();
    }

    private TimetableCatalog(String json) {
        loadSnapshot(json);
    }

    /** Loads a previously saved catalog without a network request. */
    public static TimetableCatalog fromJson(String json) {
        return new TimetableCatalog(json);
    }

    /** Replaces the catalog only after a complete successful download and parse. */
    public synchronized void refresh() {
        loadSnapshot(client.fetchGroups());
    }

    public synchronized void loadSnapshot(String json) {
        List<Map<String, String>> updated = List.copyOf(parser.parseGroups(
                Objects.requireNonNull(json, "json")));
        groups = updated;
        snapshotJson = json;
    }

    public String snapshotJson() {
        return snapshotJson;
    }

    public List<String> getInstitutes() {
        return groups.stream()
                .map(group -> group.get("institute"))
                .distinct()
                .collect(Collectors.collectingAndThen(Collectors.toList(), List::copyOf));
    }

    private static String fullInstituteName(String institute) {
        return InstituteAbbreviations.BY_ABBREVIATION.getOrDefault(institute, institute);
    }

    private static CourseLabel courseLabel(Map<String, String> group) {
        int course = Integer.parseInt(group.get("course"));
        if (course == 7 || course == 8) {
            return new CourseLabel(course - 6, "Магистратура", 2);
        }
        if (BACHELOR_GROUP.matcher(group.get("name")).find()) {
            return new CourseLabel(course, "Бакалавриат", 0);
        }
        if (course == 6) {
            return new CourseLabel(course, "Специалитет", 1);
        }
        return new CourseLabel(course, "Не определено", 3);
    }

    public List<String> getCoursesByInstitute(String institute) {
        String fullName = fullInstituteName(Objects.requireNonNull(institute, "institute"));
        return groups.stream()
                .filter(group -> group.get("institute").equals(fullName))
                .map(TimetableCatalog::courseLabel)
                .distinct()
                .sorted(Comparator.comparingInt(CourseLabel::order)
                        .thenComparingInt(CourseLabel::number))
                .map(CourseLabel::displayName)
                .collect(Collectors.collectingAndThen(Collectors.toList(), List::copyOf));
    }

    public List<String> getGroupsByInstituteAndCourse(String institute, String course) {
        String fullName = fullInstituteName(Objects.requireNonNull(institute, "institute"));
        Objects.requireNonNull(course, "course");
        return groups.stream()
                .filter(group -> group.get("institute").equals(fullName))
                .filter(group -> courseLabel(group).displayName().equals(course))
                .map(group -> group.get("name"))
                .distinct()
                .sorted()
                .collect(Collectors.collectingAndThen(Collectors.toList(), List::copyOf));
    }

    public List<String> getGroupsByInstitureAndCourse(String institute, String course) {
        return getGroupsByInstituteAndCourse(institute, course);
    }

    boolean containsGroup(String institute, String group) {
        String fullName = fullInstituteName(institute);
        return groups.stream().filter(entry ->
                entry.get("institute").equals(fullName) && entry.get("name").equals(group))
                .count() == 1;
    }
}
