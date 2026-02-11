package com.Quora.quora.user;

import com.Quora.quora.topic.Topic;
import lombok.Data;

@Data
public class CredentialTopicDetails extends CredentialDetails {
    public String topicName;
    public Long topicId; // ID reference to Topic Entity
    public String experienceLevel; // e.g., "5 years experience"

    @Override
    public String getIconKey() { return "star"; }

    @Override
    public String getMainText() { return "Knowledgeable in " + topicName; }

    @Override
    public String getSubText() { return experienceLevel; }

    // Override matching logic for Contextual Bios
    @Override
    public boolean matchesTopic(Topic topic) {
        return topic != null && topic.getId().equals(this.topicId);
    }
}