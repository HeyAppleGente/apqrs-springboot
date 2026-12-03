package com.apqrs.web.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter @Setter
public class PqrsForm {

    @NotNull(message = "Selecciona un tipo de PQRS válido.")
    private Integer tipoPqrs;

    @NotBlank(message = "Debes completar el asunto y la descripción.")
    @Size(max = 90, message = "El asunto puede tener máximo 90 caracteres.")
    private String asunto;

    @NotBlank(message = "Debes completar el asunto y la descripción.")
    @Size(max = 500, message = "La descripción puede tener máximo 500 caracteres.")
    private String descripcion;
}
