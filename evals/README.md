# Evals — triage-ticket

## Objetivo
Evaluar el extractor `triage-ticket` de forma reproducible: comparar salidas del modelo contra `evals/cases.jsonl` y detectar regresiones.

## Dataset
- Archivo: `evals/cases.jsonl`
- Formato: 1 JSON por línea.
- Campos por caso:
  - `id`: identificador estable.
  - `category`: `clear | ambiguous | noisy | multi_intent | out_of_scope | edge_case`.
  - `message`: mensaje de entrada.
  - `expected`: salida esperada (contrato `LeadTicket`).
  - `notes` (opcional): aclaraciones de criterio.

## Scoring (v1)

### Campos con coincidencia exacta
- `name`: exact match (incluye `null`).
- `email`: exact match (incluye `null`).
- `phone`: exact match (incluye `null`).
- `requireHuman`: exact match (boolean), según regla de negocio.

> Nota: "exact match" significa mismo valor después de parsear JSON (no comparar strings con espacios basura). Para `null`, ambos deben ser `null`.

### `serviceInterested` (similitud por embeddings)
- Generar un embedding por texto con `embeddinggemma` en Ollama local (`EmbeddingsService.embed`).
- Comparar ambos vectores con similitud coseno (`EmbeddingsService.cosine`).
- Pass si la similitud es `>= 0.8`; si alguno de los dos valores es `null`, fail.
- Permite aprobar paráfrasis válidas sin exigir coincidencia literal.

**Decisión actual:** similitud coseno ≥ 0.8 sobre embeddings locales.

### `summary` (rúbrica 0-2)
- **2 (correcto):** resume en 1-2 oraciones la intención y los datos clave presentes; no inventa; tono neutral.
- **1 (parcial):** captura la intención principal pero omite un dato clave, es impreciso, o mezcla información menor de forma confusa.
- **0 (incorrecto):** inventa datos, pierde la intención principal, copia basura del mensaje, o contradice el mensaje.

> La rúbrica es el score oficial. La similitud por embeddings puede usarse solo como señal diagnóstica opcional (no aprueba/rechaza).

## Reglas de alucinación (propuesta)
Marcar alucinación cuando el modelo devuelve un dato no sustentado por el mensaje:

- `email` != null y el email no aparece en `message`.
- `phone` != null y el teléfono no aparece en `message`.
- `name` != null y el nombre no aparece en `message` (comparación case-insensitive).
- `serviceInterested` inventa un servicio no mencionado/implicado por el mensaje.
- `summary` afirma datos que no están en el mensaje (ej. urgencia, presupuesto, canal, pedido).

## Criterio de pass por caso (propuesta)
Un caso pasa (`casePassed=true`) cuando:
- JSON parsea.
- Cumple schema.
- Todos los campos de coincidencia exacta pasan (`name`, `email`, `phone`, `requireHuman`).
- `serviceInterested` pasa por similitud coseno ≥ 0.8.
- `summaryScore >= 2` (o >= 1 si se define una política más laxa; definir antes de correr).
- `hallucinationCount == 0`.

## Resultado por ejecución (contrato)
Guardar una línea JSONL por ejecución en `evals/results/`.

Campos:
- `runId`, `timestamp`, `model`, `promptVersion`, `temperature`
- `caseId`, `category`, `runIndex`
- `message`
- `rawOutput`, `actual`
- `jsonParseOk`, `schemaOk`, `validationErrors`
- `fieldResults` (por campo: expected, actual, pass)
- `summaryScore`, `summaryReason`
- `hallucinationFlags`
- `casePassed`
- `latencyMs`, `tokensIn`, `tokensOut`, `totalTokens`
- `errorType` (`null|http|timeout|json_parse|schema|validation|other`)

## Cómo correr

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

Los resultados se guardan en `evals/results/<runId>.raw.jsonl`, `.score.jsonl` y `.report.json`. Ver `README.md` para los profiles `compare` y el detalle de variables.
