package br.com.vetus.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import javax.persistence.*;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Past;
import javax.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "idosos")
public class Idoso {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Nome é obrigatório")
    private String nome;
    
    @Past(message = "Data de nascimento deve ser no passado")
    private LocalDate dataNascimento;
    
    @Pattern(regexp = "\\d{3}\\.?\\d{3}\\.?\\d{3}-?\\d{2}", message = "CPF deve estar no formato válido")
    @Column(unique = true)
    private String cpf;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quarto_id")
    private Quarto quarto;
    
    @OneToMany(mappedBy = "idoso", fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Familiar> familiares = new ArrayList<>();
    
    @OneToMany(mappedBy = "idoso", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<Medicamento> medicamentos = new ArrayList<>();
    
    @OneToMany(mappedBy = "idoso", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<Atividade> atividadesPadrao = new ArrayList<>();
    
    @OneToMany(mappedBy = "idoso", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    private List<Ocorrencia> ocorrencias = new ArrayList<>();
    
    @Column(columnDefinition = "TEXT")
    private String observacoesGerais;

    @Override
    public String toString() {
        return nome != null ? nome : "Idoso #" + id;
    }
}
