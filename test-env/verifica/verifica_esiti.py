"""Verifica di completezza degli esiti del collaudo (issue #49, TP §5.4).

Uso: python3 test-env/verifica/verifica_esiti.py <cartella collaudo-esiti/<data-ora>>

Controlla, per ogni browser, che i report JUnit attesi esistano e che:
- nell'esecuzione con il Modulo AI reale siano presenti le 5 suite di sistema con
  47 test (44 test case della TCS e 3 misure PR_P1), nessun fallimento o errore e
  un solo test saltato, TC_GM_1.6, che si esegue con il server simulato;
- nella procedura MA2 sia eseguito e superato il solo TC_GM_1.6, senza salti;
- i 44 identificativi TC_* attesi risultino superati almeno una volta per browser;
- le tre misure PR_P1 (PR_P1_TC_GM_1_9/10/11) siano eseguite e superate e il file
  evidenze/<browser>/PR_P1.csv contenga 5 misure per ciascun frame, tutte entro 10 s
  (RNF_P_1, TCS §2.6).
Stampa le discrepanze e termina con codice 1 se ce ne sono.
Usa solo la libreria standard.
"""

import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

BROWSER = ("chrome", "firefox")
SUITE_REALE = {
    "AvvioPropostaSystemTest": 14,
    "ConsultazioneConvivenzeSystemTest": 8,
    "RegistrazioneAlloggioSystemTest": 7,
    "RichiestaAbitativaSystemTest": 8,
    "RispostaPropostaSystemTest": 10,
}
TEST_CASE_ATTESI = (
    [f"TC_GR_1_{n}" for n in range(1, 9)]
    + [f"TC_GA_1_{n}" for n in range(1, 8)]
    + [f"TC_GM_1_{n}" for n in range(1, 12)]
    + [f"TC_GM_2_{n}" for n in range(1, 11)]
    + [f"TC_GC_1_{n}" for n in range(1, 9)]
)
SALTATO_ATTESO = "TC_GM_1_6"
MISURE_PR_P1 = ("TC_GM_1.9", "TC_GM_1.10", "TC_GM_1.11")
RIPETIZIONI_PR_P1 = 5
LIMITE_MILLISECONDI = 10_000


def leggi(cartella):
    """Restituisce {suite: [(nome, esito)]} dai report TEST-*.xml di una cartella."""
    esiti = {}
    for file in sorted(cartella.glob("TEST-*.xml")):
        radice = ET.parse(file).getroot()
        suite = radice.get("name", "").rsplit(".", 1)[-1]
        casi = []
        for caso in radice.iter("testcase"):
            if caso.find("skipped") is not None:
                esito = "saltato"
            elif caso.find("failure") is not None or caso.find("error") is not None:
                esito = "fallito"
            else:
                esito = "superato"
            casi.append((caso.get("name", ""), esito))
        esiti[suite] = casi
    return esiti


def identificativo(nome):
    corrispondenza = re.match(r"(TC_G[RAMC]_\d_\d+)_", nome)
    return corrispondenza.group(1) if corrispondenza else None


def verifica_pr_p1(radice, browser, esiti_reale):
    """Verifica i tre test PR_P1 e le misure registrate in PR_P1.csv per un browser."""
    problemi = []
    eseguiti = {nome: esito for casi in esiti_reale.values() for nome, esito in casi}
    for frame in MISURE_PR_P1:
        prefisso = "PR_P1_" + frame.replace(".", "_") + "_"
        trovati = [esito for nome, esito in eseguiti.items() if nome.startswith(prefisso)]
        if trovati != ["superato"]:
            problemi.append(f"{browser}/reale: misura PR_P1 di {frame} non eseguita o non superata ({trovati})")
    file_csv = radice / "evidenze" / browser / "PR_P1.csv"
    if not file_csv.is_file():
        problemi.append(f"{browser}: evidenza {file_csv.name} assente")
        return problemi
    misure = {frame: [] for frame in MISURE_PR_P1}
    righe = file_csv.read_text(encoding="utf-8").splitlines()[1:]
    for riga in righe:
        campi = riga.split(";")
        if len(campi) != 5 or campi[1] != browser:
            problemi.append(f"{browser}: riga di PR_P1.csv non valida: {riga}")
            continue
        test_case, _, ripetizione, millisecondi, entro = campi
        if test_case in misure:
            misure[test_case].append((int(ripetizione), int(millisecondi), entro))
    for frame, valori in misure.items():
        if sorted(r for r, _, _ in valori) != list(range(1, RIPETIZIONI_PR_P1 + 1)):
            problemi.append(f"{browser}: PR_P1 di {frame} con ripetizioni {sorted(r for r, _, _ in valori)}, "
                            f"attese 1–{RIPETIZIONI_PR_P1}")
        for ripetizione, millisecondi, entro in valori:
            if millisecondi > LIMITE_MILLISECONDI or entro != "true":
                problemi.append(f"{browser}: PR_P1 di {frame}, ripetizione {ripetizione}: "
                                f"{millisecondi} ms oltre il limite di 10 s")
    return problemi


def verifica(radice):
    problemi = []
    for browser in BROWSER:
        reale = radice / f"report-{browser}-reale"
        ma2 = radice / f"report-{browser}-ma2"
        superati = set()
        if not reale.is_dir():
            problemi.append(f"{browser}: report dell'esecuzione con il Modulo AI reale assente")
        else:
            esiti = leggi(reale)
            for suite, attesi in SUITE_REALE.items():
                casi = esiti.get(suite)
                if casi is None:
                    problemi.append(f"{browser}/reale: suite {suite} assente")
                    continue
                if len(casi) != attesi:
                    problemi.append(f"{browser}/reale: {suite} con {len(casi)} test invece di {attesi}")
                for nome, esito in casi:
                    tc = identificativo(nome)
                    if esito == "fallito":
                        problemi.append(f"{browser}/reale: {nome} fallito")
                    elif esito == "saltato" and tc != SALTATO_ATTESO:
                        problemi.append(f"{browser}/reale: {nome} saltato senza motivo previsto")
                    elif esito == "superato" and tc:
                        superati.add(tc)
            problemi.extend(verifica_pr_p1(radice, browser, esiti))
            saltati = [n for casi in esiti.values() for n, e in casi if e == "saltato"]
            if [identificativo(n) for n in saltati] != [SALTATO_ATTESO]:
                problemi.append(f"{browser}/reale: saltati {saltati}, atteso solo {SALTATO_ATTESO}")
        if not ma2.is_dir():
            problemi.append(f"{browser}: report della procedura MA2 assente")
        else:
            casi = [c for lista in leggi(ma2).values() for c in lista]
            if [(identificativo(n), e) for n, e in casi] != [(SALTATO_ATTESO, "superato")]:
                problemi.append(f"{browser}/ma2: esiti {casi}, atteso solo {SALTATO_ATTESO} superato")
            else:
                superati.add(SALTATO_ATTESO)
        mancanti = [tc for tc in TEST_CASE_ATTESI if tc not in superati]
        if mancanti:
            problemi.append(f"{browser}: test case non superati o non eseguiti: {', '.join(mancanti)}")
        else:
            print(f"{browser}: 44/44 test case superati")
        if not any(p.startswith(browser) and "PR_P1" in p for p in problemi) and reale.is_dir():
            print(f"{browser}: 3 misure PR_P1 superate, {len(MISURE_PR_P1) * RIPETIZIONI_PR_P1} tempi entro 10 s")
    return problemi


if __name__ == "__main__":
    if len(sys.argv) != 2:
        sys.exit("Uso: verifica_esiti.py <cartella degli esiti>")
    trovati = verifica(Path(sys.argv[1]))
    for problema in trovati:
        print("DISCREPANZA: " + problema)
    sys.exit(1 if trovati else 0)
