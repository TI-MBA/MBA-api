package com.gabea.mbaapi.repository;

import com.gabea.mbaapi.model.entities.UserAuth;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.NoSuchElementException;

@Service
public class UserAuthService {
    @Autowired
    UserAuthRepository userAuthRepository;

    public UserAuth findUserAuthById(long id) {
        return userAuthRepository.findById(id).orElseThrow(NoSuchElementException::new);
    }

}
