package com.gabea.mbaapi.controller;

import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.entities.UserProperties;
import com.gabea.mbaapi.model.response.UserResponse;
import com.gabea.mbaapi.service.UserPropertiesService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/user")
public class UserPropertiesController {

    @Autowired
    private UserPropertiesService userPropertiesService;

    @GetMapping
    public ResponseEntity<UserResponse> getAllUsers(@RequestParam(value = "isActive", required = false) Boolean isActive) {
        Optional<List<UserProperties>> userList = userPropertiesService.findUsers(isActive);
        if (userList.isEmpty()) {
            return new ResponseEntity<UserResponse>(UserResponse.personalizedResponse(null, 204, "No users were found"), HttpStatus.NO_CONTENT);
        }
        return ResponseEntity.ok(UserResponse.success(userList.get()));
    }

    @GetMapping("/{id}")
    @ExceptionHandler(NoUsersFoundException.class)
    public ResponseEntity<UserResponse> getUserById(@PathVariable Integer id) {
        Optional<UserProperties> userOptional = userPropertiesService.findById(id);

        return userOptional.map(user -> ResponseEntity.ok(UserResponse.successResponseForSingleUser(user))).orElseGet(() -> ResponseEntity.badRequest().body(UserResponse.personalizedResponse(null, 400, "No Users were found")));
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@RequestBody @Valid UserProperties userProperties) {
        if (userProperties != null) {
            UserProperties userPropertiesResponse = userPropertiesService.createUser(userProperties);
            return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.personalizedResponseForSingleUser(userPropertiesResponse, 201, "Created"));
        } else {
           return ResponseEntity.badRequest().body(null);
        }
    }

    @PutMapping
    public ResponseEntity<UserResponse> updateUser(@RequestBody UserProperties userProperties, @PathVariable Integer id) {
        userProperties.setId(id);
        if (userPropertiesService.updateUser(userProperties).isPresent()) {
            return ResponseEntity.ok(UserResponse.successResponseForSingleUser(userProperties));
        } else {
            return ResponseEntity.badRequest().body(UserResponse.personalizedResponse(null, 400, "No users were found"));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<UserResponse> deleteUserById(@PathVariable Integer id) {
        Optional<UserProperties> userOptional = userPropertiesService.findById(id);

        if (userOptional.isPresent()) {
            userPropertiesService.deleteUser(userOptional.get());
            return ResponseEntity.ok(UserResponse.success(null));
        } else {
            return ResponseEntity.badRequest().body(UserResponse.personalizedResponse(null, 400, "No Users were found with this id"));
        }
    }

}
