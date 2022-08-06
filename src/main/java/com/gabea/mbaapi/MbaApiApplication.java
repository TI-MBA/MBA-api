package com.gabea.mbaapi;

import com.gabea.mbaapi.model.entities.Role;
import com.gabea.mbaapi.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MbaApiApplication {
    public static void main(String[] args) {
        SpringApplication.run(MbaApiApplication.class, args);
    }
}
