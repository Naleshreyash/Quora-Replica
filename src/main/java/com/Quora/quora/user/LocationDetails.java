package com.Quora.quora.user;

import lombok.Data;

@Data
public class LocationDetails extends CredentialDetails {
    public String city;
    public String country;
    public String startYear;

    @Override
    public String getIconKey() { return "map-pin"; }

    @Override
    public String getMainText() { return "Lives in " + city + ", " + country; }

    @Override
    public String getSubText() { return "Since " + startYear; }
}
