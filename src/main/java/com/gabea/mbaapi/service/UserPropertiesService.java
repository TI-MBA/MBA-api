package com.gabea.mbaapi.service;

import com.gabea.mbaapi.model.entities.UserAuth;
import com.gabea.mbaapi.model.entities.UserProperties;
import com.gabea.mbaapi.repository.UserAuthRepository;
import com.gabea.mbaapi.repository.UserAuthService;
import com.gabea.mbaapi.repository.UserPropertiesRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class UserPropertiesService {

    @Autowired
    UserPropertiesRepository userPropertiesRepository;
    @Autowired
    UserAuthService userAuthService;

    public List<UserProperties> findAllUsers()  {
        return userPropertiesRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    public Optional<List<UserProperties>> findUsers(Boolean isActive) {
        return userPropertiesRepository.findUsers(isActive);
    }

    public Optional<UserProperties> findById(Integer id) {
        return userPropertiesRepository.findById(id);
    }

    public UserProperties createUser(UserProperties userProperties) {
        if (userProperties.getCreatedAt() == null){
            userProperties.setCreatedAt(Instant.now());
            userProperties.setUpdatedAt(Instant.now());
        }
        Optional<UserProperties> newUserPropertiesOptional = findUserByUserAuth(userProperties.getUserAuth().getId());
        UserProperties newUserProperties = newUserPropertiesOptional.get();

        newUserProperties.setName(userProperties.getName());
        newUserProperties.setInstrument(userProperties.getInstrument());
        newUserProperties.setCreatedAt(userProperties.getCreatedAt());
        newUserProperties.setActive(userProperties.isActive());
        newUserProperties.setAssociated(userProperties.isAssociated());
        newUserProperties.setCreatedAt(userProperties.getCreatedAt());
        newUserProperties.setUpdatedAt(userProperties.getUpdatedAt());
        UserAuth userAuth = userAuthService.findUserAuthById(userProperties.getUserAuth().getId());
        newUserProperties.setUserAuth(userAuth);

        return userPropertiesRepository.save(newUserProperties);
    }

    public Optional<UserProperties> updateUser(UserProperties userProperties) {
        Optional<UserProperties> originalUserOptional =  userPropertiesRepository.findUserPropertiesByUserAuth_Id(userProperties.getUserAuth().getId());
        if (originalUserOptional.isPresent()) {
            UserProperties originalUserProperties = originalUserOptional.get();

            originalUserProperties.setName(userProperties.getName());
            originalUserProperties.setInstrument(userProperties.getInstrument());
            originalUserProperties.setActive(userProperties.isActive());
            originalUserProperties.setAssociated(userProperties.isAssociated());
            originalUserProperties.setCreatedAt(userProperties.getCreatedAt());
            originalUserProperties.setUpdatedAt(Instant.now());
            originalUserProperties.setSituation(userProperties.getSituation());

            userPropertiesRepository.save(originalUserProperties);

            return Optional.of(originalUserProperties);
        } else {
            return Optional.empty();
        }
    }

    public Optional<UserProperties> findUserByUserAuth(long id) {
        return userPropertiesRepository.findUserPropertiesByUserAuth_Id(id);
    }

    public void deleteUser(UserProperties userProperties) {
        userPropertiesRepository.delete(userProperties);
    }
}
