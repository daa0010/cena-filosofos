package filosofos;

import java.util.concurrent.Semaphore;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Representa a cada filósofo de la mesa como un hilo independiente.
 * Implemento Runnable siguiendo los requisitos del ejercicio para separar
 * la lógica de la tarea de la gestión del hilo (Thread).
 */
public class Filosofo implements Runnable {

    private final int id;
    private final int idPalilloIzq;
    private final int idPalilloDer;
    private final Semaphore palilloIzq;
    private final Semaphore palilloDer;
    private final Semaphore camarero;
    private final int totalComidas;

    // Contador de platos que ha comido este filósofo para verificar al final que no hubo inanición
    private int comidasRealizadas = 0;

    /**
     * Recibo los semáforos compartidos desde la clase Principal para coordinar
     * el acceso a los palillos (tenedores) y a la mesa.
     */
    public Filosofo(int id,
                    int idPalilloIzq,
                    int idPalilloDer,
                    Semaphore palilloIzq,
                    Semaphore palilloDer,
                    Semaphore camarero,
                    int totalComidas) {
        this.id = id;
        this.idPalilloIzq = idPalilloIzq;
        this.idPalilloDer = idPalilloDer;
        this.palilloIzq = palilloIzq;
        this.palilloDer = palilloDer;
        this.camarero = camarero;
        this.totalComidas = totalComidas;
    }

    @Override
    public void run() {
        try {
            // Repito el ciclo de pensar y comer un número concreto de veces para que la ejecución cierre limpia
            for (int i = 0; i < totalComidas; i++) {
                pensar();
                comer();
            }
            imprimir("ha terminado todas sus rondas (" + getComidasRealizadas() + " comidas) y se levanta de la mesa.");
        } catch (InterruptedException e) {
            // Restauro el estado de interrupción del hilo por buena práctica en concurrencia
            Thread.currentThread().interrupt();
            imprimir("ha sido interrumpido y abandona la mesa.");
        }
    }

    /**
     * Simulo el tiempo que pasa el filósofo pensando antes de tener hambre.
     */
    private void pensar() throws InterruptedException {
        imprimir("está pensando.");
        Thread.sleep(ThreadLocalRandom.current().nextInt(300, 800));
    }

    /**
     * Gestiono el paso a estado hambriento, la adquisición segura de los recursos
     * y el tiempo de comida.
     * <p>
     * Estrategia que aplico para evitar errores de concurrencia:
     * 1. Interbloqueo: pido permiso primero al semáforo 'camarero' (N - 1 permisos).
     * Al limitar a 4 filósofos simultáneos intentando coger 5 palillos, rompo la espera circular.
     * 2. Exclusión mutua: cada palillo es un semáforo binario (1 permiso), así que nunca
     * pueden usarlo dos filósofos a la vez.
     * 3. Inanición: todos los semáforos se crean como justos (fair = true) en Principal,
     * respetando el orden de llegada (FIFO).
     * 4. Liberación segura: coloco cada release() en su propio bloque finally justo después
     * de su acquire() correspondiente, garantizando que ningún permiso se pierda ante una excepción.
     */
    private void comer() throws InterruptedException {
        imprimir("está hambriento (esperando palillos " + idPalilloIzq + " y " + idPalilloDer + ").");

        // Primero solicito turno al camarero para poder intentar coger los palillos
        camarero.acquire();
        try {
            // Adquiero el palillo izquierdo y garantizo su liberación en su propio finally
            palilloIzq.acquire();
            try {
                // Adquiero el palillo derecho y garantizo su liberación en su propio finally
                palilloDer.acquire();
                try {
                    imprimir("está comiendo con los palillos " + idPalilloIzq + " y " + idPalilloDer + ".");
                    Thread.sleep(ThreadLocalRandom.current().nextInt(300, 700));
                    registrarComida();
                } finally {
                    // Suelto siempre el palillo derecho al terminar o si salta una excepción
                    palilloDer.release();
                }
            } finally {
                // Suelto siempre el palillo izquierdo
                palilloIzq.release();
            }
            imprimir("ha terminado de comer, palillos libres: " + idPalilloIzq + ", " + idPalilloDer + ".");
        } finally {
            // Por último, devuelvo el permiso al camarero para que entre el siguiente filósofo en espera
            camarero.release();
        }
    }

    /**
     * Protejo el acceso al contador interno para evitar problemas de visibilidad de memoria entre hilos.
     */
    private synchronized void registrarComida() {
        comidasRealizadas++;
    }

    public synchronized int getComidasRealizadas() {
        return comidasRealizadas;
    }

    public int getId() {
        return id;
    }

    /**
     * Sincronizo la salida estándar para que las trazas de distintos hilos no se mezclen por consola.
     */
    private void imprimir(String mensaje) {
        synchronized (System.out) {
            System.out.println("Filósofo " + id + " " + mensaje);
        }
    }
}