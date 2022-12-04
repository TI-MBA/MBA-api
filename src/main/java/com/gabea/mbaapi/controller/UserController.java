package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.EmailExistsException;
import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.dto.UserAuthDto;
import com.gabea.mbaapi.model.dto.UserPropertiesDto;
import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
@Slf4j
public class UserController {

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

    @GetMapping("/absentRehearsal/{rehearsalId}")
    public ResponseEntity<Object> findAllAbsentOnRehearsal(@PathVariable int rehearsalId) {
        try {
            return ResponseEntity.ok(userService.findAllUsersWithNoPresenceOnRehearsal(rehearsalId));
        } catch (IdNotFoundException e) {
            return new ResponseEntity<>("Id was not found", HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.warn(e.getMessage());
            return ResponseEntity.badRequest().body("Bad request");
        }
    }

    @GetMapping("/relatedRehearsal/{rehearsalId}")
    public ResponseEntity<Object> findAllPresentOnRehearsal(@PathVariable int rehearsalId) {
        try {
            return ResponseEntity.ok(userService.findAllUsersWithPresenceOnRehearsal(rehearsalId));
        } catch (IdNotFoundException e) {
            return new ResponseEntity<>("Id was not found", HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            log.warn(e.getMessage());
            return ResponseEntity.badRequest().body("Bad request");
        }
    }

    @RequestMapping(value = "/signin", method = RequestMethod.POST, consumes = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public ResponseEntity<Object> authenticateUser(@RequestBody UserAuthDto userAuth) {
        try {
            userService.authenticate(userAuth.getEmail(), userAuth.getPassword());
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
            return new ResponseEntity<>("No Role found", HttpStatus.BAD_REQUEST);
        } catch (EmailExistsException e) {
            return new ResponseEntity<>(e.getMessage(), e.getStatus());
        } catch (Exception e) {
            log.warn(e.getMessage(), e.getCause());
            return new ResponseEntity<>(HttpStatus.BAD_REQUEST);
        }
    }

    @PutMapping("/changePassword")
    public ResponseEntity<Object> changePassword(@RequestBody @Valid UserAuthDto userAuthDto) {
        try {
            userService.authenticate(userAuthDto.getEmail(), userAuthDto.getPassword());
            User user = userService.findUserAuthByEmail(userAuthDto.getEmail());
            user.setPassword(userAuthDto.getNewPassword());
            User newUser = userService.updatePassword(user);
            return ResponseEntity.ok(new UserAuthDto().mapperUserAuthToDto(newUser));

        } catch (Throwable throwable) {
            log.warn(throwable.getMessage(), throwable.getCause());
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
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
            log.warn(throwable.getMessage(), throwable.getCause());
            return new ResponseEntity<>(HttpStatus.UNAUTHORIZED);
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
