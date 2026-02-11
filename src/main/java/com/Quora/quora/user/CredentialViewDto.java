package com.Quora.quora.user;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class CredentialViewDto {
    private Long id;
    private String type;        // "EMPLOYMENT", "EDUCATION" (for edit logic)

    // UI Elements
    private String iconKey;     // e.g., "briefcase", "school", "map-pin"
    private String mainText;    // e.g., "Lives in Madrid, Spain" (Displayed in Black)
    private String subText;     // e.g., "2019–present" (Displayed in Grey)

    private boolean isHighlighted;
}