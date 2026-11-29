package com.skillsynch.service;

import com.skillsynch.model.Skill;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds skills from the master list inside resume text. Pure logic, no database and no files.
 * It finds which skills are mentioned; it cannot know how good the student is, so the level
 * is only a suggestion based on how often the skill appears.
 */
public class SkillExtractor {

    /** A skill found in a resume. suggestedLevel is only a starting point for the student. */
    public record SuggestedSkill(String name, String displayName, int mentions, int suggestedLevel) {
    }

    // Other ways of writing a skill. The skill key itself (for example "java") is always searched too.
    private static final Map<String, List<String>> ALIASES = Map.ofEntries(
            Map.entry("c++", List.of("cpp", "c plus plus")),
            Map.entry("go", List.of("golang", "go lang")),
            Map.entry("javascript", List.of("java script", "ecmascript", "es6")),
            Map.entry("html", List.of("html5")),
            Map.entry("css", List.of("css3")),
            Map.entry("react", List.of("reactjs", "react.js")),
            Map.entry("nextjs", List.of("next.js", "next js")),
            Map.entry("nodejs", List.of("node.js", "node js")),
            Map.entry("rest api", List.of("rest apis", "restful api", "restful apis", "restful")),
            Map.entry("spring boot", List.of("springboot")),
            Map.entry("postgresql", List.of("postgres")),
            Map.entry("mongodb", List.of("mongo db")),
            Map.entry("git", List.of("github", "gitlab")),
            Map.entry("aws", List.of("amazon web services")),
            Map.entry("linux", List.of("ubuntu")),
            Map.entry("data analysis", List.of("data analytics", "data analyst")),
            Map.entry("dsa", List.of("data structures and algorithms", "data structures & algorithms",
                    "data structures")),
            Map.entry("oop", List.of("oops", "object oriented programming", "object-oriented programming",
                    "object oriented", "object-oriented")),
            Map.entry("dbms", List.of("database management system", "database management systems")),
            Map.entry("operating systems", List.of("operating system")),
            Map.entry("computer networks", List.of("computer networking", "computer network"))
    );

    // Skills whose name is also an ordinary letter or word ("C", "Go"). They are counted only when written
    // with a capital letter and placed in a list, such as "Java, C, Python" or "C/C++".
    private static final Map<String, String> AMBIGUOUS = Map.of("c", "C", "go", "Go");

    private static final String BEFORE = "(?<![a-z0-9+#])";
    private static final String AFTER = "(?![a-z0-9+#])";

    public List<SuggestedSkill> extract(String text, List<Skill> masterList) {
        String original = text.replace('\u00a0', ' ');
        String lower = original.toLowerCase(Locale.ROOT);

        List<SuggestedSkill> found = new ArrayList<>();
        for (Skill skill : masterList) {
            int mentions = 0;

            Pattern normal = patternFor(skill.name());
            if (normal != null) {
                mentions += count(normal, lower);
            }
            String capital = AMBIGUOUS.get(skill.name());
            if (capital != null) {
                mentions += count(listContext(capital), original);
            }

            if (mentions > 0) {
                found.add(new SuggestedSkill(skill.name(), skill.displayName(), mentions, levelFor(mentions)));
            }
        }

        found.sort(Comparator.comparingInt(SuggestedSkill::mentions).reversed()
                .thenComparing(SuggestedSkill::displayName));
        return found;
    }

    /** One mention gives level 2, two or three give 3, four or more give 4. Never 5: experts must say so themselves. */
    static int levelFor(int mentions) {
        if (mentions >= 4) {
            return 4;
        }
        return mentions >= 2 ? 3 : 2;
    }

    private static Pattern patternFor(String key) {
        List<String> terms = new ArrayList<>();
        if (!AMBIGUOUS.containsKey(key)) {
            terms.add(key);
        }
        terms.addAll(ALIASES.getOrDefault(key, List.of()));
        if (terms.isEmpty()) {
            return null;
        }

        terms.sort(Comparator.comparingInt(String::length).reversed()); // longest first: "react.js" before "react"
        List<String> parts = new ArrayList<>();
        for (String term : terms) {
            List<String> words = new ArrayList<>();
            for (String word : term.split(" ")) {
                words.add(Pattern.quote(word));
            }
            parts.add(String.join("\\s+", words));
        }
        return Pattern.compile(BEFORE + "(?:" + String.join("|", parts) + ")" + AFTER);
    }

    private static Pattern listContext(String word) {
        String w = Pattern.quote(word);
        return Pattern.compile(
                "[,/|;:(\u2022\u00b7]\\s*" + w + "(?![A-Za-z0-9+#])"
                        + "|(?<![A-Za-z0-9+#])" + w + "(?=\\s*[,/|;:)\u2022\u00b7])");
    }

    private static int count(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        int n = 0;
        while (m.find()) {
            n++;
        }
        return n;
    }
}