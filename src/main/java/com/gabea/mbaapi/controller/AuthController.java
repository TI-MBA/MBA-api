package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.model.entities.Role;
import com.gabea.mbaapi.model.entities.UserAuth;
import com.gabea.mbaapi.model.entities.UserProperties;
import com.gabea.mbaapi.repository.RoleRepository;
import com.gabea.mbaapi.repository.UserAuthRepository;

import com.gabea.mbaapi.service.UserAuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;


import javax.servlet.http.HttpServletResponse;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private UserAuthRepository userAuthRepository;

    @Autowired
    private UserAuthService userAuthService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private RoleRepository roleRepository;

    @PostMapping("/signin")
    public ResponseEntity<String> authenticateUser(@RequestBody UserAuth userAuth, HttpServletResponse response){
        try {
            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    userAuth.getEmail(), userAuth.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(authentication);
            return new ResponseEntity<>("User signed-in successfully!.", HttpStatus.OK);
        } catch (Throwable throwable) {
            //TODO MELHORAR
            return new ResponseEntity<>(throwable.getMessage(), HttpStatus.UNAUTHORIZED);
        }

    }

    @PostMapping("/signup")
    public ResponseEntity<String> registerUser(@RequestBody UserAuth userAuth) {
        try {
            if (userAuthRepository.existsByEmail(userAuth.getEmail())) {
                return new ResponseEntity<>("Email is already taken!", HttpStatus.BAD_REQUEST);
            }

            UserAuth newUserAuth = new UserAuth();
            newUserAuth.setAdmin(userAuth.isAdmin());
            newUserAuth.setEmail(userAuth.getEmail());
            newUserAuth.setPassword(passwordEncoder.encode(userAuth.getPassword()));

            Role role = (Role) newUserAuth.setRolesByAdmin().toArray()[0];
            Role roles = roleRepository.findByName(role.getName()).orElseThrow(NoSuchElementException::new);
            newUserAuth.setRoles(Collections.singleton(roles));
            UserProperties userProperties = new UserProperties();
            userProperties.setUserAuth(newUserAuth);

            newUserAuth.setUserProperties(userProperties);
            userAuthRepository.save(newUserAuth);

            return new ResponseEntity<>("User registered successfully", HttpStatus.OK);

        } catch (NoSuchElementException e) {
            return new ResponseEntity<>("No Role found", HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/changePassword")
    public ResponseEntity<String> changePassword(@RequestBody UserAuth userAuth){
       try {
           userAuthService.updatePassword(userAuth);
           return new ResponseEntity<>("Password updated successfully", HttpStatus.OK);

       } catch (Throwable throwable){
           return new ResponseEntity<>("Email or password are wrong", HttpStatus.UNAUTHORIZED);
       }
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserAuth>> findAll() {
        return ResponseEntity.ok(userAuthService.findAll());
    }
}
