import java.util.Random;

/**
 * Ponto de entrada: gera um array aleatorio, faz duas copias identicas, e
 * dispara Bubble Sort paralelo e Odd-Even Sort paralelo ao mesmo tempo, cada
 * um em sua propria thread de controle (alem das threads de trabalho internas
 * de cada algoritmo). No final compara tempo, numero de trocas e corretude
 * contra uma versao sequencial usada so como linha de base de desempenho.
 */
public class Main {

    public static void main(String[] args) throws InterruptedException {
        int tamanho = args.length > 0 ? Integer.parseInt(args[0]) : 8000;
        int numThreads = args.length > 1 ? Integer.parseInt(args[1]) : Runtime.getRuntime().availableProcessors();

        int[] base = gerarArrayAleatorio(tamanho, 42);
        int[] arrBolha = base.clone();
        int[] arrOddEven = base.clone();
        int[] arrSequencial = base.clone();

        System.out.println("Tamanho do array: " + tamanho);
        System.out.println("Threads de trabalho por algoritmo: " + numThreads);
        System.out.println();

        ParallelBubbleSort bolha = new ParallelBubbleSort(arrBolha, numThreads);
        ParallelOddEvenSort oddEven = new ParallelOddEvenSort(arrOddEven, numThreads);

        long[] tempoBolha = new long[1];
        long[] trocasBolha = new long[1];
        long[] tempoOddEven = new long[1];
        long[] trocasOddEven = new long[1];

        Thread threadBolha = new Thread(() -> {
            long ini = System.nanoTime();
            try {
                trocasBolha[0] = bolha.sort();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            tempoBolha[0] = System.nanoTime() - ini;
        }, "Bolha-Controller");

        Thread threadOddEven = new Thread(() -> {
            long ini = System.nanoTime();
            try {
                trocasOddEven[0] = oddEven.sort();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            tempoOddEven[0] = System.nanoTime() - ini;
        }, "OddEven-Controller");

        // as duas ordenacoes completas comecam juntas e correm ao mesmo tempo
        threadBolha.start();
        threadOddEven.start();
        threadBolha.join();
        threadOddEven.join();

        long iniSeq = System.nanoTime();
        SequentialBubbleSort.sort(arrSequencial);
        long tempoSeq = System.nanoTime() - iniSeq;

        System.out.printf("Bubble Sort paralelo:    %8.2f ms | %,10d trocas | ordenado=%b%n",
                tempoBolha[0] / 1_000_000.0, trocasBolha[0], estaOrdenado(arrBolha));
        System.out.printf("Odd-Even Sort paralelo:  %8.2f ms | %,10d trocas | ordenado=%b%n",
                tempoOddEven[0] / 1_000_000.0, trocasOddEven[0], estaOrdenado(arrOddEven));
        System.out.printf("Bubble Sort sequencial:  %8.2f ms (linha de base)%n",
                tempoSeq / 1_000_000.0);
        System.out.println();
        System.out.printf("Speedup Bubble paralelo x sequencial:   %.2fx%n", tempoSeq / (double) tempoBolha[0]);
        System.out.printf("Speedup Odd-Even paralelo x sequencial: %.2fx%n", tempoSeq / (double) tempoOddEven[0]);
    }

    private static int[] gerarArrayAleatorio(int n, long seed) {
        Random rnd = new Random(seed);
        int[] arr = new int[n];
        for (int i = 0; i < n; i++) arr[i] = rnd.nextInt(1_000_000);
        return arr;
    }

    private static boolean estaOrdenado(int[] arr) {
        for (int i = 1; i < arr.length; i++) {
            if (arr[i - 1] > arr[i]) return false;
        }
        return true;
    }
}
