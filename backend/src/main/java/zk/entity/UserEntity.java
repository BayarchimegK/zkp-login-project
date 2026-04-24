package zk.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class UserEntity {

    @Id
    @GeneratedValue
    private Long id;

    private String username;
    @Column(unique = true)
    private String identityHash;
}