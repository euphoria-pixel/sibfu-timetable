package ru.kraj.sibfu.exception;

public class InstituteNotFoundException extends TimetableException {

    private final String institute;

    public InstituteNotFoundException(String institute) {
        super("Institute not found: " + institute);
        this.institute = institute;
    }

    public String getInstitute() {
        return institute;
    }
}
