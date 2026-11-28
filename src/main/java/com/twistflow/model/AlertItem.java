package com.twistflow.model;

/** Satu baris di panel "Perlu Perhatian". */
public record AlertItem(Status level, String text) {
}
