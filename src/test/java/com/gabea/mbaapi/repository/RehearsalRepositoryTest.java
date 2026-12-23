package com.gabea.mbaapi.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RehearsalRepositoryTest extends PostgresRepositoryTest {

    @Autowired
    private RehearsalRepository rehearsalRepository;

    @Test
    void countRehearsals_includesFinalDay() {
        int count = rehearsalRepository.countRehearsals(utcDate("2026-01-01"), utcDate("2026-03-31")).getTotalRehearsalCount();

        assertEquals(3, count);
    }
}
