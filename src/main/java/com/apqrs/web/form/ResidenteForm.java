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
    @Pattern(regexp = "[\\p{L}]+(?:[ '-][\\p{L}]+)*", message = "El nombre solo puede contener letras, espacios, apóstrofes y guiones.")
    private String nombre;

    @NotBlank(message = "El apellido es obligatorio.")
    @Size(max = 45, message = "El apellido es demasiado largo.")
    @Pattern(regexp = "[\\p{L}]+(?:[ '-][\\p{L}]+)*", message = "El apellido solo puede contener letras, espacios, apóstrofes y guiones.")
    private String apellido;

    @NotBlank(message = "El teléfono es obligatorio.")
    @Pattern(regexp = "[0-9]{7,15}", message = "El teléfono debe contener entre 7 y 15 dígitos.")
    private String telefono;

    @NotBlank(message = "El correo es obligatorio.")
    @Email(message = "El correo no tiene un formato válido.")
    @Size(max = 45, message = "El correo es demasiado largo (máximo 45 caracteres).")
    private String correo;

    /** Obligatoria al crear; opcional al editar (en blanco = conservar la actual). */
    private String password;

    /** Si se cambia o crea la contraseña, debe escribirse una segunda vez para confirmarla. */
    private String confirmarPassword;

    @NotBlank(message = "Debes indicar la torre.")
    @Size(max = 45)
    private String torre;

    @NotBlank(message = "Debes indicar el número de apartamento.")
    @Pattern(regexp = "[0-9]{1,5}", message = "El número de apartamento debe contener solo dígitos.")
    private String numeroApartamento;

    @Pattern(regexp = "Propietario|Arrendatario", message = "Tipo de ocupante no válido.")
    private String tipoOcupante = "Propietario";

    @AssertTrue(message = "El documento debe contener solo números; para pasaporte se permiten letras y números.")
    public boolean isFormatoDocumentoValido() {
        if (numeroDocumento == null || numeroDocumento.isBlank()) return true;
        String documento = numeroDocumento.trim();
        return Integer.valueOf(4).equals(tipoDocumento)
                ? java.util.regex.Pattern.matches("[A-Za-z0-9]{5,20}", documento)
                : java.util.regex.Pattern.matches("[0-9]{5,20}", documento);
    }

    @AssertTrue(message = "Las contraseñas no coinciden.")
    public boolean isConfirmacionPasswordValida() {
        boolean passwordVacia = password == null || password.isBlank();
        boolean confirmacionVacia = confirmarPassword == null || confirmarPassword.isBlank();
        return (passwordVacia && confirmacionVacia)
                || (!passwordVacia && password.equals(confirmarPassword));
    }
}
