package com.example.EduHub.entity;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ActivityType {
    CONTEST("Конкурс"),
    VOLUNTEERING("Волонтерство"),
    PROJECT("Проєкт"),
    OLYMPIAD("Олімпіада");

    private final String label;
}