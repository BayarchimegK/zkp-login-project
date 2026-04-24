package zk.entity;

import jakarta.persistence.*;
import lombok.Data;

@Entity
@Data
public class Nullifier {

    @Id
    @GeneratedValue
    private Long id;

    @Column(unique = true)
    private String nullifierHash;
}