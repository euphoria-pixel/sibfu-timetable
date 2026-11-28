package ru.kraj.sibfu.model;

import java.time.Duration;
import java.time.LocalTime;
import java.util.Objects;

public final class Lesson {
    private final String subject, teacher, building, room, place, typeDescription;
    private final LessonType type;
    private final boolean sync;
    private final LocalTime startTime, endTime;

    public Lesson(String subject, LessonType type, String teacher, boolean sync,
                  String building, String room, LocalTime startTime, LocalTime endTime,
                  String place, String typeDescription) {
        if (subject == null || subject.trim().isEmpty()) {
            throw new IllegalArgumentException("Lesson subject must not be blank");
        }
        this.subject = subject;
        this.type = Objects.requireNonNull(type, "type");
        this.teacher = teacher;
        this.sync = sync;
        this.building = building;
        this.room = room;
        this.startTime = Objects.requireNonNull(startTime, "startTime");
        this.endTime = Objects.requireNonNull(endTime, "endTime");
        this.place = place;
        this.typeDescription = typeDescription;
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Lesson end time must be after start time");
        }
    }

    public Lesson(String subject, LessonType type, String teacher, boolean sync,
                  String building, String room, LocalTime startTime, LocalTime endTime) {
        this(subject, type, teacher, sync, building, room, startTime, endTime, "", "");
    }

    public String subject() { return subject; }
    public LessonType type() { return type; }
    public String teacher() { return teacher; }
    public boolean sync() { return sync; }
    public String building() { return building; }
    public String room() { return room; }
    public LocalTime startTime() { return startTime; }
    public LocalTime endTime() { return endTime; }
    public String place() { return place; }
    public String typeDescription() { return typeDescription; }
    public Duration duration() { return Duration.between(startTime, endTime); }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Lesson)) return false;
        Lesson that = (Lesson) other;
        return sync == that.sync && subject.equals(that.subject) && type == that.type
                && Objects.equals(teacher, that.teacher) && Objects.equals(building, that.building)
                && Objects.equals(room, that.room) && startTime.equals(that.startTime)
                && endTime.equals(that.endTime) && Objects.equals(place, that.place)
                && Objects.equals(typeDescription, that.typeDescription);
    }

    @Override public int hashCode() {
        return Objects.hash(subject, type, teacher, sync, building, room, startTime, endTime,
                place, typeDescription);
    }

    @Override public String toString() {
        return "Lesson[" + subject + ", " + startTime + "-" + endTime + "]";
    }
}
