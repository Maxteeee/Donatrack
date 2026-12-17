package ar.edu.utn.frba.ddsi.autenticacion.services;

import java.security.SecureRandom;
import org.springframework.stereotype.Component;

/**
 * Genera la contraseña temporal de las cuentas creadas por un administrador.
 *
 * <p>A diferencia de una contraseña elegida por el usuario, esta se transcribe a mano desde una
 * pantalla, así que el alfabeto evita los pares que se confunden al leerlos ({@code 0/O}, {@code
 * 1/l/I}) y se garantiza al menos una minúscula, una mayúscula y un dígito, para que cumpla los
 * criterios de complejidad habituales.
 */
@Component
public class GeneradorContrasenaTemporal {

    private static final int LARGO = 12;
    private static final String MINUSCULAS = "abcdefghijkmnopqrstuvwxyz";
    private static final String MAYUSCULAS = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITOS = "23456789";
    private static final String RESTO = MINUSCULAS + MAYUSCULAS + DIGITOS;
    private static final char[] OBLIGATORIAS = {
        MINUSCULAS.charAt(0), MAYUSCULAS.charAt(0), DIGITOS.charAt(0)
    };

    private final SecureRandom secureRandom = new SecureRandom();

    public String generar() {
        char[] contrasena = new char[LARGO];
        for (int i = 0; i < OBLIGATORIAS.length; i++) {
            contrasena[i] = OBLIGATORIAS[i];
        }
        for (int i = OBLIGATORIAS.length; i < LARGO; i++) {
            contrasena[i] = RESTO.charAt(secureRandom.nextInt(RESTO.length()));
        }
        // Baraja para que la posición de los caracteres obligatorios no sea fija y predecible.
        for (int i = contrasena.length - 1; i > 0; i--) {
            int j = secureRandom.nextInt(i + 1);
            char aux = contrasena[i];
            contrasena[i] = contrasena[j];
            contrasena[j] = aux;
        }
        return new String(contrasena);
    }
}
