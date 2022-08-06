package com.gabea.mbaapi.service;

import com.gabea.mbaapi.model.entities.UserProperties;
import com.gabea.mbaapi.repository.UserPropertiesRepository;
import com.gabea.mbaapi.utils.UserBuilder;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.util.List;
import java.util.Optional;

@SpringBootTest
public class UserPropertiesServiceTest {

    @Autowired
    private UserPropertiesService userPropertiesService;

    @MockBean
    private UserPropertiesRepository userPropertiesRepository;

    @Test
    public void findAllUsersSuccessfully() {
        Optional<List<UserProperties>> expectedUserList = Optional.of(UserBuilder.buildUserList());
        Mockito.when(userPropertiesRepository.findUsers(null)).thenReturn(expectedUserList);

        Optional<List<UserProperties>> actualUserList = userPropertiesService.findUsers(null);
        Assertions.assertEquals(expectedUserList, actualUserList);
    }

    @Test
    public void findNoUsers() {
        Optional<List<UserProperties>> expectedUserList = Optional.empty();
        Mockito.when(userPropertiesService.findUsers(null)).thenReturn(expectedUserList);

        Optional<List<UserProperties>> actualUserList = userPropertiesService.findUsers(null);
        Assertions.assertEquals(expectedUserList, actualUserList);
    }

}
