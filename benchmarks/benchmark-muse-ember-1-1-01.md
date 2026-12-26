# Muse Ember 1.1 benchmark to cover usage and latency

| configuración | max_tokens | timeout (s) | reasoning_effort | response_format | latencia (ms) | total_tokens | reasoning_tokens | finish_reason | campos correctos | notas |
|---|---:|---:|---|---|---:|---:|---:|---|---:|---|
| final (run 3) | 1024 | 300 | minimal | sí (json_schema) | 1441 p50 / 3576 p95 | 1733.5 (promedio) | n/a | n/a | 27/30 casos (0.9) | `serviceInterested` y `summary` por coseno ≥ 0.65 con `embeddinggemma`<br/>fallos: `case-13` (summary), `case-17` (requireHuman), `case-25` (mensaje vacío rechazado antes del LLM) |

## Detalle de la corrida

- Modelo: `muse-ember-1.1`
- Prompt: `prompts-v3` (`EVAL_VARIANT=3`), `temperature=0.0`
- Dataset: `evals/cases.jsonl`, 30 casos (6 categorías)
- Resultados: `evals/results/3.raw.jsonl`, `3.score.jsonl`, `3.report.json`
- Pass rate: `0.9` (`27/30`), sin flags de alucinación
- Evolución: run 1 `0.367` → run 2 `0.4` → run 3 `0.9`
- Latencia: p50 `1441 ms`, p95 `3576 ms`
- Tokens: promedio `1733.5` por caso (`tokensIn` 1553–1602, `tokensOut` 78–247)
- `reasoning_tokens` y `finish_reason` no se registran en `RawEvalRecord`, por eso figuran como `n/a`

## Reproducir

```bash
export LLM_API_URL="..."
export LLM_API_KEY="..."
export LLM_MODEL="muse-ember-1.1"
export EMBEDDINGS_URL="http://localhost:11434/api/embed"
export EMBEDDINGS_MODEL="embeddinggemma"
export EVAL_RUN_ID="3"
export EVAL_VARIANT="3"

./mvnw spring-boot:run -Dspring-boot.run.profiles=eval
./mvnw spring-boot:run -Dspring-boot.run.profiles=score
./mvnw spring-boot:run -Dspring-boot.run.profiles=report
```
