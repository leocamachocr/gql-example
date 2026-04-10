---
applyTo: "src/main/resources/db/changelog/**"
---

# Liquibase — reglas para migraciones de base de datos

## Agregar una migración nueva (dos pasos obligatorios)

Omitir cualquiera de los dos pasos hace que el cambio **no se ejecute**.

### Paso 1 — Crear el archivo SQL

Ubicación: `src/main/resources/db/changelog/`  
Nombre: `NNN-descripcion-en-kebab-case.sql` donde `NNN` es el correlativo siguiente.

```sql
-- Ejemplo: 008-add-status-column-to-questions.sql
ALTER TABLE questions ADD COLUMN status VARCHAR(50) NOT NULL DEFAULT 'ACTIVE';
```

### Paso 2 — Registrar en el master changelog

Agregar **siempre al final** de `db.changelog-master.xml`. Nunca intercalar entre changesets existentes.

```xml
<changeSet id="8" author="tu-usuario">
    <sqlFile path="db/changelog/008-add-status-column-to-questions.sql"/>
</changeSet>
```

---

## Reglas que nunca se violan

### ❌ Nunca modificar un changeset ya ejecutado
Una vez que el archivo SQL fue ejecutado en cualquier ambiente, es **inmutable**.
Si se modifica, Liquibase falla con `checksum mismatch` y la app no arranca.
La corrección siempre es un nuevo changeset.

### ❌ Nunca intercalar changesets
Los changeset IDs son correlativos (`1`, `2`, `3`, ...). No reutilizar IDs eliminados.
Si una migración se descarta antes de producción: eliminar el archivo Y su entrada del master.

### ✅ Un changeset, una responsabilidad
No mezclar DDL y DML en el mismo changeset:

```xml
<!-- ❌ Mal -->
<changeSet id="6" author="lcamacho">
    <sqlFile path="006-create-and-seed-products.sql"/>  <!-- crea tabla Y hace inserts -->
</changeSet>

<!-- ✅ Bien -->
<changeSet id="6" author="lcamacho">
    <sqlFile path="006-create-products-table.sql"/>
</changeSet>
<changeSet id="7" author="lcamacho">
    <sqlFile path="007-seed-products.sql"/>
</changeSet>
```

### ✅ Nombres descriptivos
El nombre del archivo debe explicar qué hace sin necesidad de abrirlo:

```
✅ 008-add-status-column-to-questions.sql
✅ 009-create-course-tags-table.sql
✅ 010-seed-default-topics.sql

❌ 008-update.sql
❌ 009-fix.sql
```

---

## Datos de seed: usar IDs determinísticos

Los `INSERT` de datos iniciales deben usar UUIDs fijos (no `gen_random_uuid()`) para que
sean repetibles si se revisan o reaplican en un ambiente nuevo:

```sql
-- ✅ ID fijo: idempotente y trazable
INSERT INTO courses (id, name, description)
VALUES ('a1b2c3d4-0000-0000-0000-000000000001', 'AWS Cloud Practitioner', 'Fundamentos AWS');
```

---

## Compatibilidad H2 / PostgreSQL

Los scripts del proyecto deben ser compatibles con **ambos motores** (H2 en tests,
PostgreSQL en producción). El perfil `test` usa `MODE=PostgreSQL` en la URL de H2.

- `UUID`, `TEXT`, `BOOLEAN`, `TIMESTAMP`, `VARCHAR(N)` → compatibles en ambos
- `SERIAL` / `SEQUENCE` → preferir `UUID` como PK para evitar diferencias
- `CREATE INDEX` → compatible en ambos
- `ALTER TABLE ... RENAME TO` → compatible en ambos

---

## Contextos por ambiente (datos de desarrollo)

Para changesets que solo deben ejecutarse en desarrollo (seeds, datos de prueba):

```xml
<!-- Solo se ejecuta cuando el perfil activo sea "local" -->
<changeSet id="10" author="lcamacho" context="local">
    <sqlFile path="db/changelog/010-seed-local-test-data.sql"/>
</changeSet>
```

El perfil `local` activa el contexto en `application-local.yml`:
```yaml
spring.liquibase.contexts: local
```

---

## Errores frecuentes

| Error | Causa | Solución |
|---|---|---|
| `checksum mismatch` | Se editó un SQL ya ejecutado | Crear nuevo changeset con la corrección |
| Script SQL no se ejecuta | No está registrado en el master XML | Agregar `<changeSet>` al final del XML |
| `LockException` | Arranque anterior falló con lock activo | `UPDATE DATABASECHANGELOGLOCK SET LOCKED=FALSE...` en la consola |
| App no arranca en tests | H2 no soporta sintaxis específica de PG | Revisar compatibilidad — usar `MODE=PostgreSQL` en URL |
