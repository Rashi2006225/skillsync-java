package com.skillsynch.model;

/**
 * A skill an opportunity needs.
 * minLevel: level expected (1-5), weight: importance (1-5),
 * mandatory: if true, a student missing this skill is not eligible.
 */
public record RequiredSkill(String name, int minLevel, int weight, boolean mandatory) {
}
