package com.gabea.mbaapi.model.entities;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonFilter;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import org.springframework.lang.Nullable;
import org.springframework.security.core.GrantedAuthority;

import javax.persistence.*;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Null;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

@Data
@Entity
@Table(name = "user_auth", uniqueConstraints = {
        @UniqueConstraint(columnNames = {"email"})
})
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class UserAuth {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    @NotNull
    private String email;
    @NotNull
    private String password;
    @NotNull
    private boolean isAdmin;

    @OneToOne(cascade = CascadeType.ALL, optional = false, mappedBy = "userAuth")
    @JsonBackReference
    private UserProperties userProperties;

    @ManyToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinTable(name = "user_roles",
            joinColumns = @JoinColumn(name = "user_auth_id", referencedColumnName = "id"),
            inverseJoinColumns = @JoinColumn(name = "role_id", referencedColumnName = "id"))
    private Set<Role> roles = new HashSet<>();


    public UserAuth(String email, String password, Collection<? extends GrantedAuthority> mapRolesToAuthorities) {
    }

    public UserAuth(String email, String password, boolean isAdmin) {
        this.email = email;
        this.password = password;
        this.isAdmin = isAdmin;
    }

    public Set<Role> setRolesByAdmin() {
        if (isAdmin) {
            this.roles.add(new Role("ROLE_ADMIN"));
        } else {
            this.roles.add(new Role("ROLE_USER"));
        }
        return this.roles;
   }
}