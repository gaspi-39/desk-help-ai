# Muse Ember 1.1 benchmark to cover usage and latency

| configuración | max_tokens | timeout (s) | reasoning_effort | response_format | latencia (ms) | total_tokens | reasoning_tokens | finish_reason | campos correctos | notas |
|---|---:|---:|---|---|---:|---:|---:|---|---:|---|
| final (run 1) | 1024 | 300 | minimal | sí (json_schema) | 3730 p50 / 3878 p95 | 1129.8 (promedio) | n/a | n/a | 5/5 casos (25/25 campos) | `case-05`: `serviceInterested` con paráfrasis válida aprobada por coseno ≥ 0.8<br/>summary sin rúbrica (`null`) |

## Detalle de la corrida

- Modelo: `muse-ember-1.1`
- Prompt: `prompts-v3` (`EVAL_VARIANT=3`), `temperature=0.0`
- Dataset: `evals/cases.jsonl`, 5 casos procesados (categoría `clear`)
- Resultados: `evals/results/1.raw.jsonl`, `1.score.jsonl`, `1.report.json`
- Pass rate: `1.0` (`5/5`), sin flags de alucinación ni fallos de campo
- Latencia: p50 `3730 ms`, p95 `3878 ms`
- Tokens: promedio `1129.8` por caso (`tokensIn` 896–921, `tokensOut` 182–271)
- `reasoning_tokens` y `finish_reason` no se registran en `RawEvalRecord`, por eso figuran como `n/a`

## Reproducir

```bash
export LLM_API_URL="..."
export LLM_API_KEY="..."
export LLM_MODEL="muse-ember-1.1"
export EMBEDDINGS_URL="http://localhost:11434/api/embed"
export EMBEDDINGS_MODEL="embeddinggemma"
export EVAL_RUN_ID="1"
export EVAL_VARIANT="3"

./mvnw spring-boot:run -Dspring-boot.run.profiles=eval
./mvnw spring-boot:run -Dspring-boot.run.profiles=score
./mvnw spring-boot:run -Dspring-boot.run.profiles=report
```
