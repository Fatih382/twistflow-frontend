package com.twistflow.model;

/** Pekerjaan yang akan dibagikan ke pengrajin. */
public record AssignmentJob(String orderCode, String batchName, String product, String dueDate, int remainingPcs, String skill, double ropePerPcs) {
}
