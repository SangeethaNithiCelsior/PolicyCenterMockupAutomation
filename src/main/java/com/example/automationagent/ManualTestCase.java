package com.example.automationagent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ManualTestCase {

    private final String title;
    private final List<String> steps;
    private final List<String> expectedResults;

    public ManualTestCase(String title, List<String> steps, List<String> expectedResults) {
        this.title = title != null ? title.trim() : "Manual Test Case";
        this.steps = steps != null ? new ArrayList<>(steps) : new ArrayList<>();
        this.expectedResults = expectedResults != null ? new ArrayList<>(expectedResults) : new ArrayList<>();
    }

    public String getTitle() {
        return title;
    }

    public List<String> getSteps() {
        return Collections.unmodifiableList(steps);
    }

    public List<String> getExpectedResults() {
        return Collections.unmodifiableList(expectedResults);
    }
}
