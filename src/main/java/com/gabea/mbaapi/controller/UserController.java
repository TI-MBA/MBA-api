package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.EmailExistsException;
import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.dto.UserAuthDto;
import com.gabea.mbaapi.model.dto.UserPropertiesDto;
import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final AuthenticationManager authenticationManager;

    private final UserService userService;

    @Value("${default.password}")
    private String DEFAULT_PASSWORD;

    @Value("${default.token}")
    private String DEFAULT_TOKEN;

    @GetMapping
    public ResponseEntity<List<User>> findAll() {
        return ResponseEntity.ok(userService.findAll());
    }

    @GetMapping("/active")
    public ResponseEntity<List<User>> findAllActive() {
        return ResponseEntity.ok(userService.findUsersByActive());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Object> findById(@PathVariable long id) {
        try {
            return ResponseEntity.ok(userService.findUserAuthById(id));
        } catch (Exception e) {
            return new ResponseEntity<>("Id was not found", HttpStatus.BAD_REQUEST);
        }
    }

    @RequestMapping(value = "/signin", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<Object> authenticateUser(@RequestBody UserAuthDto userAuth) {
        try {
            Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                    userAuth.getEmail(), userAuth.getPassword()));

            SecurityContextHolder.getContext().setAuthentication(authentication);
            User loggedUser = userService.findUserAuthByEmail(userAuth.getEmail());
            return new ResponseEntity<>(loggedUser, HttpStatus.OK);
        } catch (Throwable throwable) {
            return new ResponseEntity<>(throwable.getMessage(), HttpStatus.UNAUTHORIZED);
        }
    }

    @PostMapping("/signup")
    public ResponseEntity<Object> registerUser(@RequestBody @Valid User user) {
        try {
            User newUser = userService.create(user);
            return new ResponseEntity<>(newUser, HttpStatus.OK);
        } catch (NoSuchElementException e) {
            return new ResponseEntity("No Role found", HttpStatus.BAD_REQUEST);
        } catch (EmailExistsException e) {
            return new ResponseEntity(e.getMessage(), e.getStatus());
        }
    }

    @PutMapping("/changePassword")
    public ResponseEntity<Object> changePassword(@RequestBody @Valid UserAuthDto userAuthDto) {
        try {
            User user = userService.findUserAuthByEmail(userAuthDto.getEmail());
            user.setPassword(userAuthDto.getPassword());
            User newUser = userService.updatePassword(user);
            return ResponseEntity.ok(new UserAuthDto().mapperUserAuthToDto(newUser));

        } catch (Throwable throwable) {
            return new ResponseEntity<>("Email not found", HttpStatus.UNAUTHORIZED);
        }
    }

    @PutMapping("/resetPassword")
    public ResponseEntity<Object> resetPassword(@RequestBody UserAuthDto userAuthDto) {
        try {
            User user = userService.findUserAuthByEmail(userAuthDto.getEmail());
            user.setPassword(DEFAULT_PASSWORD);
            User newUser = userService.updatePassword(user);
            return ResponseEntity.ok(new UserAuthDto().mapperUserAuthToDto(newUser));
        } catch (Throwable throwable) {
            return new ResponseEntity<>("Email not found", HttpStatus.UNAUTHORIZED);
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<Object> edit(@RequestBody UserPropertiesDto user, @PathVariable long id) {
        try {
            User newUser = userService.updateUser(user, id);
            return ResponseEntity.ok(newUser);
        } catch (NoUsersFoundException e) {
            return new ResponseEntity<>("No Users were found with this id", HttpStatus.BAD_REQUEST);
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Object> delete(@PathVariable long id, @RequestHeader(value="token") String token) {
        if (token.equals(DEFAULT_TOKEN)) {
            try {
                userService.delete(id);
                return ResponseEntity.accepted().body("Deleted user with Id " + id);
            } catch (NoUsersFoundException e) {
                return new ResponseEntity<>("No Users were found with this id", HttpStatus.BAD_REQUEST);
            }
        } else {
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
        }
    }

}
