package com.Quora.quora.user;

import jakarta.persistence.*;

@Entity
@Table(name = "user_analytics_monthly")
public class UserAnalyticsMonthly {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long userId;

    private int year;   // e.g., 2025
    private int month;  // e.g., 12

    private long viewsCount; // Incremented daily via Redis sync
}