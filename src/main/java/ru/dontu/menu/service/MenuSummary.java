package ru.dontu.menu.service;

import java.time.LocalDate;

public record MenuSummary(long id, LocalDate date, long groupId, String groupName, String ageBand, int portions) {}
