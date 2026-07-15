package br.com.vetus.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import javax.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"medicamento", "responsavel"})
@Entity
@Table(name = "administracoes_medicamentos")
public class AdministracaoMedicamento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "medicamento_id")
    private Medicamento medicamento;
    
    private LocalDate data;
    private LocalTime horarioPrevisto;
    private LocalTime horarioReal;

    @Column(columnDefinition = "TEXT")
    private String motivoCancelamento;
    
    @Enumerated(EnumType.STRING)
    private StatusMedicamento status;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario responsavel;
}
