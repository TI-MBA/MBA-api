package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.dto.SimpleUserDto;
import com.gabea.mbaapi.model.dto.UserPresenceDto;
import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.PresenceType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class UserAuthRepositoryTest extends PostgresRepositoryTest {

    @Autowired
    private UserAuthRepository userAuthRepository;

    @Test
    void findActiveUsers_true_returnsActiveByName() {
        List<User> users = userAuthRepository.findActiveUsers(true);

        assertEquals(List.of("Ana", "Bruno", "Davi"), users.stream().map(User::getName).collect(Collectors.toList()));
    }

    @Test
    void findActiveUsers_null_returnsAllByName() {
        List<User> users = userAuthRepository.findActiveUsers(null);

        assertEquals(List.of("Ana", "Bruno", "Carla", "Davi"), users.stream().map(User::getName).collect(Collectors.toList()));
    }

    @Test
    void usersNotOnRehearsal12() {
        List<SimpleUserDto> users = userAuthRepository.findAllInnerJoinPresenceWhereIsNotOnRehearsal(12).get();

        assertEquals(List.of(3, 4), users.stream().map(SimpleUserDto::getId).collect(Collectors.toList()));
        assertEquals(List.of("Carla", "Davi"), users.stream().map(SimpleUserDto::getName).collect(Collectors.toList()));
        assertEquals(List.of(InstrumentEnum.AGBE, InstrumentEnum.GONGUE),
                users.stream().map(SimpleUserDto::getInstrument).collect(Collectors.toList()));
    }

    @Test
    void usersOnRehearsal10() {
        List<UserPresenceDto> users = userAuthRepository.findAllInnerJoinPresenceWhereIsOnRehearsal(10).get();

        assertEquals(List.of("100 1 Ana PRESENT", "101 2 Bruno ABSENT", "102 3 Carla OBSERVATION"),
                users.stream().map(u -> u.getPresenceId() + " " + u.getUserId() + " " + u.getName() + " " + u.getPresenceType())
                        .collect(Collectors.toList()));
    }
}
