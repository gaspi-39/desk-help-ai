# desk-help-ai

Herramienta en Java/Spring Boot para convertir mensajes de leads en tickets estructurados (`LeadTicket`) usando un modelo LLM con salida validada por JSON Schema.

## Qué hace

- Lee casos desde `src/main/resources/cases.json`.
- Construye el prompt desde `src/main/resources/prompts-v1/`.
- Llama a un endpoint de chat completions compatible con OpenAI.
- Valida la respuesta contra `src/main/resources/schema.json` y reglas de negocio.
- Incluye un modo de evaluación en lote para correr varios casos en paralelo.

## Requisitos

- Java 21
- Maven Wrapper (incluido: `./mvnw`)
- Variables de entorno del modelo:
  - `LLM_API_URL`
  - `LLM_API_KEY`
  - `LLM_MODEL`

Podés usar `.env.example` como referencia.

## Ejecución

### Modo normal (un caso)

```bash
export LLM_API_URL="..."
export LLM_API_KEY="..."
export LLM_MODEL="..."
./mvnw spring-boot:run
```

El runner por defecto (`TriageApp`, profile `!eval`) procesa un caso de `cases.json`.

### Modo evaluación en lote (profile `eval`)

Ejecuta varios casos usando un pool de hilos (`BatchCaseEvaluationRunner`).

```bash
export LLM_API_URL="..."
export LLM_API_KEY="..."
export LLM_MODEL="..."
SPRING_PROFILES_ACTIVE=eval EVAL_POOL_SIZE=2 EVAL_CASES_TO_PROCESS=3 ./mvnw spring-boot:run
```

Variables opcionales:
- `EVAL_POOL_SIZE` (default: `5`)
- `EVAL_CASES_TO_PROCESS` (default: `8`, limitado por la cantidad de casos disponibles)

## Benchmarks

- [Benchmark Inkling 2 Small 01](benchmarks/benchmark-inkling-2-small-01.md)

## Tests

```bash
./mvnw test
```
