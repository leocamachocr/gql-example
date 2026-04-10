<!-- ARCHIVO GENERADO — no editar directamente -->
<!-- Editar shared/AGENT_CORE.md y ejecutar: python3 scripts/sync.py -->
<!-- Hash fuente: 0ec358d4 -->

# Instrucciones para agentes autónomos

## Comandos de compilación

### Compilar y testear
```bash
# Correr todos los tests (H2, no requiere PostgreSQL)
./gradlew test

# Compilar sin tests
./gradlew build -x test
```

### Levantar en local
```bash
# Requiere PostgreSQL corriendo localmente
./gradlew bootRun --args='--spring.profiles.active=local'
```

### Antes de un PR
- [ ] `./gradlew test` pasa sin errores ni warnings de compilación
- [ ] No hay `TODO` sin resolver en el código entregado
- [ ] Nuevas tablas tienen su migración Liquibase creada
- [ ] Tests de resolver usan `@SpringBootTest` con `ExecutionGraphQlServiceTester`
