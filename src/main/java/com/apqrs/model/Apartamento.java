package com.apqrs.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

/** Un apartamento pertenece a un bloque (relación muchos-a-uno). */
@Entity
@Table(name = "Apartamento")
@Getter @Setter
public class Apartamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_apartamento")
    private Integer idApartamento;

    @Column(nullable = false, length = 45)
    private String numero;

    @ManyToOne(optional = false)
    @JoinColumn(name = "Bloque_id_bloque")
    private Bloque bloque;

    /** Texto para pantallas: "Torre 4 - Apto 403". */
    public String getUnidad() {
        return "Torre " + (bloque != null ? bloque.getNombre() : "-") + " - Apto " + numero;
    }
}
