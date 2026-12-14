package com.ykskocluk.task;

import java.util.List;

public interface Catalog {
    record Topic(int id, int course, String subject, String name) {}
    List<Topic> topics();
    boolean matches(int topic, int course);
}
