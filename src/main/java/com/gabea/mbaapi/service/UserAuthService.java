package com.gabea.mbaapi.service;

import com.gabea.mbaapi.model.entities.UserAuth;
import com.gabea.mbaapi.repository.UserAuthRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class UserAuthService {

    private final UserAuthRepository userAuthRepository;

    private final PasswordEncoder passwordEncoder;

    public UserAuth findUserAuthById(long id) {
        return userAuthRepository.findById(id).orElseThrow(NoSuchElementException::new);
    }

    public UserAuth updatePassword(UserAuth userAuth) throws Throwable {
        try {
            UserAuth originalUserAuth = userAuthRepository.findByEmail(userAuth.getEmail()).orElseThrow();
            originalUserAuth.setPassword(passwordEncoder.encode(userAuth.getPassword()));
            return userAuthRepository.save(originalUserAuth);

        } catch (Throwable throwable){
            throw new Throwable(throwable.getMessage());
        }
    }

    public List<UserAuth> findAll() {
        return userAuthRepository.findAll();
    }

}
