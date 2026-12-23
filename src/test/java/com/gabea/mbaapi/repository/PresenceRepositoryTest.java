package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.dto.PresenceDto;
import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.model.enums.PresenceType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PresenceRepositoryTest extends PostgresRepositoryTest {

    @Autowired
    private PresenceRepository presenceRepository;

    @Test
    void findAllPresences_returnsAllNewestFirst() {
        List<PresenceDto> presences = presenceRepository.findAllPresences();

        assertEquals(9, presences.size());
        assertEquals(107, presences.get(0).getId());
    }

    @Test
    void findByUserId_returnsUserPresencesNewestFirst() {
        List<PresenceDto> presences = presenceRepository.findByUserId(2).get();

        assertEquals(List.of(108, 106, 104, 101), presences.stream().map(PresenceDto::getId).collect(Collectors.toList()));
        PresenceDto onFinalDay = presences.get(1);
        // Production quirk pinned as-is: to_char pattern 'HH:mm:ss.SSS' yields 12-hour clock, month, seconds, literal S.
        assertEquals("2026-03-31T12:03:00.00S", onFinalDay.getRehearsalDate());
        assertEquals("Bruno", onFinalDay.getUserName());
        assertEquals(PresenceType.PRESENT, onFinalDay.getType());
    }

    @Test
    void findById_returnsProjection() {
        PresenceDto presence = presenceRepository.findById(104).get();

        assertEquals(PresenceType.PRESENT, presence.getType());
        assertEquals("Bruno", presence.getUserName());
        assertEquals("2026-02-14T12:02:00.00S", presence.getRehearsalDate());
    }

    @Test
    void countPresencesByUser_matchesFormerViewQuery() {
        List<UserPresenceCountDto> counts = presenceRepository.countPresencesByUser(utcDate("2026-01-01"), utcDate("2026-03-31"));

        assertEquals(List.of("Ana ALFAIA 2 1 0", "Bruno CAIXA 2 1 0", "Carla AGBE 0 0 1"),
                counts.stream().map(c -> c.getName() + " " + c.getInstrument() + " " + c.getPresenceCount() + " "
                        + c.getAbsentCount() + " " + c.getObservationCount()).collect(Collectors.toList()));
    }
}
