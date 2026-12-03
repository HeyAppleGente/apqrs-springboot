package com.apqrs.web.form;

import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

/**
 * Datos del formulario de residente (registro público y formulario del administrador).
 * Las anotaciones validan automáticamente cuando el controlador usa @Valid.
 */
@Getter @Setter
public class ResidenteForm {

    @NotNull(message = "Selecciona el tipo de documento.")
    private Integer tipoDocumento;

    @NotBlank(message = "El número de documento es obligatorio.")
    @Size(max = 45, message = "El documento es demasiado largo.")
    private String numeroDocumento;

    @NotBlank(message = "El nombre es obligatorio.")
    @Size(max = 45, message = "El nombre es demasiado largo.")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio.")
    @Size(max = 45, message = "El apellido es demasiado largo.")
    private String apellido;

    @NotBlank(message = "El teléfono es obligatorio.")
    @Size(max = 45, message = "El teléfono es demasiado largo.")
    private String telefono;

    @NotBlank(message = "El correo es obligatorio.")
    @Email(message = "El correo no tiene un formato válido.")
    @Size(max = 45, message = "El correo es demasiado largo (máximo 45 caracteres).")
    private String correo;

    /** Obligatoria al crear; opcional al editar (en blanco = conservar la actual). */
    private String password;

    @NotBlank(message = "Debes indicar la torre.")
    @Size(max = 45)
    private String torre;

    @NotBlank(message = "Debes indicar el número de apartamento.")
    @Size(max = 45)
    private String numeroApartamento;

    @Pattern(regexp = "Propietario|Arrendatario", message = "Tipo de ocupante no válido.")
    private String tipoOcupante = "Propietario";
}
