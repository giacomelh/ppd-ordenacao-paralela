/**
 * Bubble sort sequencial classico, usado so como linha de base para medir
 * o speedup dos algoritmos paralelos (nao faz parte da entrega paralela).
 */
public class SequentialBubbleSort {

    public static void sort(int[] arr) {
        int n = arr.length;
        for (int i = 0; i < n - 1; i++) {
            boolean trocou = false;
            for (int j = 0; j < n - 1 - i; j++) {
                if (arr[j] > arr[j + 1]) {
                    int tmp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = tmp;
                    trocou = true;
                }
            }
            if (!trocou) break;
        }
    }
}
