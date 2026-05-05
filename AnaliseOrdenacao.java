import javax.swing.*;
import java.awt.*;
import java.io.FileWriter;
import java.io.IOException;
import java.util.Arrays;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;
import java.util.concurrent.RecursiveTask;
import java.util.concurrent.atomic.AtomicBoolean;

public class AnaliseOrdenacao extends JFrame {

    private JTextArea logArea;
    private JButton btnIniciar;
    private JComboBox<Integer> comboThreads;
    private static final int[] TAMANHOS = {1000, 5000, 10000, 20000}; // Tamanhos dos arrays para o teste
    private static final int AMOSTRAS = 5;

    public AnaliseOrdenacao() {
        setTitle("Análise de Algoritmos de Busca/Ordenação");
        setSize(700, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLayout(new BorderLayout());

        // Painel Superior (Controles)
        JPanel painelControles = new JPanel();
        painelControles.add(new JLabel("Núcleos/Threads:"));
        Integer[] threadsOptions = {2, 4, 8, 16};
        comboThreads = new JComboBox<>(threadsOptions);
        comboThreads.setSelectedItem(Runtime.getRuntime().availableProcessors());
        painelControles.add(comboThreads);

        btnIniciar = new JButton("Iniciar Benchmark");
        btnIniciar.addActionListener(e -> iniciarBenchmark());
        painelControles.add(btnIniciar);

        add(painelControles, BorderLayout.NORTH);

        // Área de Log
        logArea = new JTextArea();
        logArea.setEditable(false);
        JScrollPane scrollPane = new JScrollPane(logArea);
        add(scrollPane, BorderLayout.CENTER);
    }

    private void log(String mensagem) {
        SwingUtilities.invokeLater(() -> {
            logArea.append(mensagem + "\n");
            logArea.setCaretPosition(logArea.getDocument().getLength());
        });
    }

    private void iniciarBenchmark() {
        btnIniciar.setEnabled(false);
        int numThreads = (Integer) comboThreads.getSelectedItem();
        log("Iniciando testes finais com " + numThreads + " threads...");

        new Thread(() -> {
            try (FileWriter csvWriter = new FileWriter("resultados_benchmark.csv")) {
                csvWriter.append("Algoritmo,Modo,Tamanho,Amostra,Tempo(ms)\n");

                for (int tamanho : TAMANHOS) {
                    log("\n--- Testando arrays de tamanho: " + tamanho + " ---");
                    for (int amostra = 1; amostra <= AMOSTRAS; amostra++) {
                        int[] arrayOriginal = gerarArrayAleatorio(tamanho);

                        // Testes Seriais e Paralelos
                        executarTeste(csvWriter, "Bubble Sort", "Serial", tamanho, amostra, arrayOriginal, numThreads);
                        executarTeste(csvWriter, "Bubble Sort", "Paralelo", tamanho, amostra, arrayOriginal, numThreads);
                        
                        executarTeste(csvWriter, "Selection Sort", "Serial", tamanho, amostra, arrayOriginal, numThreads);
                        executarTeste(csvWriter, "Selection Sort", "Paralelo", tamanho, amostra, arrayOriginal, numThreads);

                        executarTeste(csvWriter, "Merge Sort", "Serial", tamanho, amostra, arrayOriginal, numThreads);
                        executarTeste(csvWriter, "Merge Sort", "Paralelo", tamanho, amostra, arrayOriginal, numThreads);

                        executarTeste(csvWriter, "Quick Sort", "Serial", tamanho, amostra, arrayOriginal, numThreads);
                        executarTeste(csvWriter, "Quick Sort", "Paralelo", tamanho, amostra, arrayOriginal, numThreads);
                    }
                }
                log("\nTestes concluídos com sucesso! Resultados atualizados salvos em 'resultados_benchmark.csv'.");
            } catch (IOException ex) {
                log("Erro ao salvar CSV: " + ex.getMessage());
            } finally {
                SwingUtilities.invokeLater(() -> btnIniciar.setEnabled(true));
            }
        }).start();
    }

    private void executarTeste(FileWriter csvWriter, String algoritmo, String modo, int tamanho, int amostra, int[] arrayOriginal, int numThreads) throws IOException {
        int[] array = Arrays.copyOf(arrayOriginal, arrayOriginal.length);
        long tempoInicio = System.currentTimeMillis();

        if (modo.equals("Serial")) {
            switch (algoritmo) {
                case "Bubble Sort" -> bubbleSortSerial(array);
                case "Selection Sort" -> selectionSortSerial(array);
                case "Merge Sort" -> mergeSortSerial(array, 0, array.length - 1);
                case "Quick Sort" -> quickSortSerial(array, 0, array.length - 1);
            }
        } else {
            ForkJoinPool pool = new ForkJoinPool(numThreads);
            switch (algoritmo) {
                case "Bubble Sort" -> oddEvenSortParalelo(array, pool); 
                case "Selection Sort" -> selectionSortParalelo(array, pool); 
                case "Merge Sort" -> pool.invoke(new MergeSortTask(array, 0, array.length - 1));
                case "Quick Sort" -> pool.invoke(new QuickSortTask(array, 0, array.length - 1));
            }
            pool.shutdown();
        }

        long tempoFim = System.currentTimeMillis();
        long tempoExecucao = tempoFim - tempoInicio;

        csvWriter.append(String.format("%s,%s,%d,%d,%d\n", algoritmo, modo, tamanho, amostra, tempoExecucao));
        log(String.format("%s (%s) - Tamanho: %d | Amostra %d | Tempo: %d ms", algoritmo, modo, tamanho, amostra, tempoExecucao));
    }

    private int[] gerarArrayAleatorio(int tamanho) {
        Random rand = new Random();
        int[] array = new int[tamanho];
        for (int i = 0; i < tamanho; i++) {
            array[i] = rand.nextInt(100000);
        }
        return array;
    }

    // =========================================================
    // ALGORITMOS SERIAIS
    // =========================================================

    private void bubbleSortSerial(int[] arr) {
        int n = arr.length;
        for (int i = 0; i < n - 1; i++) {
            for (int j = 0; j < n - i - 1; j++) {
                if (arr[j] > arr[j + 1]) {
                    int temp = arr[j];
                    arr[j] = arr[j + 1];
                    arr[j + 1] = temp;
                }
            }
        }
    }

    private void selectionSortSerial(int[] arr) {
        int n = arr.length;
        for (int i = 0; i < n - 1; i++) {
            int min_idx = i;
            for (int j = i + 1; j < n; j++) {
                if (arr[j] < arr[min_idx]) {
                    min_idx = j;
                }
            }
            int temp = arr[min_idx];
            arr[min_idx] = arr[i];
            arr[i] = temp;
        }
    }

    private void mergeSortSerial(int[] arr, int l, int r) {
        if (l < r) {
            int m = (l + r) / 2;
            mergeSortSerial(arr, l, m);
            mergeSortSerial(arr, m + 1, r);
            merge(arr, l, m, r);
        }
    }

    private void quickSortSerial(int[] arr, int low, int high) {
        if (low < high) {
            int pi = partition(arr, low, high);
            quickSortSerial(arr, low, pi - 1);
            quickSortSerial(arr, pi + 1, high);
        }
    }

    private void merge(int[] arr, int l, int m, int r) {
        int n1 = m - l + 1;
        int n2 = r - m;
        int[] L = new int[n1];
        int[] R = new int[n2];
        System.arraycopy(arr, l, L, 0, n1);
        System.arraycopy(arr, m + 1, R, 0, n2);

        int i = 0, j = 0, k = l;
        while (i < n1 && j < n2) {
            if (L[i] <= R[j]) {
                arr[k] = L[i];
                i++;
            } else {
                arr[k] = R[j];
                j++;
            }
            k++;
        }
        while (i < n1) { arr[k] = L[i]; i++; k++; }
        while (j < n2) { arr[k] = R[j]; j++; k++; }
    }

    private int partition(int[] arr, int low, int high) {
        int pivot = arr[high];
        int i = (low - 1);
        for (int j = low; j < high; j++) {
            if (arr[j] < pivot) {
                i++;
                int temp = arr[i];
                arr[i] = arr[j];
                arr[j] = temp;
            }
        }
        int temp = arr[i + 1];
        arr[i + 1] = arr[high];
        arr[high] = temp;
        return i + 1;
    }

    // =========================================================
    // ALGORITMOS PARALELOS
    // =========================================================

    class MergeSortTask extends RecursiveAction {
        private int[] arr; private int l, r;
        public MergeSortTask(int[] arr, int l, int r) { this.arr = arr; this.l = l; this.r = r; }
        @Override
        protected void compute() {
            if (l < r) {
                int m = (l + r) / 2;
                invokeAll(new MergeSortTask(arr, l, m), new MergeSortTask(arr, m + 1, r));
                merge(arr, l, m, r);
            }
        }
    }

    class QuickSortTask extends RecursiveAction {
        private int[] arr; private int low, high;
        public QuickSortTask(int[] arr, int low, int high) { this.arr = arr; this.low = low; this.high = high; }
        @Override
        protected void compute() {
            if (low < high) {
                int pi = partition(arr, low, high);
                invokeAll(new QuickSortTask(arr, low, pi - 1), new QuickSortTask(arr, pi + 1, high));
            }
        }
    }

    // Implementação final do Selection Sort Paralelo (Dividindo a busca do mínimo em Threads)
    class MinIndexTask extends RecursiveTask<Integer> {
        int[] arr; int start; int end;
        public MinIndexTask(int[] arr, int start, int end) { this.arr = arr; this.start = start; this.end = end; }
        
        @Override
        protected Integer compute() {
            if (end - start < 1000) {
                int minIdx = start;
                for (int i = start + 1; i < end; i++) {
                    if (arr[i] < arr[minIdx]) minIdx = i;
                }
                return minIdx;
            } else {
                int mid = start + (end - start) / 2;
                MinIndexTask t1 = new MinIndexTask(arr, start, mid);
                MinIndexTask t2 = new MinIndexTask(arr, mid, end);
                t1.fork();
                int min2 = t2.compute();
                int min1 = t1.join();
                return arr[min1] < arr[min2] ? min1 : min2;
            }
        }
    }

    private void selectionSortParalelo(int[] arr, ForkJoinPool pool) {
        int n = arr.length;
        for (int i = 0; i < n - 1; i++) {
            int minIdx = pool.invoke(new MinIndexTask(arr, i, n));
            int temp = arr[minIdx];
            arr[minIdx] = arr[i];
            arr[i] = temp;
        }
    }

    // Implementação final do Bubble Sort Paralelo (Odd-Even Transposition Sort)
    class OddEvenTask extends RecursiveAction {
        int[] arr; int start; int end; AtomicBoolean isSorted;
        public OddEvenTask(int[] arr, int start, int end, AtomicBoolean isSorted) {
            this.arr = arr; this.start = start; this.end = end; this.isSorted = isSorted;
        }
        @Override
        protected void compute() {
            if (end - start <= 2000) {
                boolean localSwapped = false;
                for (int i = start; i < end - 1; i += 2) {
                    if (arr[i] > arr[i + 1]) {
                        int temp = arr[i]; arr[i] = arr[i + 1]; arr[i + 1] = temp;
                        localSwapped = true;
                    }
                }
                if (localSwapped) isSorted.set(false);
            } else {
                int mid = start + (end - start) / 2;
                if ((mid - start) % 2 != 0) mid++; 
                invokeAll(new OddEvenTask(arr, start, mid, isSorted), new OddEvenTask(arr, mid, end, isSorted));
            }
        }
    }

    private void oddEvenSortParalelo(int[] arr, ForkJoinPool pool) {
        AtomicBoolean isSorted = new AtomicBoolean(false);
        while (!isSorted.get()) {
            isSorted.set(true);
            pool.invoke(new OddEvenTask(arr, 1, arr.length, isSorted)); // Fase ímpar
            pool.invoke(new OddEvenTask(arr, 0, arr.length, isSorted)); // Fase par
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            new AnaliseOrdenacao().setVisible(true);
        });
    }
}