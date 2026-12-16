# Inkling 2 small benchmark to cover usage an latency

| configuración | max_tokens | timeout (s) | reasoning_effort | response_format | latencia (ms) | total_tokens | reasoning_tokens | finish_reason | campos correctos | notas |
|---|---:|---:|---|---|---:|---:|---:|---|---:|---|
| baseline actual | 30000 |300  | high (default) | no |174966  |832  |292  | stop| 6/6 | dice correo electronico<br/>en vez de "email" |
| benchmark A | 1024 |300  | none | no |35297  |748  |209  | stop | 6/6 | el summary esta bien pero<br/>es confuso |
| benchmark B | 1024 | 300  | minimal | no |97041  |740  |201  | stop  | 6/6 | summary corto pero mas<br/>claro|
| benchmark C | 1024 |300  | high | no |86016  |869  |329  | stop| 6/6 | dice correo electronico<br/>en vez de "email" |
| final |1024  |125  | minimal| sí |92044  |     749  |208  | stop| 6/6 | config final para punto medio<br/>entre latencia, calidad<br/>y costo|