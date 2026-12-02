# PSP · La cena de los filósofos

Solución en Java al problema clásico de la cena de los filósofos usando `java.util.concurrent.Semaphore`.

## Estrategia de sincronización

- **Exclusión mutua:** 5 semáforos binarios (`new Semaphore(1, true)`), uno por cada palillo.
- **Prevención de interbloqueo:** semáforo contador `camarero` (`new Semaphore(4, true)`), que limita a `N - 1` los
  filósofos que pueden intentar coger palillos a la vez, rompiendo la espera circular.
- **Prevención de inanición:** modo justo (`fair = true`) en todos los semáforos (cola FIFO).
- **Liberación segura:** cada `acquire()` tiene su `release()` emparejado en un bloque `finally`.

## Estructura

- `src/filosofos/Filosofo.java`: implementa `Runnable` con el ciclo pensar, hambriento y comer.
- `src/filosofos/Principal.java`: inicializa los semáforos, lanza los 5 hilos, espera con `join()` y muestra el resumen
  de comprobación final.