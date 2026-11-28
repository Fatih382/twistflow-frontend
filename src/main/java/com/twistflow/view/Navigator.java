package com.twistflow.view;

/** Dipakai layar untuk berpindah ke layar lain lewat nama menu. */
@FunctionalInterface
public interface Navigator {

    void go(String menuName);
}
