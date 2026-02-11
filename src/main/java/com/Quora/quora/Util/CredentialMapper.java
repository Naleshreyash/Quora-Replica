package com.Quora.quora.Util;


import com.Quora.quora.user.CredentialViewDto;
import com.Quora.quora.user.UserCredential;
import org.springframework.stereotype.Service;

@Service
public class CredentialMapper {

    public static CredentialViewDto mapToDto(UserCredential entity) {
        if (entity == null || entity.getDetails() == null) {
            return null;
        }

        // 1. Extract content from JSON object
        var details = entity.getDetails();

        // 2. Merge with Entity Metadata
        return CredentialViewDto.builder()
                .id(entity.getId())
                .type(entity.getType().name())
                .isHighlighted(entity.isHighlighted())

                // Formatted Content
                .iconKey(details.getIconKey())
                .mainText(details.getMainText())
                .subText(details.getSubText())
                .build();
    }
}