package com.Quora.quora.user;


import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.Quora.quora.topic.Topic;

@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "type", visible = true)
@JsonSubTypes({
        @JsonSubTypes.Type(value = EmploymentDetails.class, name = "EMPLOYMENT"),
        @JsonSubTypes.Type(value = EducationDetails.class, name = "EDUCATION"),
        @JsonSubTypes.Type(value = LocationDetails.class, name = "LOCATION"),
        @JsonSubTypes.Type(value = CredentialTopicDetails.class, name = "TOPIC")
})
@JsonIgnoreProperties(ignoreUnknown = true)
public abstract class CredentialDetails {

    // Abstract methods for UI formatting
    public abstract String getIconKey();
    public abstract String getMainText();
    public abstract String getSubText();

    // Helper for Contextual Bio logic (Default: false)
    public boolean matchesTopic(Topic topic) {
        return false;
    }
}