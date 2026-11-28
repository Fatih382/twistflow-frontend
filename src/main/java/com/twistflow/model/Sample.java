package com.twistflow.model;

import java.util.List;

/** Master sampel dari buyer. */
public record Sample(String code, String name, String version, String buyer, int workDays, SampleStatus status, List<Revision> revisions) {
}
