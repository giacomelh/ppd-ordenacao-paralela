# Ordenação Paralela: Bubble Sort e Odd-Even Transposition Sort

Trabalho Prático Final da disciplina de Programação Paralela e Distribuída (URI Erechim, Ciência da Computação, Turma 003824T2, 2026/1).

Aluno: Henrique José Giacomel Neto — RA 108112

## Tecnologias utilizadas

- **Java** (JDK padrão, sem dependências externas)
- Concorrência nativa da JVM: `java.lang.Thread`, `java.util.concurrent.CyclicBarrier`, `java.util.concurrent.atomic.AtomicLong` e `PriorityQueue` (*k-way merge*)

## Problema e objetivo

Algoritmos de ordenação sequenciais como o bubble sort têm complexidade O(n²) e escalam mal para conjuntos grandes de dados. Este trabalho aplica conceitos de programação concorrente para dividir o trabalho de ordenação entre múltiplas threads e coordená-las com mecanismos de sincronização corretos, medindo o ganho real de desempenho contra a versão sequencial.

São implementados dois algoritmos distintos, ambos paralelizados e executando **ao mesmo tempo** sobre cópias independentes do mesmo array de entrada.

## Organização do projeto

```text
ppd-ordenacao-paralela/
├── Main.java                 # Orquestração simultânea, medição de tempo, validação e speedup
├── ParallelBubbleSort.java   # Bubble Sort particionado por blocos + k-way merge
├── ParallelOddEvenSort.java  # Odd-Even Transposition Sort sincronizado com CyclicBarrier
└── SequentialBubbleSort.java # Referência sequencial para cálculo de speedup
```

## Abordagem

### Bubble Sort paralelo (`ParallelBubbleSort.java`)

O array é dividido em N blocos contíguos, um por thread. Cada thread ordena seu bloco com bubble sort clássico, sem acessar memória de outra thread, então essa etapa não precisa de exclusão mútua. Depois que todas as threads terminam (`join`), os blocos já ordenados são mesclados sequencialmente com uma fila de prioridade (k-way merge).

A limitação estrutural do bubble sort é essa: cada troca depende do resultado da troca anterior no mesmo par de índices adjacentes, então só existe paralelismo real dividindo o problema em blocos independentes.

### Odd-Even Transposition Sort paralelo (`ParallelOddEvenSort.java`)

Algoritmo clássico (Habermann, 1972) que alterna N fases pares e ímpares, N = tamanho do array:

- fase par: compara e troca os pares (0,1), (2,3), (4,5)...
- fase ímpar: compara e troca os pares (1,2), (3,4), (5,6)...

Dentro de uma mesma fase os pares não se sobrepõem, então todas as comparações são independentes e rodam em paralelo sem lock, cada thread cuidando de um subconjunto disjunto dos pares. A sincronização é necessária apenas na fronteira entre fases, feita com uma `CyclicBarrier`: nenhuma thread avança para a próxima fase sem que todas tenham terminado a atual.

### Execução simultânea

`Main.java` dispara as duas ordenações completas ao mesmo tempo, cada uma em sua própria thread de controle (`Bolha-Controller` e `OddEven-Controller`), que por sua vez gerenciam suas próprias threads de trabalho internas. Um contador atômico (`AtomicLong`) registra o total de trocas em cada algoritmo.

## Como compilar e rodar

```bash
javac *.java
java Main [tamanho] [numThreads]
```

Parâmetros opcionais (padrão: 8000 elementos, threads = núcleos disponíveis):

```bash
java Main 40000 8
```

## Resultados

Testado em uma máquina com 16 núcleos lógicos, array de inteiros aleatórios (semente fixa para reprodutibilidade):

| n / threads | Bubble paralelo | Odd-Even paralelo | Bubble sequencial | Speedup (bolha) |
|---|---|---|---|---|
| 5.000 / 4 | 127,0 ms | 275,0 ms | 29,8 ms | 0,23x |
| 20.000 / 4 | 794,1 ms | 7.269,7 ms | 630,3 ms | 0,79x |
| 40.000 / 8 | 2.239,6 ms | 23.314,4 ms | 3.251,9 ms | 1,45x |

Os dois algoritmos produzem sempre um array corretamente ordenado (verificado programaticamente após cada execução).

O bubble sort paralelo só supera a versão sequencial quando o problema é grande o suficiente para compensar o custo de criar threads e mesclar blocos, chegando a 1,45x de speedup em 40 mil elementos com 8 threads.

O odd-even sort, apesar de ser classicamente citado como "a versão paralela do bubble sort", teve desempenho pior em todos os tamanhos testados: como o número de fases cresce junto com n, e cada fase termina numa barreira, o custo de sincronização por fase domina o tempo total quando n é grande. É um resultado contraintuitivo: o algoritmo com mais paralelismo teórico por fase perde para o particionamento em blocos porque paga um preço de sincronização a cada uma das N fases, enquanto o bubble particionado sincroniza só uma vez, no join final.

## Decisões de projeto

Threads brutas (`java.lang.Thread`) foram usadas no lugar de um `ExecutorService` para deixar explícitos os pontos de criação, início e sincronização (`start`/`join`). A `CyclicBarrier` foi escolhida por ser reutilizável entre as N fases do odd-even sort sem precisar recriar o mecanismo de sincronização a cada iteração, ao contrário de um `CountDownLatch`, que serve para uma única contagem. O merge final do bubble sort paralelo é sequencial: com poucos blocos (um por núcleo), o custo do merge é pequeno perto do custo de ordenar cada bloco, então paralelizar o merge não compensaria a complexidade extra.

## Referências

- HABERMANN, A. N. *Parallel neighbor-sort (or the glory of the induction principle)*. Carnegie Mellon University, Computer Science Department, 1972.
- GRAMA, Ananth; GUPTA, Anshul; KARYPIS, George; KUMAR, Vipin. *Introduction to Parallel Computing*. 2. ed. Addison-Wesley, 2003.
- TOSCANI, Simão Sirineo; OLIVEIRA, Rômulo Silva de; CARISSIMI, Alexandre da Silva. *Sistemas operacionais e programação concorrente*. Porto Alegre: Sagra Luzzatto, 2003.
- ARNOLD, Ken; GOSLING, James; HOLMES, David. *A Linguagem de Programação Java*. 4. ed. Bookman, 2007.
