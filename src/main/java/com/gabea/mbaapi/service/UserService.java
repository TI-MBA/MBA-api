package com.gabea.mbaapi.service;

import com.gabea.mbaapi.exceptions.EmailExistsException;
import com.gabea.mbaapi.exceptions.IdNotFoundException;
import com.gabea.mbaapi.exceptions.NoUsersFoundException;
import com.gabea.mbaapi.model.dto.SimpleUserDto;
import com.gabea.mbaapi.model.dto.UserPresenceCountDto;
import com.gabea.mbaapi.model.dto.UserPresenceDto;
import com.gabea.mbaapi.model.dto.impl.UserPropertiesDto;
import com.gabea.mbaapi.model.entities.Role;
import com.gabea.mbaapi.model.entities.User;
import com.gabea.mbaapi.model.enums.InstrumentEnum;
import com.gabea.mbaapi.model.enums.SituationEnum;
import com.gabea.mbaapi.repository.RoleRepository;
import com.gabea.mbaapi.repository.UserAuthRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;

@Service
@RequiredArgsConstructor
public class UserService {

    private final AuthenticationManager authenticationManager;

    private final UserAuthRepository userAuthRepository;

    private final PasswordEncoder passwordEncoder;

    private final RoleRepository roleRepository;

    public List<User> findAll() {
        return userAuthRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    public List<User> findUsersByActive() {
        return userAuthRepository.findActiveUsers(true);
    }

    public User findUserAuthById(long id) {
        return userAuthRepository.findById(id).orElseThrow(NoUsersFoundException::new);
    }

    public void authenticate(String email, String password) {
        Authentication authentication = authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(
                email, password));

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    public User findUserAuthByEmail(String email) {
        return userAuthRepository.findByEmail(email).orElseThrow(NoUsersFoundException::new);
    }

    public User updatePassword(User user) {
        User originalUser = userAuthRepository.findByEmail(user.getEmail()).orElseThrow(NoUsersFoundException::new);
        originalUser.setPassword(passwordEncoder.encode(user.getPassword()));
        return userAuthRepository.save(originalUser);
    }

    public User create(User user) {
        if (userAuthRepository.existsByEmail(user.getEmail())) {
            throw new EmailExistsException("Email already exists");
        }
        User newUser = new User();
        newUser.setAdminLevel(user.getAdminLevel());
        newUser.setEmail(user.getEmail());
        newUser.setPassword(passwordEncoder.encode(user.getPassword()));
        newUser.setCreatedAt(Instant.now());

        Role role = (Role) newUser.setRolesByAdmin().toArray()[0];
        Role roles = roleRepository.findByName(role.getName()).orElseThrow(NoSuchElementException::new);
        newUser.setRoles(Collections.singleton(roles));

        return getUserAuth(newUser, user.getName(), user.isActive(), user.isAssociated(), user.getInstrument(), user.getSituation(), user.getEmail());
    }

    private User getUserAuth(User newUser, String name, boolean active, boolean associated, InstrumentEnum instrument, SituationEnum situation, String email) {
        newUser.setName(name);
        newUser.setActive(active);
        newUser.setAssociated(associated);
        newUser.setInstrument(instrument);
        newUser.setSituation(situation);
        newUser.setEmail(email);

        return userAuthRepository.save(newUser);
    }

    public User updateUser(UserPropertiesDto user, long id) {
      User originalUser = userAuthRepository.findById(id).orElseThrow();
      originalUser.setUpdatedAt(Instant.now());
      return getUserAuth(originalUser, user.getName(), user.isActive(), user.isAssociated(),
                    user.getInstrument(), user.getSituation(), user.getEmail());
    }

    public void delete(long id) throws NoUsersFoundException {
        User user = findUserAuthById(id);
        userAuthRepository.delete(user);
    }

    public List<SimpleUserDto> findAllUsersWithNoPresenceOnRehearsal(int rehearsalId) {
        return userAuthRepository.findAllInnerJoinPresenceWhereIsNotOnRehearsal(rehearsalId).orElseThrow(IdNotFoundException::new);
    }

    public List<UserPresenceDto> findAllUsersWithPresenceOnRehearsal(int rehearsalId) {
        return userAuthRepository.findAllInnerJoinPresenceWhereIsOnRehearsal(rehearsalId).orElseThrow(IdNotFoundException::new);
    }

    public List<UserPresenceCountDto> findUsersPresenceCount() {
        return null;
    }

}
