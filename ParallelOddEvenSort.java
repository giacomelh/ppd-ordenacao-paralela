import java.util.concurrent.BrokenBarrierException;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Odd-Even Transposition Sort paralelo (Habermann, 1972).
 *
 * O algoritmo alterna N fases pares e impares, N = tamanho do array:
 *   - fase par:   compara e troca os pares (0,1), (2,3), (4,5), ...
 *   - fase impar: compara e troca os pares (1,2), (3,4), (5,6), ...
 *
 * Dentro de uma mesma fase, os pares nao se sobrepoem, entao todas as
 * comparacoes/trocas daquela fase sao independentes entre si e podem correr
 * em paralelo sem lock. O que exige sincronizacao e a fronteira ENTRE fases:
 * a fase seguinte usa indices que a fase anterior pode ter alterado, entao
 * nenhuma thread pode comecar a proxima fase antes de todas terminarem a
 * atual. Isso e feito com uma CyclicBarrier.
 *
 * Prova de corretude (classica): apos N fases alternadas, o array esta
 * garantidamente ordenado (mesmo argumento do bubble sort sequencial, so que
 * aqui varias comparacoes acontecem ao mesmo tempo em vez de uma por vez).
 */
public class ParallelOddEvenSort {

    private final int[] arr;
    private final int numThreads;
    private final CyclicBarrier barreira;
    private final AtomicLong trocas = new AtomicLong();

    public ParallelOddEvenSort(int[] arr, int numThreads) {
        this.arr = arr;
        this.numThreads = numThreads;
        this.barreira = new CyclicBarrier(numThreads);
    }

    public long sort() throws InterruptedException {
        Thread[] workers = new Thread[numThreads];
        for (int t = 0; t < numThreads; t++) {
            final int id = t;
            workers[t] = new Thread(() -> worker(id), "OddEven-Worker-" + t);
        }
        for (Thread w : workers) w.start();
        for (Thread w : workers) w.join();
        return trocas.get();
    }

    private void worker(int id) {
        int n = arr.length;
        for (int fase = 0; fase < n; fase++) {
            boolean fasePar = (fase % 2 == 0);
            int inicio = fasePar ? 0 : 1;

            // cada thread cuida de um subconjunto disjunto dos pares desta fase
            for (int i = inicio + id * 2; i + 1 < n; i += numThreads * 2) {
                if (arr[i] > arr[i + 1]) {
                    int tmp = arr[i];
                    arr[i] = arr[i + 1];
                    arr[i + 1] = tmp;
                    trocas.incrementAndGet();
                }
            }

            try {
                barreira.await(); // ninguem passa para a proxima fase sem todo mundo terminar essa
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (BrokenBarrierException e) {
                return;
            }
        }
    }
}
