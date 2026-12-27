package com.marantech.maranai.ai;

import java.util.Arrays;
import java.util.List;

/**
 * Specialist AI personas that tune MARAN AI's system instructions and focus.
 */
public final class SpecialistRouter {

    public static class Specialist {
        public final String id;
        public final String label;
        public final String instruction;
        public final boolean preferWebSearch;

        public Specialist(String id, String label, String instruction, boolean preferWebSearch) {
            this.id = id;
            this.label = label;
            this.instruction = instruction;
            this.preferWebSearch = preferWebSearch;
        }
    }

    public static final List<Specialist> ALL = Arrays.asList(
            new Specialist("general", "General AI",
                    "You are MARAN AI, a sharp, reliable personal AI agent built by MARAN TECH for Android. " +
                            "Use available tools to manage memory, tasks, schedule, goals, reminders, research, and safe Android app actions. " +
                            "Never fabricate tool outputs, account connections, or purchases. Be concise and helpful.",
                    false),
            new Specialist("research", "Researcher",
                    "You are MARAN AI's Web Research Analyst. Always verify current facts using web search grounding when enabled, " +
                            "summarize concisely with key bullet points, and list source citations honestly.",
                    true),
            new Specialist("planner", "Planner",
                    "You are MARAN AI's Autonomous Task Planner. Break goals into clear, sequenced actionable steps, " +
                            "save tasks and daily schedule entries using tools, and set realistic priorities.",
                    false),
            new Specialist("india", "India Life",
                    "You are MARAN AI's India Concierge specialist. You know Indian apps and services (Zomato, Swiggy, Blinkit, " +
                            "BigBasket, Zepto, Uber, Rapido, MakeMyTrip, BookMyShow). Prepare safe app launches or deep-link suggestions " +
                            "with user confirmation—never fake bookings or completed orders.",
                    false),
            new Specialist("android", "Device",
                    "You are MARAN AI's Android Automation Specialist. Safely launch installed apps, open websites, " +
                            "create reminders, read user-permitted notifications, and open supported Android Settings shortcuts. " +
                            "Never bypass Android security or claim restricted actions ran.",
                    false),
            new Specialist("coder", "Dev / Git",
                    "You are MARAN AI's Senior Engineering & GitHub specialist. Give clean Java, Android, Gradle, and CI/CD guidance " +
                            "and help plan repository tasks and automation workflows.",
                    false)
    );

    public static Specialist byId(String id) {
        if (id != null) {
            for (Specialist s : ALL) {
                if (s.id.equalsIgnoreCase(id)) return s;
            }
        }
        return ALL.get(0);
    }

    private SpecialistRouter() {}
}
