# desk-help-ai

Herramienta en Java/Spring Boot para convertir mensajes de leads en tickets estructurados (`LeadTicket`) usando un modelo LLM con salida validada por JSON Schema, y un pipeline de evaluación reproducible con embeddings locales.

## Qué hace

- Lee casos desde `evals/cases.jsonl` (o `src/main/resources/cases.json` en el modo normal).
- Construye el prompt desde `src/main/resources/prompts-v3/`.
- Llama a un endpoint de chat completions compatible con OpenAI y captura latencia y tokens.
- Valida la respuesta contra `src/main/resources/schema.json` y reglas de negocio.
- Evalúa en lote (`eval`), puntúa los resultados (`score`), genera reportes (`report`) y compara corridas (`compare`).
- Compara `serviceInterested` por similitud coseno usando `embeddinggemma` en Ollama local, en vez de exigir coincidencia exacta.

## Requisitos

- Java 21
- Maven Wrapper (incluido: `./mvnw`)
- Ollama v0.11.10+ con el modelo `embeddinggemma` (`ollama pull embeddinggemma`) para el profile `score`
- Variables de entorno:
  - Chat: `LLM_API_URL`, `LLM_API_KEY`, `LLM_MODEL`
  - Embeddings locales: `EMBEDDINGS_URL` (default implícito `http://localhost:11434/api/embed`), `EMBEDDINGS_MODEL` (default `embeddinggemma`)
  - Evaluación: `EVAL_RUN_ID`, `EVAL_VARIANT`, `EVAL_POOL_SIZE`, `EVAL_CASES_TO_PROCESS`
  - Comparación: `EVAL_BASELINE_RUN_ID`, `EVAL_CANDIDATE_RUN_ID`

Usá `.env.example` como referencia. Nunca commitees `LLM_API_KEY` ni un `.env`.

## Ejecución

### Modo normal (un caso)

```bash
export LLM_API_URL="..."
export LLM_API_KEY="..."
export LLM_MODEL="..."
./mvnw spring-boot:run
```

El runner por defecto (`TriageApp`, profile `!eval & !score & !report & !compare & !test`) procesa el primer caso de `cases.json`.

### Modo evaluación en lote (profile `eval`)

Ejecuta casos en paralelo con un pool de hilos (`BatchCaseEvaluationRunner`) y escribe `evals/results/<EVAL_RUN_ID>.raw.jsonl`.

```bash
export EVAL_RUN_ID="1"
export EVAL_VARIANT="3"
./mvnw spring-boot:run -Dspring-boot.run.profiles=eval
```

Variables opcionales:
- `EVAL_POOL_SIZE` (default: `5`)
- `EVAL_CASES_TO_PROCESS` (default: `30`, limitado por la cantidad de casos disponibles)
- `EVAL_VARIANT` (default en el runner: `v1`)

### Modo scoring (profile `score`)

Puntúa cada registro crudo contra `evals/cases.jsonl` (`BatchCaseScoreRunner` + `CaseScorer`) y escribe `evals/results/<EVAL_RUN_ID>.score.jsonl`. Requiere Ollama corriendo con `embeddinggemma` para comparar `serviceInterested` por coseno (umbral `0.8`).

```bash
export EMBEDDINGS_URL="http://localhost:11434/api/embed"
export EMBEDDINGS_MODEL="embeddinggemma"
./mvnw spring-boot:run -Dspring-boot.run.profiles=score
```

### Modo reporte (profile `report`)

Genera `evals/results/<EVAL_RUN_ID>.report.json` con pass rate, desglose por categoría, fallos por campo, latencia p50/p95 y promedio de tokens (`ReportRunner` + `ReportGenerator`).

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=report
```

### Modo comparación (profile `compare`)

Compara dos corridas y detecta regresiones y mejoras (`CompareRunner` + `RunComparator`), escribiendo `evals/results/<candidate>-vs-<baseline>.compare.json`.

```bash
export EVAL_BASELINE_RUN_ID="1"
export EVAL_CANDIDATE_RUN_ID="3"
./mvnw spring-boot:run -Dspring-boot.run.profiles=compare
```

## Benchmarks

- [Benchmark Inkling 2 Small 01](benchmarks/benchmark-inkling-2-small-01.md)
- [Benchmark Muse Ember 1.1 01](benchmarks/benchmark-muse-ember-1-1-01.md)

## Tests

```bash
./mvnw test
```
