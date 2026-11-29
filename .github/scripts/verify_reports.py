"""Report CI: parser JUnit per backend, frontend e modulo AI, e riepilogo strutturale."""
import os
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

# Limite di sicurezza: i report sono prodotti dal codice applicativo, quindi non fidati.
MAX_REPORT_BYTES = 20_000_000
DISPLAY = {"backend": "backend", "frontend": "frontend", "ai_service": "ai-service"}


def parse_report(report):
    if Path(report).stat().st_size > MAX_REPORT_BYTES:
        raise OSError("Report troppo grande")
    return ET.parse(report).getroot()


def count_reports(reports):
    total = skipped = errors = 0
    database_skipped = False
    for report in reports:
        for case in parse_report(report).iter("testcase"):
            total += 1
            skipped += case.find("skipped") is not None
            errors += case.find("failure") is not None or case.find("error") is not None
            if "DatabaseIntegrationTest" in case.get("classname", "") and case.find("skipped") is not None:
                database_skipped = True
    return total - skipped, skipped, errors, database_skipped


def database_test_state(reports):
    """Restituisce (presente, saltato, fallito) per DatabaseIntegrationTest."""
    seen = skipped = failed = False
    for report in reports:
        for case in parse_report(report).iter("testcase"):
            if "DatabaseIntegrationTest" not in case.get("classname", ""):
                continue
            seen = True
            skipped = skipped or case.find("skipped") is not None
            failed = failed or case.find("failure") is not None or case.find("error") is not None
    return seen, skipped, failed


def failed_test_names(reports, limit=10):
    names = []
    for report in reports:
        for case in parse_report(report).iter("testcase"):
            if case.find("failure") is None and case.find("error") is None:
                continue
            label = (case.get("classname", "") + "." + case.get("name", "test senza nome")).strip(".")
            # Single-line, bounded plain ASCII text. Never publish assertion messages or secrets.
            label = re.sub(r"[^A-Za-z0-9_ .,:;()/+\-]", "_", label)[:180]
            label = re.sub(r"(?:github_pat_|ghp_|gho_|ghs_|sk-ant-)[A-Za-z0-9_-]+", "REDACTED", label)
            names.append(label)
    return "; ".join(names[:limit]) + (f"; altri {len(names)-limit} (vedi log)" if len(names) > limit else "")


def structural_status(root=Path(".")):
    output = {}
    for name, directory in (("backend", "backend"), ("frontend", "frontend"), ("ai_service", "ai-service")):
        initialized = any(p.is_file() and p.name != ".gitkeep" for p in (root / directory).rglob("*"))
        output[name] = ("Non eseguito (CI applicativa da configurare)" if initialized
                        else "N/A (componente non inizializzato)")
    return output


def structural_summary():
    output = structural_status()
    text = "## CI iniziale: controlli strutturali\n\n"
    text += "\n".join(f"- {name}: {status}" for name, status in output.items())
    text += "\n\nNessun test applicativo eseguito. Build, database, test, coverage e SonarQube saranno configurati con il bootstrap."
    print(text)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as stream:
            stream.write(text + "\n")
    if os.environ.get("GITHUB_OUTPUT"):
        with open(os.environ["GITHUB_OUTPUT"], "a") as stream:
            for name, status in output.items():
                stream.write(f"{name}={status}\n")
    return 0


def report_files(root):
    return {
        "Backend": sorted((root / "backend/target/surefire-reports").glob("TEST-*.xml"))
                   + sorted((root / "backend/target/failsafe-reports").glob("TEST-*.xml")),
        "Frontend": [root / "frontend/test-results/junit.xml"],
        "AI service": [root / "ai-service/test-results/junit.xml"],
    }


def main():
    if "--structural-only" in sys.argv:
        return structural_summary()
    # In CI i report vengono scaricati in una directory separata dal checkout.
    root = Path(os.environ.get("INEED_REPORTS_DIR") or ".")
    summary = []
    output = {}
    failed = False
    for name, reports in report_files(root).items():
        key = name.lower().replace(" ", "_")
        try:
            if not reports:
                raise OSError("Nessun report")
            executed, skipped, errors, _ = count_reports(reports)
            print(f"{name}: eseguiti={executed}, falliti/errori={errors}, saltati={skipped}")
            output[key] = f"{executed - errors} superati, {errors} falliti/errori, {skipped} saltati"
            output[key + "_failed"] = failed_test_names(reports)
            summary.append(f"| {name} | {executed - errors} | {errors} | {skipped} |")
            failed |= not executed or bool(errors)
            if name == "Backend" and os.environ.get("INEED_DB_TESTS") == "true":
                seen, db_skipped, db_failed = database_test_state(reports)
                if seen and not db_skipped and not db_failed:
                    output["postgresql"] = "success"
                else:
                    reason = ("saltato" if db_skipped else "fallito" if db_failed else "assente dai report")
                    print(f"Test di integrazione PostgreSQL {reason} nonostante il servizio attivo")
                    output["postgresql"] = "failure"
                    failed = True
        except (OSError, ET.ParseError) as exc:
            print(f"{name}: report non disponibile o non valido: {exc}")
            output[key] = "Non disponibile"
            output[key + "_failed"] = ""
            summary.append(f"| {name} | N/D | N/D | N/D |")
            failed = True
    output.setdefault("postgresql", "non eseguito")
    if "--summary" in sys.argv:
        table = "\n".join(["## Risultati test JUnit", "", "| Stack | Superati | Falliti/errori | Saltati |", "| --- | ---: | ---: | ---: |", *summary, "", "N/D: report assente, non valido o test non eseguiti. Consultare il job per gli errori di build/avvio."])
        for key in ("backend", "frontend", "ai_service"):
            if output.get(key + "_failed"):
                table += f"\n\nTest falliti {DISPLAY[key]}: {output[key + '_failed']}"
        if os.environ.get("GITHUB_STEP_SUMMARY"):
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a") as stream:
                stream.write(table + "\n")
        if os.environ.get("GITHUB_OUTPUT"):
            with open(os.environ["GITHUB_OUTPUT"], "a") as stream:
                for key, value in output.items():
                    # Una riga per output: nessun carattere di a capo nei valori.
                    stream.write(f"{key}={str(value).replace(chr(13), ' ').replace(chr(10), ' ')}\n")
    return int(failed)


if __name__ == "__main__":
    sys.exit(main())
