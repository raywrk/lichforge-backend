package datanexus.domain;

import jakarta.persistence.*;

import java.util.List;
import java.util.UUID;


@Entity
@Table(name = "organizacao")
public class Organizacao {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    private String nome;

    @OneToMany(mappedBy = "organizacao")
    private List<Empresa> empresas;

    @OneToMany(mappedBy = "organizacao")
    private List<User> usuarios;
}
