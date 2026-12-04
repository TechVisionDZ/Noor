"""One-off migration: Material 3 UI -> NOOR Fluent design system.

Rewrites imports and composable names across the app source. The Fluent
components are native implementations, so this is a name-level migration of
call sites; the behaviour lives in ui/fluent.
"""
import re
import pathlib
import sys

ROOT = pathlib.Path("app/src/main/java")
TESTS = pathlib.Path("app/src/androidTest/java")

FLUENT_IMPORT = "import dz.techvision.noor.ui.fluent.*"

# Ordered: longer / more specific identifiers first.
SYMBOLS = [
    ("MaterialTheme.colorScheme", "FluentTheme.colors"),
    ("MaterialTheme.typography", "FluentTheme.typography"),
    ("MaterialTheme.shapes", "FluentTheme.shapes"),
    ("TopAppBarDefaults", "FluentTopBarDefaults"),
    ("TopAppBar", "FluentTopBar"),
    ("Scaffold", "FluentScaffold"),
    ("AlertDialog", "FluentAlertDialog"),
    ("ModalBottomSheet", "FluentBottomSheet"),
    ("rememberModalBottomSheetState", "rememberFluentBottomSheetState"),
    ("HorizontalDivider", "FluentDivider"),
    ("CircularProgressIndicator", "FluentCircularProgressIndicator"),
    ("LinearProgressIndicator", "FluentProgressIndicator"),
    ("CardDefaults", "FluentCardDefaults"),
    ("ButtonDefaults", "FluentButtonDefaults"),
    ("OutlinedTextField", "FluentOutlinedTextField"),
    ("FilterChip", "FluentFilterChip"),
    ("FilledTonalIconButton", "FluentFilledTonalIconButton"),
    ("IconButton", "FluentIconButton"),
    ("OutlinedButton", "FluentOutlinedButton"),
    ("TextButton", "FluentTextButton"),
    ("Button", "FluentButton"),
    ("RadioButton", "FluentRadioButton"),
    ("Checkbox", "FluentCheckbox"),
    ("Switch", "FluentSwitch"),
    ("Slider", "FluentSlider"),
    ("Surface", "FluentSurface"),
    ("Card", "FluentCard"),
    ("Icon", "FluentIcon"),
    ("Text", "FluentText"),
    ("Divider", "FluentDivider"),
]

M3_IMPORT = re.compile(r"^import androidx\.compose\.material3\..*$", re.MULTILINE)


def migrate(path: pathlib.Path) -> bool:
    text = path.read_text(encoding="utf-8-sig")
    if "androidx.compose.material3" not in text:
        return False
    original = text

    # Drop the Material 3 imports (including ExperimentalMaterial3Api) and any
    # opt-in annotation that referred to them.
    text = M3_IMPORT.sub("", text)
    text = re.sub(r"^\s*@OptIn\(ExperimentalMaterial3Api::class\)\s*\n", "", text, flags=re.MULTILINE)
    text = re.sub(r"ExperimentalMaterial3Api::class,\s*", "", text)
    text = re.sub(r",\s*ExperimentalMaterial3Api::class", "", text)

    # Remove MaterialTheme used as a bare provider (none expected after the
    # theme rewrite, but keep the migration safe).
    text = text.replace("MaterialTheme", "FluentTheme")

    for old, new in SYMBOLS:
        # Only match identifiers, never inside a longer name (FluentText etc.).
        pattern = re.compile(r"(?<![\w.])" + re.escape(old) + r"(?=\s*[({])")
        text = pattern.sub(new, text)

    # Collapse the blank lines the import removal can leave behind.
    text = re.sub(r"\n{3,}", "\n\n", text)

    # Add the Fluent wildcard import next to the other project imports, keeping
    # the import block sorted.
    lines = text.split("\n")
    imports = [i for i, line in enumerate(lines) if line.startswith("import ")]
    if imports:
        insert_at = imports[-1] + 1
        existing = set(lines[i] for i in imports)
        to_add = [FLUENT_IMPORT] if FLUENT_IMPORT not in existing else []
        if to_add:
            lines[insert_at:insert_at] = to_add
    else:
        package_line = next(i for i, line in enumerate(lines) if line.startswith("package "))
        lines[package_line + 1:package_line + 1] = ["", FLUENT_IMPORT]
    text = "\n".join(lines)

    if text != original:
        path.write_text(text, encoding="utf-8")
        return True
    return False


def main() -> None:
    changed = []
    for root in (ROOT, TESTS):
        for path in root.rglob("*.kt"):
            if migrate(path):
                changed.append(str(path))
    print(f"migrated {len(changed)} files")
    for c in changed:
        print(" ", c)


if __name__ == "__main__":
    sys.exit(main())
