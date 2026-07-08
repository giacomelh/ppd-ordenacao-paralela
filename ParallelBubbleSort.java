import java.util.PriorityQueue;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bubble Sort paralelo por particionamento de blocos.
 *
 * O array e dividido em `numThreads` blocos contiguos. Cada thread ordena seu
 * proprio bloco com bubble sort classico, sem tocar em memoria de outra
 * thread (nao ha secao critica dentro do bloco). Ao final, os blocos ja
 * ordenados sao mesclados sequencialmente (k-way merge).
 *
 * Essa particao e o motivo de bubble sort nao ter uma paralelizacao "natural"
 * sobre o array inteiro: cada troca depende do resultado da troca anterior no
 * mesmo par de indices adjacentes, entao so da para paralelizar dividindo o
 * problema em blocos independentes.
 */
public class ParallelBubbleSort {

    private final int[] arr;
    private final int numThreads;
    private final AtomicLong trocas = new AtomicLong();

    public ParallelBubbleSort(int[] arr, int numThreads) {
        this.arr = arr;
        this.numThreads = numThreads;
    }

    public long sort() throws InterruptedException {
        int n = arr.length;
        int tamBloco = (n + numThreads - 1) / numThreads;
        int[][] limites = new int[numThreads][2];
        Thread[] workers = new Thread[numThreads];

        for (int t = 0; t < numThreads; t++) {
            final int inicio = t * tamBloco;
            final int fim = Math.min(inicio + tamBloco, n);
            limites[t] = new int[]{inicio, fim};
            workers[t] = new Thread(() -> bubbleLocal(inicio, fim), "Bolha-Worker-" + t);
        }

        for (Thread w : workers) w.start();
        for (Thread w : workers) w.join();

        mesclarBlocosOrdenados(limites);
        return trocas.get();
    }

    private void bubbleLocal(int inicio, int fim) {
        for (int i = inicio; i < fim - 1; i++) {
            boolean trocou = false;
            for (int j = inicio; j < fim - 1 - (i - inicio); j++) {
                if (arr[j] > arr[j + 1]) {
                    int tmp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = tmp;
                    trocas.incrementAndGet();
                    trocou = true;
                }
            }
            if (!trocou) break;
        }
    }

    private void mesclarBlocosOrdenados(int[][] limites) {
        int n = arr.length;
        int k = limites.length;
        int[] resultado = new int[n];
        int[] ponteiro = new int[k];

        PriorityQueue<int[]> fila = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));
        for (int b = 0; b < k; b++) {
            if (limites[b][0] < limites[b][1]) {
                fila.add(new int[]{arr[limites[b][0]], b});
            }
        }

        for (int idx = 0; idx < n; idx++) {
            int[] menor = fila.poll();
            resultado[idx] = menor[0];
            int bloco = menor[1];
            ponteiro[bloco]++;
            int proximo = limites[bloco][0] + ponteiro[bloco];
            if (proximo < limites[bloco][1]) {
                fila.add(new int[]{arr[proximo], bloco});
            }
        }

        System.arraycopy(resultado, 0, arr, 0, n);
    }
}
