package br.edu.ifpb.pweb2.dindin.model;

import java.util.List;


import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@Entity 
@Table(name = "users")
@Data 
@NoArgsConstructor 
@AllArgsConstructor  
public class User {

    @Id 
    private String username;
    private String password;
    private Boolean enabled;

    @OneToMany(mappedBy = "username") 
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Authority> authorities; 
}
