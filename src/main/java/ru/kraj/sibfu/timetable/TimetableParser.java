package ru.kraj.sibfu.timetable;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import ru.kraj.sibfu.exception.TimetableException;
import ru.kraj.sibfu.model.Lesson;
import ru.kraj.sibfu.model.LessonType;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class TimetableParser {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("H:mm");
    private final ObjectMapper mapper = new ObjectMapper();

    List<Map<String, String>> parseGroups(String json) {
        try {
            return mapper.readValue(
                    json,
                    new TypeReference<List<Map<String, String>>>() {}
            );
        } catch (JsonProcessingException e) {
            throw new TimetableException(
                    "Failed to parse institutes", e
            );
        }
    }

    List<ScheduledLesson> parseTimetable(String json, String expectedGroup) {
        final JsonNode response;
        try {
            response = mapper.readTree(json);
        } catch (JsonProcessingException e) {
            throw new TimetableException("Failed to parse timetable", e);
        }

        if (response == null || !expectedGroup.equals(response.path("target").asText())) {
            throw new TimetableException("Timetable response is for a different group");
        }

        JsonNode timetable = response.path("timetable");
        if (!timetable.isArray()) {
            throw new TimetableException("Timetable response has no lessons array");
        }

        List<ScheduledLesson> result = new ArrayList<>();
        for (int index = 0; index < timetable.size(); index++) {
            JsonNode item = timetable.get(index);
            try {
                int day = Integer.parseInt(item.path("day").asText());
                int week = Integer.parseInt(item.path("week").asText());
                if (day < 1 || day > 7 || week < 1 || week > 2) {
                    throw new IllegalArgumentException("Invalid day or week number");
                }

                String[] time = item.path("time").asText().split("\\s*-\\s*", 2);
                if (time.length != 2) {
                    throw new IllegalArgumentException("Invalid lesson time");
                }

                String rawType = item.path("type").asText("");
                Lesson lesson = new Lesson(
                        item.path("subject").asText(""),
                        lessonType(rawType),
                        item.path("teacher").asText(""),
                        "синхронно".equalsIgnoreCase(item.path("sync").asText("")),
                        item.path("building").asText(""),
                        item.path("room").asText(""),
                        LocalTime.parse(time[0], TIME_FORMAT),
                        LocalTime.parse(time[1], TIME_FORMAT),
                        item.path("place").asText(""),
                        rawType
                );
                result.add(new ScheduledLesson(day, week, lesson,
                        LessonDateRules.parse(lesson.subject(), lesson.typeDescription(),
                                lesson.place(), lesson.room(), lesson.teacher())));
            } catch (RuntimeException e) {
                throw new TimetableException("Invalid timetable lesson at index " + index, e);
            }
        }
        return List.copyOf(result);
    }

    private LessonType lessonType(String rawType) {
        String type = rawType.trim().toLowerCase(Locale.ROOT);
        boolean lecture = type.contains("лекция");
        boolean practical = type.contains("пр.занятие") || type.contains("пр. занятие")
                || type.contains("практическое занятие");
        boolean lab = type.contains("лаб. работа") || type.contains("лаб.работа")
                || type.contains("лабораторная работа");

        if ((lecture && (practical || lab)) || (practical && lab)) {
            return LessonType.MIXED;
        }
        if (type.contains("военной подготовки")) {
            return LessonType.MILITARY;
        }
        if (type.startsWith("практика")) {
            return LessonType.PRACTICE;
        }
        if (lab) {
            return LessonType.LAB;
        }
        if (practical) {
            return LessonType.PRACTICAL;
        }
        if (lecture) {
            return LessonType.LECTURE;
        }
        return LessonType.UNKNOWN;
    }
}
