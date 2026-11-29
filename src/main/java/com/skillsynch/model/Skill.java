package com.skillsynch.model;

/** One entry of the master skill list. name is the lowercase key, e.g. "mongodb". */
public record Skill(String name, String displayName, String category) {
}