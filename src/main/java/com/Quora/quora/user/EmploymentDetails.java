package com.Quora.quora.user;

import lombok.Data;

@Data
public class EmploymentDetails extends CredentialDetails {
    public String position;
    public String company;
    public String startYear;
    public String endYear; // Null if 'Present'

    @Override
    public String getIconKey() { return "briefcase"; }

    @Override
    public String getMainText() { return position + " at " + company; }

    @Override
    public String getSubText() {
        return startYear + " - " + (endYear == null ? "Present" : endYear);
    }
}
