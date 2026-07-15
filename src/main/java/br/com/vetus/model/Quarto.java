package br.com.vetus.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import javax.persistence.*;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@Entity
@Table(name = "quartos")
public class Quarto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @NotBlank(message = "Número do quarto é obrigatório")
    @Column(unique = true)
    private String numero;
    
    @Min(value = 1, message = "Capacidade mínima deve ser 1")
    private int capacidadeMaxima;
    
    private boolean ativo = true;
    
    @OneToMany(mappedBy = "quarto", fetch = FetchType.LAZY)
    private List<Idoso> listaIdosos = new ArrayList<>();

    @Override
    public String toString() {
        return "Quarto " + numero + " (cap. " + capacidadeMaxima + ")";
    }
}
