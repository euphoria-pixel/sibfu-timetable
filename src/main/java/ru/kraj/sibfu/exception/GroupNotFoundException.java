package ru.kraj.sibfu.exception;

public class GroupNotFoundException extends TimetableException {

    private final String group;

    public GroupNotFoundException(String group) {
        super("Group not found: " + group);
        this.group = group;
    }

    public String getGroup() {
        return group;
    }
}
