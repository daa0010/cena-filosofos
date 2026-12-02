package filosofos;

import java.util.concurrent.Semaphore;

/**
 * Clase principal que configura la mesa circular, inicializa los semáforos
 * y lanza los hilos correspondientes a los cinco filósofos.
 */
public class Principal {

    private static final int NUM_FILOSOFOS = 5;
    private static final int COMIDAS_POR_FILOSOFO = 3;

    public static void main(String[] args) {
        // Creo un array de 5 semáforos binarios (1 permiso cada uno), uno por cada palillo (tenedor).
        // Uso fair = true para activar una cola FIFO justa y evitar que un filósofo sufra inanición.
        Semaphore[] palillos = new Semaphore[NUM_FILOSOFOS];
        for (int i = 0; i < NUM_FILOSOFOS; i++) {
            palillos[i] = new Semaphore(1, true);
        }

        // Creo el semáforo 'camarero' con N - 1 permisos (4 permisos para 5 filósofos) y modo justo (true).
        // Esta es mi estrategia principal contra el interbloqueo (deadlock):
        // al permitir como máximo a 4 filósofos intentar coger palillos a la vez, garantizo que
        // al menos uno siempre tendrá los dos palillos libres, evitando la espera circular.
        Semaphore camarero = new Semaphore(NUM_FILOSOFOS - 1, true);

        Filosofo[] filosofos = new Filosofo[NUM_FILOSOFOS];
        Thread[] hilos = new Thread[NUM_FILOSOFOS];

        System.out.println("=== INICIO DE LA CENA DE LOS FILÓSOFOS ===");
        System.out.println("Filósofos: " + NUM_FILOSOFOS + " | Comidas por filósofo: " + COMIDAS_POR_FILOSOFO);
        System.out.println("------------------------------------------");

        // Instancio cada filósofo asignándole su palillo izquierdo y derecho en disposición circular
        for (int i = 0; i < NUM_FILOSOFOS; i++) {
            int idFilosofo = i + 1;
            int indiceIzq = i;
            int indiceDer = (i + 1) % NUM_FILOSOFOS;

            filosofos[i] = new Filosofo(
                    idFilosofo,
                    indiceIzq + 1,
                    indiceDer + 1,
                    palillos[indiceIzq],
                    palillos[indiceDer],
                    camarero,
                    COMIDAS_POR_FILOSOFO
            );

            hilos[i] = new Thread(filosofos[i], "Filosofo-" + idFilosofo);
        }

        // Lanzo todos los hilos para que empiecen a ejecutarse de forma concurrente
        for (Thread hilo : hilos) {
            hilo.start();
        }

        // Espero a que todos los filósofos completen sus comidas antes de imprimir el resumen final
        for (Thread hilo : hilos) {
            try {
                hilo.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("El hilo principal fue interrumpido mientras esperaba a " + hilo.getName());
            }
        }

        // Como todos los hilos ya han terminado tras join(), puedo consultar los resultados sin carreras
        mostrarResumenFinal(filosofos, palillos, camarero);
    }

    /**
     * Muestro un resumen final para comprobar de forma objetiva que:
     * 1. Todos los filósofos han comido las rondas esperadas (sin inanición).
     * 2. Ningún palillo ni permiso del camarero ha quedado bloqueado (liberación correcta en finally).
     */
    private static void mostrarResumenFinal(Filosofo[] filosofos, Semaphore[] palillos, Semaphore camarero) {
        System.out.println("------------------------------------------");
        System.out.println("=== RESUMEN FINAL DE COMPROBACIÓN ===");

        boolean todosComieron = true;
        for (Filosofo f : filosofos) {
            int comidas = f.getComidasRealizadas();
            System.out.println("Filósofo " + f.getId() + ": " + comidas + "/" + COMIDAS_POR_FILOSOFO + " comidas realizadas.");
            if (comidas != COMIDAS_POR_FILOSOFO) {
                todosComieron = false;
            }
        }

        boolean palillosLibres = true;
        for (int i = 0; i < palillos.length; i++) {
            if (palillos[i].availablePermits() != 1) {
                palillosLibres = false;
                System.out.println("ERROR: El palillo " + (i + 1) + " tiene " + palillos[i].availablePermits() + " permisos.");
            }
        }

        boolean camareroOk = camarero.availablePermits() == (NUM_FILOSOFOS - 1);

        System.out.println("Comprobación inanición (todos comieron): " + (todosComieron ? "OK" : "ERROR"));
        System.out.println("Comprobación palillos liberados (5/5):   " + (palillosLibres ? "OK" : "ERROR"));
        System.out.println("Comprobación camarero liberado (4/4):    " + (camareroOk ? "OK" : "ERROR"));
    }
}