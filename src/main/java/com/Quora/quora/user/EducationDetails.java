package com.Quora.quora.user;

import lombok.Data;

@Data
public class EducationDetails extends CredentialDetails {
    public String school;
    public String degree;
    public String graduationYear;

    @Override
    public String getIconKey() { return "school"; }

    @Override
    public String getMainText() { return degree + " from " + school; }

    @Override
    public String getSubText() { return "Graduated " + graduationYear; }
}
