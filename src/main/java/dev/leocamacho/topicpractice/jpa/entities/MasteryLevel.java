package dev.leocamacho.topicpractice.jpa.entities;

// ARQUITECTURA: MasteryLevel es calculado, no persistido — se deriva de masteryScore en TopicProgressEntity
public enum MasteryLevel {
    LOW,    // 0 – 40
    MEDIUM, // 41 – 70
    HIGH;   // 71 – 100

    public static MasteryLevel from(int masteryScore) {
        if (masteryScore <= 40) return LOW;
        if (masteryScore <= 70) return MEDIUM;
        return HIGH;
    }
}
