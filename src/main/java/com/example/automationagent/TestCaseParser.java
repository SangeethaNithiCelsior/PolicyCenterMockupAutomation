package com.example.automationagent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TestCaseParser {

    private static final Pattern STEP_PATTERN = Pattern.compile("^\\s*\\d+\\.\\s*(.*)$");
    private static final Pattern EXPECTED_PATTERN = Pattern.compile("^(Expected|Expected result|Expected results)[:\\-\\s]*(.*)$", Pattern.CASE_INSENSITIVE);

    public static ManualTestCase parse(Path sourcePath) throws IOException {
        List<String> lines = Files.readAllLines(sourcePath);
        return parse(lines);
    }

    public static ManualTestCase parse(List<String> lines) {
        String title = "Manual Test Case";
        List<String> steps = new ArrayList<>();
        List<String> expectedResults = new ArrayList<>();

        boolean titleCaptured = false;
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) {
                continue;
            }

            Matcher expectedMatcher = EXPECTED_PATTERN.matcher(line);
            if (expectedMatcher.matches()) {
                String expected = expectedMatcher.group(2).trim();
                if (!expected.isEmpty()) {
                    expectedResults.add(expected);
                }
                continue;
            }

            Matcher stepMatcher = STEP_PATTERN.matcher(line);
            if (stepMatcher.matches()) {
                steps.add(stepMatcher.group(1).trim());
                continue;
            }

            if (!titleCaptured) {
                title = line;
                titleCaptured = true;
            } else {
                steps.add(line);
            }
        }

        return new ManualTestCase(title, steps, expectedResults);
    }
}
