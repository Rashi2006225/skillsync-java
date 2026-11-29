package com.skillsynch.model;

import java.util.List;

/**
 * Result of matching one student against one opportunity.
 * score    : 0 to 100
 * eligible : false if any blocker exists (low CGPA, wrong branch, missing mandatory skill)
 * matched  : required skills the student meets fully
 * partial  : skills the student has, but below the required level
 * missing  : skills the student does not have at all
 * blockers : human-readable reasons for not being eligible
 */
public record MatchResult(double score, boolean eligible,
                          List<String> matched, List<String> partial,
                          List<String> missing, List<String> blockers) {
}