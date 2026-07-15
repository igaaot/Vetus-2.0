package br.com.vetus.model;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.Table;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
@ToString(exclude = {"idoso", "responsavel"})
@Entity
@Table(name = "atividades")
public class Atividade {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Descricao da atividade e obrigatoria")
    private String descricao;

    @NotNull(message = "Horario e obrigatorio")
    private LocalTime horario;

    private String codigoPadrao;

    private LocalTime horarioMinimo;

    private LocalTime horarioMaximo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "idoso_id")
    private Idoso idoso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "responsavel_id")
    private Usuario responsavel;

    private boolean padrao;

    private boolean realizada;

    private LocalDate dataReferencia;
}
