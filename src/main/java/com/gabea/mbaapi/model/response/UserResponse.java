package com.gabea.mbaapi.model.response;

import com.gabea.mbaapi.model.entities.UserProperties;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserResponse extends Response {

    private List<UserProperties> data;

    public UserResponse(int code, String msg, List<UserProperties> data) {
        super(code, msg);
        this.data = data;
    }

    public static UserResponse success(List<UserProperties> data) {
        return new UserResponse(200, "SUCCESSFUL", data);
    }

    public static UserResponse successResponseForSingleUser(UserProperties userProperties) {
        List<UserProperties> data = new ArrayList<>();
        data.add(userProperties);
        return new UserResponse(200, "SUCCESSFUL", data);
    }

    public static UserResponse personalizedResponseForSingleUser(UserProperties userProperties, int code, String msg) {
        List<UserProperties> data = new ArrayList<>();
        data.add(userProperties);
        return new UserResponse(code, msg, data);
    }

    public static UserResponse personalizedResponse(List<UserProperties> data, int code, String msg) {
        return new UserResponse(code, msg, data);
    }

}
