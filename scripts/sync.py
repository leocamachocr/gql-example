#!/usr/bin/env python3
"""
agent-sync: sincroniza shared/AGENT_CORE.md con CLAUDE.md y .github/copilot-instructions.md

Uso:
  python3 sync.py           — sincronizar todo
  python3 sync.py --init    — inicializar estructura en proyecto nuevo
  python3 sync.py --check   — solo verificar, sin escribir (para CI)
  python3 sync.py --commands-only — solo sincronizar slash commands
"""

import argparse
import hashlib
import os
import re
import sys
import textwrap
from datetime import datetime, timezone
from pathlib import Path

COPILOT_CHAR_LIMIT = 12000
GENERATED_HEADER = """\
<!-- ARCHIVO GENERADO — no editar directamente -->
<!-- Editar shared/AGENT_CORE.md y ejecutar: python3 scripts/sync.py -->
<!-- Hash fuente: {source_hash} -->

"""
SECTION_TRUNCATION_THRESHOLD = 800


def find_project_root() -> Path:
    """Sube desde cwd buscando shared/AGENT_CORE.md o .git"""
    current = Path.cwd()
    for candidate in [current, *current.parents]:
        if (candidate / "shared" / "AGENT_CORE.md").exists():
            return candidate
        if (candidate / ".git").exists():
            return candidate
    return current


def read_core(root: Path) -> str:
    core_path = root / "shared" / "AGENT_CORE.md"
    if not core_path.exists():
        print(f"ERROR: No se encontró {core_path}")
        print("  Ejecutar con --init para inicializar la estructura.")
        sys.exit(1)
    return core_path.read_text(encoding="utf-8")


def file_hash(path: Path) -> str:
    if not path.exists():
        return ""
    return hashlib.md5(path.read_bytes()).hexdigest()


# ─── Generadores ──────────────────────────────────────────────────────────────

def generate_claude_md(core: str, root: Path) -> str:
    """Genera CLAUDE.md para Claude Code."""
    ts = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    header = GENERATED_HEADER.format(source_hash=hashlib.md5(core.encode()).hexdigest()[:8])

    # Construir sección de comandos disponibles
    commands_dir = root / ".claude" / "commands"
    commands_section = ""
    if commands_dir.exists():
        commands = sorted(commands_dir.glob("*.md"))
        if commands:
            lines = ["## Comandos disponibles\n"]
            for cmd in commands:
                name = cmd.stem
                first_line = ""
                text = cmd.read_text(encoding="utf-8")
                for line in text.splitlines():
                    line = line.strip()
                    if line and not line.startswith("#"):
                        first_line = line[:80]
                        break
                lines.append(f"- `/project:{name}` — {first_line}")
            commands_section = "\n".join(lines) + "\n\n"

    # Sección de estado del proyecto (placeholder si no existe en AGENT_CORE)
    status_section = ""
    if "## Estado del proyecto" not in core:
        status_section = textwrap.dedent("""\
            ## Estado del proyecto
            <!-- El equipo actualiza esta sección semanalmente -->
            **Proyecto**: [nombre]
            **Estado**: [fase actual]
            **Última actualización**: [fecha]

        """)

    return header + commands_section + status_section + core


def truncate_long_sections(core: str) -> str:
    """
    Para copilot-instructions: reemplaza secciones > THRESHOLD chars
    con una referencia al archivo completo.
    Preserva siempre: identidad, modos, criterios, anti-patrones, stack.
    """
    PRESERVE_PATTERNS = [
        r"## (quién|identidad|modos|modo|criterios|anti.patron|stack|dependencias)",
    ]
    preserve_re = re.compile("|".join(PRESERVE_PATTERNS), re.IGNORECASE)

    sections = re.split(r"(?=^## )", core, flags=re.MULTILINE)
    result = []

    for section in sections:
        if not section.strip():
            continue
        # Extraer título
        title_match = re.match(r"^## (.+)", section)
        title = title_match.group(1) if title_match else ""

        if preserve_re.search(title):
            result.append(section)
        elif len(section) > SECTION_TRUNCATION_THRESHOLD:
            short = section[:200].rstrip()
            result.append(
                f"{short}\n\n"
                f"> *Sección completa en `shared/AGENT_CORE.md`.*\n"
                f"> *Adjuntá con `#file:shared/AGENT_CORE.md` para el detalle completo.*\n\n"
            )
        else:
            result.append(section)

    return "\n".join(result)


def generate_copilot_instructions(core: str) -> str:
    """Genera .github/copilot-instructions.md para GitHub Copilot."""
    ts = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    header = GENERATED_HEADER.format(source_hash=hashlib.md5(core.encode()).hexdigest()[:8])

    truncated = truncate_long_sections(core)

    # Agregar nota al final sobre adjuntar AGENT_CORE
    footer = textwrap.dedent("""\

        ---
        ## Contexto extendido
        Para sesiones de documentación compleja, adjuntá:
        - `#file:shared/AGENT_CORE.md` — contexto completo del agente
        - `#file:<documento relevante>` — documento que querés revisar o continuar
    """)

    result = header + truncated + footer

    if len(result) > COPILOT_CHAR_LIMIT:
        overage = len(result) - COPILOT_CHAR_LIMIT
        print(f"ADVERTENCIA: copilot-instructions.md tiene {len(result)} chars "
              f"({overage} sobre el límite de {COPILOT_CHAR_LIMIT}).")
        print("  Considerá reducir secciones en shared/AGENT_CORE.md.")
        print("  Ver referencias/sync-rules.md sección 'Límites'.")

    return result


def generate_prompt_from_command(cmd_path: Path) -> str:
    """Convierte un .claude/commands/*.md a .github/prompts/*.prompt.md"""
    text = cmd_path.read_text(encoding="utf-8")

    # Extraer descripción del primer párrafo no-heading
    description = ""
    for line in text.splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            description = line[:120]
            break

    # Transformar $ARGUMENTS → {input}
    body = text.replace("$ARGUMENTS", "{input}")

    # Quitar referencias a shared/AGENT_CORE.md (Copilot no puede leer eso solo)
    body = re.sub(
        r"(ver|usando|en)\s+`?shared/AGENT_CORE\.md`?[^\n]*",
        "(ver instrucciones del agente en el workspace)",
        body,
        flags=re.IGNORECASE,
    )

    frontmatter = f"---\ndescription: {description}\n---\n\n"
    return frontmatter + body


def extract_layer_sections(core: str) -> list[dict]:
    """
    Extrae secciones marcadas con [layer:name applyTo="glob"] de AGENT_CORE.
    Retorna lista de {name, apply_to, content}.
    """
    pattern = re.compile(
        r"^## \[layer:(\w+)\s+applyTo=\"([^\"]+)\"\]\n(.*?)(?=^## |\Z)",
        re.MULTILINE | re.DOTALL,
    )
    return [
        {"name": m.group(1), "apply_to": m.group(2), "content": m.group(3).strip()}
        for m in pattern.finditer(core)
    ]


def generate_agents_md(core: str) -> str:
    """Genera AGENTS.md con instrucciones operacionales."""
    ts = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    header = GENERATED_HEADER.format(source_hash=hashlib.md5(core.encode()).hexdigest()[:8])

    # Buscar sección operacional en AGENT_CORE
    ops_match = re.search(
        r"## (comandos de compilación|build|operacional|agents\.md).*?(?=^## |\Z)",
        core, re.MULTILINE | re.DOTALL | re.IGNORECASE,
    )

    if ops_match:
        ops_content = ops_match.group(0)
    else:
        ops_content = textwrap.dedent("""\
            ## Instrucciones operacionales

            <!-- Completar con comandos reales del proyecto -->

            ### Compilar
            ```bash
            # agregar comando de compilación
            ```

            ### Ejecutar pruebas
            ```bash
            # agregar comando de pruebas
            ```

            ### Antes de un PR
            - [ ] Compilación pasa sin errores
            - [ ] Todas las pruebas pasan
            - [ ] No hay código comentado
        """)

    return header + "# Instrucciones para agentes autónomos\n\n" + ops_content


def generate_ci_workflow(root: Path) -> str:
    """Genera el workflow de GitHub Actions para verificar sincronización."""
    sync_script_path = "scripts/sync.py"  # relativo a la raíz del proyecto

    return textwrap.dedent(f"""\
        # Verifica que CLAUDE.md y copilot-instructions.md estén sincronizados
        # con shared/AGENT_CORE.md. Falla si hay diferencias.
        name: Check agent sync

        on:
          pull_request:
            paths:
              - 'shared/AGENT_CORE.md'
              - 'CLAUDE.md'
              - '.github/copilot-instructions.md'
              - '.claude/commands/**'
              - '.github/prompts/**'

        jobs:
          check-sync:
            runs-on: ubuntu-latest
            steps:
              - uses: actions/checkout@v4

              - name: Verificar sincronización del agente
                run: python3 {sync_script_path} --check

              - name: Verificar tamaño de copilot-instructions
                run: |
                  SIZE=$(wc -c < .github/copilot-instructions.md)
                  echo "Tamaño: $SIZE chars"
                  if [ "$SIZE" -gt 12000 ]; then
                    echo "ERROR: copilot-instructions.md supera 12000 chars ($SIZE)"
                    exit 1
                  fi
    """)


# ─── Operaciones principales ──────────────────────────────────────────────────

def sync_all(root: Path, check_only: bool = False) -> bool:
    """Sincroniza todos los archivos. Retorna True si todo estuvo en sync."""
    core = read_core(root)
    all_ok = True

    files_to_sync = {
        root / "CLAUDE.md": generate_claude_md(core, root),
        root / ".github" / "copilot-instructions.md": generate_copilot_instructions(core),
        root / "AGENTS.md": generate_agents_md(core),
    }

    # Instrucciones por capa
    layers = extract_layer_sections(core)
    for layer in layers:
        # .github/instructions/<name>.instructions.md
        inst_path = root / ".github" / "instructions" / f"{layer['name']}.instructions.md"
        inst_content = f"---\napplyTo: \"{layer['apply_to']}\"\n---\n\n{layer['content']}\n"
        files_to_sync[inst_path] = inst_content

        # CLAUDE.md por subdirectorio (inferir directorio del glob)
        glob_dir = layer["apply_to"].split("/")[0]
        subdir_claude = root / glob_dir / "CLAUDE.md"
        files_to_sync[subdir_claude] = (
            GENERATED_HEADER.format(source_hash=hashlib.md5(core.encode()).hexdigest()[:8])
            + layer["content"] + "\n"
        )

    out_of_sync = []
    for dest_path, content in files_to_sync.items():
        existing = dest_path.read_text(encoding="utf-8") if dest_path.exists() else None
        if existing != content:
            out_of_sync.append(dest_path)
            if not check_only:
                dest_path.parent.mkdir(parents=True, exist_ok=True)
                dest_path.write_text(content, encoding="utf-8")
                print(f"  ✓ {dest_path.relative_to(root)}")

    # CI workflow: solo generar si no existe
    ci_path = root / ".github" / "workflows" / "check-agent-sync.yml"
    if not ci_path.exists() and not check_only:
        ci_path.parent.mkdir(parents=True, exist_ok=True)
        ci_path.write_text(generate_ci_workflow(root), encoding="utf-8")
        print(f"  ✓ {ci_path.relative_to(root)} (nuevo)")

    if check_only:
        if out_of_sync:
            all_ok = False
            print("ARCHIVOS DESINCRONIZADOS:")
            for p in out_of_sync:
                print(f"  ✗ {p.relative_to(root)}")
            print("\nEjecutar: python3 scripts/sync.py")
        else:
            print("✓ Todo sincronizado.")

    return all_ok


def sync_commands_only(root: Path, check_only: bool = False) -> bool:
    """Sincroniza solo los slash commands."""
    commands_dir = root / ".claude" / "commands"
    prompts_dir = root / ".github" / "prompts"

    if not commands_dir.exists():
        print("No se encontró .claude/commands/")
        return True

    all_ok = True
    for cmd_file in sorted(commands_dir.glob("*.md")):
        prompt_file = prompts_dir / f"{cmd_file.stem}.prompt.md"
        content = generate_prompt_from_command(cmd_file)
        existing = prompt_file.read_text(encoding="utf-8") if prompt_file.exists() else None

        if existing != content:
            all_ok = False
            if not check_only:
                prompts_dir.mkdir(parents=True, exist_ok=True)
                prompt_file.write_text(content, encoding="utf-8")
                print(f"  ✓ {prompt_file.relative_to(root)}")
            else:
                print(f"  ✗ {prompt_file.relative_to(root)} desincronizado")

    return all_ok


def init_structure(root: Path):
    """Inicializa la estructura en un proyecto nuevo."""
    core_path = root / "shared" / "AGENT_CORE.md"

    if core_path.exists():
        print(f"Ya existe {core_path}. Ejecutar sin --init para sincronizar.")
        sys.exit(0)

    # Crear directorios
    for d in [
        root / "shared",
        root / ".claude" / "commands",
        root / ".github" / "instructions",
        root / ".github" / "prompts",
        root / ".github" / "workflows",
        root / "docs" / "adr",
    ]:
        d.mkdir(parents=True, exist_ok=True)
        print(f"  mkdir {d.relative_to(root)}")

    # Copiar plantilla de AGENT_CORE
    template_path = Path(__file__).parent.parent / "assets" / "templates" / "AGENT_CORE_template.md"
    if template_path.exists():
        core_path.write_text(template_path.read_text(encoding="utf-8"), encoding="utf-8")
    else:
        core_path.write_text(_minimal_core_template(), encoding="utf-8")
    print(f"  ✓ shared/AGENT_CORE.md (desde plantilla)")

    # Comando de ejemplo
    example_cmd = root / ".claude" / "commands" / "revisar.md"
    example_cmd.write_text(
        "# revisar\n\nRevisá el archivo en $ARGUMENTS.\n"
        "Identificá problemas y proponé mejoras concretas.\n",
        encoding="utf-8",
    )
    print(f"  ✓ .claude/commands/revisar.md (ejemplo)")

    # Sincronizar todo
    print("\nGenerando archivos derivados...")
    sync_all(root)

    print(f"""
Estructura inicializada. Próximos pasos:
  1. Editar shared/AGENT_CORE.md con las instrucciones de tu agente
  2. Ejecutar: python3 scripts/sync.py
  3. Hacer commit de todos los archivos generados

NUNCA editar directamente:
  - CLAUDE.md
  - .github/copilot-instructions.md
  - .github/prompts/*.prompt.md
""")


def _minimal_core_template() -> str:
    return textwrap.dedent("""\
        # Agente — [Nombre del Proyecto]

        ## Quién sos

        [Describe la identidad del agente: rol, expertise, tono]

        ## Modos de trabajo

        ### Modo GENERAR
        [Cuándo y cómo generar contenido nuevo]

        ### Modo REVISAR
        [Cuándo y cómo revisar contenido existente]

        ## Reglas

        **Siempre:**
        - [Regla 1]

        **Nunca:**
        - [Anti-patrón 1]

        ## Stack tecnológico

        - [Tecnología 1]
        - [Tecnología 2]

        ## [layer:backend applyTo="src/**/*.java"]
        <!-- Reglas específicas para el backend. Esta sección genera:
             .github/instructions/backend.instructions.md
             backend/CLAUDE.md (si existe ese directorio) -->

        [Reglas del backend]

        ## [layer:frontend applyTo="frontend/**/*.tsx,frontend/**/*.ts"]
        <!-- Reglas específicas para el frontend -->

        [Reglas del frontend]
    """)


# ─── CLI ──────────────────────────────────────────────────────────────────────

def main():
    parser = argparse.ArgumentParser(description="Sincroniza archivos de agente Claude Code ↔ Copilot")
    parser.add_argument("--init", action="store_true", help="Inicializar estructura en proyecto nuevo")
    parser.add_argument("--check", action="store_true", help="Solo verificar, sin escribir (para CI)")
    parser.add_argument("--commands-only", action="store_true", help="Solo sincronizar slash commands")
    args = parser.parse_args()

    root = find_project_root()
    print(f"Raíz del proyecto: {root}\n")

    if args.init:
        init_structure(root)
        return

    if args.commands_only:
        ok = sync_commands_only(root, check_only=args.check)
        sys.exit(0 if ok else 1)

    ok = sync_all(root, check_only=args.check)
    if not args.check:
        sync_commands_only(root)

    sys.exit(0 if ok else 1)


if __name__ == "__main__":
    main()
