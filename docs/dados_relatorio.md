# Dados experimentais — RPG com concorrência (Java / Apache Pekko)

Gerado automaticamente por `Main --batch` em 28/11/2026 18:44.

## 1. Ambiente de execução

| Item | Valor |
|---|---|
| Processador | Intel Xeon E5-2673 v3 @ 2,40 GHz (12 núcleos físicos, 24 lógicos) |
| Memória RAM | ≈ 16 GB |
| Núcleos lógicos disponíveis (`availableProcessors`) | 24 |
| Heap máximo da JVM | 4096 MB |
| Java | 27.0.1.1 (Oracle Corporation) |
| JVM | Java HotSpot(TM) 64-Bit Server VM 27.0.1.1+4-22 |
| Sistema operacional | Windows 10 10.0 (amd64) |
| Argumentos da JVM | `-Xmx4g -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 --sun-misc-unsafe-memory-access=allow` |
| Metodologia | 2 execuções de aquecimento descartadas + 5 execuções medidas; tempos com `System.nanoTime()`; desvio padrão amostral (n−1); speedup = tempo sequencial ÷ tempo concorrente; `System.gc()` antes de cada medição |
| Formato dos arquivos | CSV, UTF-8, 1 registro por linha |

## 2. Etapa 1 — Geração de dados (sequencial × concorrente)

### PEQUENO — 5,000 registros (≈ 0.6 MB)

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 17.05 | 3.22 | 1.00× |
| Concorrente, 1 thread | 16.37 | 4.04 | 1.04× |
| Concorrente, 2 threads | 9.61 | 1.53 | 1.77× |
| Concorrente, 4 threads | 10.47 | 0.93 | 1.63× |
| Concorrente, 8 threads | 7.44 | 1.19 | 2.29× |

### MEDIO — 100,000 registros (≈ 11.4 MB)

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 157.50 | 17.73 | 1.00× |
| Concorrente, 1 thread | 149.26 | 14.03 | 1.06× |
| Concorrente, 2 threads | 115.39 | 4.73 | 1.36× |
| Concorrente, 4 threads | 79.74 | 4.28 | 1.98× |
| Concorrente, 8 threads | 63.79 | 4.14 | 2.47× |

### GRANDE — 1,000,000 registros (≈ 114.8 MB)

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 1465.90 | 48.17 | 1.00× |
| Concorrente, 1 thread | 1129.02 | 70.29 | 1.30× |
| Concorrente, 2 threads | 698.23 | 95.40 | 2.10× |
| Concorrente, 4 threads | 493.60 | 27.55 | 2.97× |
| Concorrente, 8 threads | 486.80 | 31.14 | 3.01× |

### GIGANTE — 3,000,000 registros (≈ 346.5 MB)

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 4300.86 | 80.73 | 1.00× |
| Concorrente, 1 thread | 3236.26 | 39.57 | 1.33× |
| Concorrente, 2 threads | 1669.17 | 35.21 | 2.58× |
| Concorrente, 4 threads | 1332.08 | 54.42 | 3.23× |
| Concorrente, 8 threads | 1264.43 | 52.68 | 3.40× |

## 3. Etapa 2 — Leitura e parsing (sequencial × concorrente)

### PEQUENO — 5,000 registros

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 21.88 | 4.01 | 1.00× |
| Concorrente, 1 thread | 20.12 | 4.00 | 1.09× |
| Concorrente, 2 threads | 11.99 | 2.90 | 1.83× |
| Concorrente, 4 threads | 10.39 | 2.20 | 2.11× |
| Concorrente, 8 threads | 7.41 | 0.33 | 2.95× |

### MEDIO — 100,000 registros

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 296.36 | 12.84 | 1.00× |
| Concorrente, 1 thread | 318.79 | 10.67 | 0.93× |
| Concorrente, 2 threads | 186.14 | 35.60 | 1.59× |
| Concorrente, 4 threads | 113.62 | 5.57 | 2.61× |
| Concorrente, 8 threads | 68.30 | 5.95 | 4.34× |

### GRANDE — 1,000,000 registros

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 2785.18 | 57.42 | 1.00× |
| Concorrente, 1 thread | 2750.43 | 28.98 | 1.01× |
| Concorrente, 2 threads | 1672.66 | 42.09 | 1.67× |
| Concorrente, 4 threads | 1031.23 | 24.55 | 2.70× |
| Concorrente, 8 threads | 769.70 | 21.68 | 3.62× |

### GIGANTE — 3,000,000 registros

| Modo | Média (ms) | Desvio padrão (ms) | Speedup |
|---|---:|---:|---:|
| Sequencial | 8503.56 | 117.29 | 1.00× |
| Concorrente, 1 thread | 8313.23 | 103.23 | 1.02× |
| Concorrente, 2 threads | 4963.06 | 97.30 | 1.71× |
| Concorrente, 4 threads | 3297.88 | 68.81 | 2.58× |
| Concorrente, 8 threads | 2295.83 | 89.84 | 3.70× |

## 4. Etapa 3 — Tempo das operações individuais (uma única thread)

Cada execução parte de um repositório novo com 10,000 personagens. Mede-se, em lote: 10,000 `buscar` (IDs existentes sorteados), 10,000 `adicionar` (IDs novos), `salvarEmArquivo` (20,000 registros, CSV) e 10,000 `remover` (os IDs adicionados). Tempos por operação em µs; salvar em ms. 2 execuções de aquecimento descartadas e 5 medidas (média ± desvio padrão).

| Implementação | buscar (µs/op) | adicionar (µs/op) | remover (µs/op) | salvarEmArquivo (ms) |
|---|---:|---:|---:|---:|
| Sequencial | 0.048 ± 0.017 | 0.120 ± 0.078 | 0.062 ± 0.016 | 67.42 ± 75.81 |
| Locks (ReadWriteLock) | 0.069 ± 0.001 | 0.087 ± 0.052 | 0.082 ± 0.047 | 22.00 ± 0.22 |
| Atores Pekko | 19.093 ± 1.002 | 18.691 ± 0.572 | 17.990 ± 0.495 | 37.52 ± 4.86 |

## 5. Etapa 3 — Simulação concorrente de carga mista (Locks × Atores Pekko)

Repositório inicial com 10,000 personagens; cada thread cliente executa 20,000 operações (50% `buscar`, 25% `adicionar` com IDs exclusivos, 25% `remover` de IDs sorteados). A carga total cresce com o número de threads. 2 execuções de aquecimento descartadas e 5 medidas. "Escalabilidade" = throughput com N threads ÷ throughput com 1 thread da mesma implementação.

### 5.1 Desempenho

| Threads | Implementação | Média (ms) | Desvio padrão (ms) | Throughput (ops/s) | Escalabilidade |
|---:|---|---:|---:|---:|---:|
| 1 | Locks (ReadWriteLock) | 4.90 | 1.09 | 4,233,251 | 1.00× |
| 1 | Atores Pekko | 407.23 | 24.33 | 49,244 | 1.00× |
| 2 | Locks (ReadWriteLock) | 15.70 | 3.79 | 2,641,896 | 0.62× |
| 2 | Atores Pekko | 366.60 | 19.52 | 109,367 | 2.22× |
| 4 | Locks (ReadWriteLock) | 49.88 | 11.04 | 1,666,050 | 0.39× |
| 4 | Atores Pekko | 301.34 | 38.54 | 268,946 | 5.46× |
| 8 | Locks (ReadWriteLock) | 92.19 | 3.86 | 1,737,945 | 0.41× |
| 8 | Atores Pekko | 451.36 | 20.80 | 355,064 | 7.21× |

### 5.2 Comparativo de throughput

| Threads | Locks (ops/s) | Atores Pekko (ops/s) | Locks ÷ Atores |
|---:|---:|---:|---:|
| 1 | 4,233,251 | 49,244 | 85.96× |
| 2 | 2,641,896 | 109,367 | 24.16× |
| 4 | 1,666,050 | 268,946 | 6.19× |
| 8 | 1,737,945 | 355,064 | 4.89× |

### 5.3 Prova de consistência (`Inicial + Adicionados − Removidos = Final`)

Valores da última execução medida de cada configuração; a última coluna conta as execuções medidas consistentes.

| Threads | Implementação | Inicial | Adicionados | Removidos | Esperado | Final real | Consistente | Execuções consistentes |
|---:|---|---:|---:|---:|---:|---:|:---:|---:|
| 1 | Locks (ReadWriteLock) | 10,000 | 4,982 | 4,119 | 10,863 | 10,863 | Sim | 5/5 |
| 1 | Atores Pekko | 10,000 | 4,983 | 4,133 | 10,850 | 10,850 | Sim | 5/5 |
| 2 | Locks (ReadWriteLock) | 10,000 | 9,997 | 7,454 | 12,543 | 12,543 | Sim | 5/5 |
| 2 | Atores Pekko | 10,000 | 10,028 | 7,502 | 12,526 | 12,526 | Sim | 5/5 |
| 4 | Locks (ReadWriteLock) | 10,000 | 19,782 | 13,266 | 16,516 | 16,516 | Sim | 5/5 |
| 4 | Atores Pekko | 10,000 | 20,102 | 13,284 | 16,818 | 16,818 | Sim | 5/5 |
| 8 | Locks (ReadWriteLock) | 10,000 | 40,191 | 23,931 | 26,260 | 26,260 | Sim | 5/5 |
| 8 | Atores Pekko | 10,000 | 40,340 | 23,967 | 26,373 | 26,373 | Sim | 5/5 |

