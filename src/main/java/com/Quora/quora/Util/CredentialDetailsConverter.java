package com.Quora.quora.Util;

import com.Quora.quora.user.CredentialDetails;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class CredentialDetailsConverter implements AttributeConverter<CredentialDetails, String> {

    private static final ObjectMapper mapper = new ObjectMapper();

    @Override
    public String convertToDatabaseColumn(CredentialDetails attribute) {
        try {
            return mapper.writeValueAsString(attribute);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error converting credential details to JSON", e);
        }
    }

    @Override
    public CredentialDetails convertToEntityAttribute(String dbData) {
        try {
            // Jackson reads the "type" property (@JsonTypeInfo) and creates the correct subclass
            return mapper.readValue(dbData, CredentialDetails.class);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error reading JSON credential details", e);
        }
    }
}