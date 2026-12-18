#!/usr/bin/env python3
"""Check backend permission declarations against sys_menu and guard the permission model."""

from __future__ import annotations

import re
import sys
from collections import defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]

JAVA_MODULES = [
    "ruoyi-admin",
    "ruoyi-blog",
    "ruoyi-study",
    "ruoyi-generator",
    "ruoyi-framework",
    "ruoyi-system",
    "ruoyi-common",
    "ruoyi-quartz",
]

PERMISSION_PATTERNS = [
    re.compile(r"@ss\.hasPermi\(\s*['\"]([^'\"]+)['\"]\s*\)"),
    re.compile(r"@ss\.hasAnyPermi\(\s*['\"]([^'\"]+)['\"]\s*\)"),
    re.compile(r"SecurityUtils\.hasPermi\(\s*['\"]([^'\"]+)['\"]\s*\)"),
]

ROLE_PATTERNS = [
    re.compile(r"@ss\.hasRole\s*\("),
    re.compile(r"@ss\.hasAnyRoles\s*\("),
    re.compile(r"SecurityUtils\.hasRole\s*\("),
]

ROLE_SCAN_EXEMPTIONS = {
    "ruoyi-common/src/main/java/com/ruoyi/common/utils/SecurityUtils.java",
    "ruoyi-framework/src/main/java/com/ruoyi/framework/web/service/PermissionService.java",
}

FRONTEND_ROLE_PATTERNS = [
    re.compile(r"\bcheckRole\s*\("),
    re.compile(r"\bv-hasRole\b"),
    re.compile(r"\$auth\.hasRole\s*\("),
    re.compile(r"\$auth\.hasAnyRole"),
]

INSERT_MENU_PATTERN = re.compile(
    r"INSERT\s+(?:IGNORE\s+)?INTO\s+`?sys_menu`?\s*(?:\(([^)]*)\))?\s*VALUES\s*",
    re.IGNORECASE,
)


def iter_source_files(base: Path, suffixes: tuple[str, ...]):
    if not base.exists():
        return
    for path in base.rglob("*"):
        if not path.is_file() or "node_modules" in path.parts or "target" in path.parts:
            continue
        if path.suffix.lower() in suffixes:
            yield path


def collect_backend_permissions() -> tuple[dict[str, list[str]], list[str]]:
    usages: dict[str, list[str]] = defaultdict(list)
    role_violations: list[str] = []

    for module in JAVA_MODULES:
        base = ROOT / module / "src" / "main" / "java"
        for path in iter_source_files(base, (".java",)):
            rel = path.relative_to(ROOT).as_posix()
            text = path.read_text(encoding="utf-8", errors="replace")
            for line_no, line in enumerate(text.splitlines(), 1):
                for pattern in PERMISSION_PATTERNS:
                    for match in pattern.finditer(line):
                        for permission in match.group(1).split(","):
                            permission = permission.strip()
                            if permission:
                                usages[permission].append(f"{rel}:{line_no}")
                if rel in ROLE_SCAN_EXEMPTIONS:
                    continue
                for pattern in ROLE_PATTERNS:
                    if pattern.search(line):
                        role_violations.append(f"{rel}:{line_no}: {line.strip()}")
                        break

    return usages, role_violations


def scan_frontend_role_checks() -> list[str]:
    violations: list[str] = []
    for app in ("admin", "portal"):
        base = ROOT / "frontend" / "apps" / app / "src" / "views"
        for path in iter_source_files(base, (".vue", ".js", ".ts")):
            rel = path.relative_to(ROOT).as_posix()
            text = path.read_text(encoding="utf-8", errors="replace")
            for line_no, line in enumerate(text.splitlines(), 1):
                for pattern in FRONTEND_ROLE_PATTERNS:
                    if pattern.search(line):
                        violations.append(f"{rel}:{line_no}: {line.strip()}")
                        break
    return violations


def find_statement_end(text: str, start: int) -> int:
    quote: str | None = None
    escaped = False
    i = start
    while i < len(text):
        ch = text[i]
        if quote:
            if escaped:
                escaped = False
            elif ch == "\\":
                escaped = True
            elif ch == quote:
                if i + 1 < len(text) and text[i + 1] == quote:
                    i += 1
                else:
                    quote = None
        elif ch in ("'", '"'):
            quote = ch
        elif ch == ";":
            return i
        i += 1
    raise ValueError("未找到 SQL 语句结束分号")


def parse_value_tuples(values: str) -> list[list[str]]:
    tuples: list[list[str]] = []
    i = 0
    n = len(values)

    while i < n:
        while i < n and (values[i].isspace() or values[i] == ","):
            i += 1
        if i >= n or values[i] != "(":
            break

        i += 1
        depth = 1
        fields: list[str] = []
        field: list[str] = []
        quote: str | None = None
        escaped = False

        while i < n and depth > 0:
            ch = values[i]
            if quote:
                field.append(ch)
                if escaped:
                    escaped = False
                elif ch == "\\":
                    escaped = True
                elif ch == quote:
                    if i + 1 < n and values[i + 1] == quote:
                        field.append(values[i + 1])
                        i += 1
                    else:
                        quote = None
                i += 1
                continue

            if ch in ("'", '"'):
                quote = ch
                field.append(ch)
            elif ch == "(":
                depth += 1
                field.append(ch)
            elif ch == ")":
                depth -= 1
                if depth == 0:
                    fields.append("".join(field).strip())
                    tuples.append(fields)
                else:
                    field.append(ch)
            elif ch == "," and depth == 1:
                fields.append("".join(field).strip())
                field = []
            else:
                field.append(ch)
            i += 1

    return tuples


def unquote_sql(value: str) -> str:
    value = value.strip()
    if value.upper() == "NULL":
        return ""
    if len(value) >= 2 and value[0] in ("'", '"') and value[-1] == value[0]:
        quote = value[0]
        value = value[1:-1]
        value = value.replace(quote + quote, quote)
        value = value.replace("\\" + quote, quote).replace("\\\\", "\\")
    return value


def collect_menu_permissions() -> set[str]:
    permissions: set[str] = set()
    sql_dir = ROOT / "sql"
    for path in sorted(sql_dir.glob("*.sql")):
        text = path.read_text(encoding="utf-8", errors="replace")
        for match in INSERT_MENU_PATTERN.finditer(text):
            columns_raw = match.group(1)
            columns = None
            if columns_raw:
                columns = [part.strip().strip("`").lower() for part in columns_raw.split(",")]
            start = match.end()
            end = find_statement_end(text, start)
            values = text[start:end]
            perms_index = columns.index("perms") if columns and "perms" in columns else 13
            for fields in parse_value_tuples(values):
                if perms_index >= len(fields):
                    continue
                permission = unquote_sql(fields[perms_index]).strip()
                if permission:
                    permissions.add(permission)
    return permissions


def main() -> int:
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")

    usages, java_role_violations = collect_backend_permissions()
    frontend_role_violations = scan_frontend_role_checks()
    menu_permissions = collect_menu_permissions()

    missing = sorted(set(usages) - menu_permissions)
    menu_only = sorted(menu_permissions - set(usages))
    role_violations = java_role_violations + frontend_role_violations

    print("Permission consistency check")
    print(f"  backend permission literals : {len(usages)}")
    print(f"  sys_menu permissions        : {len(menu_permissions)}")
    print(f"  role-name business checks   : {len(role_violations)}")

    if missing:
        print("\nERROR: 后端使用但 sys_menu 中不存在的权限：")
        for permission in missing:
            print(f"  - {permission}")
            for location in usages[permission]:
                print(f"      {location}")

    if role_violations:
        print("\nERROR: 业务代码仍按角色名判断权限：")
        for location in role_violations:
            print(f"  - {location}")

    if menu_only:
        print("\nWARN: 菜单中存在但当前未在后端扫描到的权限（可能供前端或框架使用）：")
        for permission in menu_only:
            print(f"  - {permission}")

    if missing or role_violations:
        print("\nResult: FAIL")
        return 1

    print("\nResult: PASS")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
