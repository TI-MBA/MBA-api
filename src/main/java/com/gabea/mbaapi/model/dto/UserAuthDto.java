package com.gabea.mbaapi.model.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gabea.mbaapi.model.entities.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserAuthDto implements Serializable {
    @JsonProperty("email")
    private String email;
    @JsonProperty("password")
    private String password;


    public UserAuthDto mapperUserAuthToDto(User user) {
        this.email = user.getEmail();
        this.password = user.getPassword();
        return this;
    }

    public static User mapperDtoToUser(UserAuthDto userAuthDto) {
        User user = new User();
        user.setPassword(userAuthDto.getPassword());
        user.setEmail(userAuthDto.getEmail());
        return user;
    }
}
