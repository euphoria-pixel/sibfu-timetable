package ru.kraj.sibfu.timetable;

import java.util.Map;
import java.util.stream.Collectors;

public final class InstituteAbbreviations {

    public static final Map<String, String> BY_FULL_NAME = Map.ofEntries(
            Map.entry("Военно-инженерный институт", "ВИИ"),
            Map.entry("Гуманитарный институт", "ГИ"),
            Map.entry("Инженерно-строительный институт", "ИСИ"),
            Map.entry("Институт архитектуры и дизайна", "ИАиД"),
            Map.entry("Институт инженерной физики и радиоэлектроники", "ИИФиРЭ"),
            Map.entry("Институт космических и информационных технологий", "ИКИТ"),
            Map.entry("Институт математики и фундаментальной информатики", "ИМиФИ"),
            Map.entry("Институт нефти и газа", "ИНиГ"),
            Map.entry("Институт педагогики, психологии и социологии", "ИППС"),
            Map.entry("Институт торговли и сферы услуг", "ИТиСУ"),
            Map.entry("Институт управления бизнес-процессами", "ИУБП"),
            Map.entry("Институт физической культуры, спорта и туризма", "ИФКСиТ"),
            Map.entry("Институт филологии и языковой коммуникации", "ИФиЯК"),
            Map.entry("Институт фундаментальной биологии и биотехнологии", "ИФБиБТ"),
            Map.entry("Институт цветных металлов и материаловедения", "ИЦМиМ"),
            Map.entry("Институт экологии и географии", "ИЭиГ"),
            Map.entry("Институт экономики, государственного управления и финансов", "ИЭГУиФ"),
            Map.entry("Политехнический институт", "ПИ"),
            Map.entry("Проектный офис новых образовательных практик", "ПОНОП"),
            Map.entry("Юридический институт", "ЮИ")
    );

    public static final Map<String, String> BY_ABBREVIATION = BY_FULL_NAME.entrySet()
            .stream()
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getValue, Map.Entry::getKey));

    private InstituteAbbreviations() {
    }
}
