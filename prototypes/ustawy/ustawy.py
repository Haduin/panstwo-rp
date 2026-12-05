#!/usr/bin/env python3
"""Państwo RP, MVP: rekordy ustaw (projekty i ustawy podpisane) z wpływem na prawo i budżet.

Na każdą ustawę składa jeden rekord z publicznych API (bez klucza):
  * proces legislacyjny i status (projekt → uchwalona → Senat → Prezydent → podpisana/weto): API Sejmu /processes
  * wpływ na prawo: dla opublikowanej ustawy ELI „Akty zmienione” (z datą wejścia w życie),
    a dla projektu akty przywołane w jego tekście (Dz. U. … poz. …). Dla każdego zmienianego
    aktu podaje też liczbę aktów wykonawczych i orzeczeń TK, czyli jak szeroko zmiana się rozchodzi.
  * wpływ na budżet: tabela z OSR (pkt 6 „Wpływ na sektor finansów publicznych”) z PDF projektu rządowego

Wymaga Pythona 3 (stdlib) i `pdftotext` (poppler-utils) do OSR.

Użycie:
  python3 ustawy.py                 # 20 ostatnio zmienianych projektów ustaw
  python3 ustawy.py --limit 50
  python3 ustawy.py --limit 0 --nr 3136 3245  # tylko konkretne druki (z --limit N: dodatkowo do N ostatnich)
Wynik: ustawy.json (rekordy) i ustawy.html (widok).
"""
import argparse
import html
import io
import json
import re
import shutil
import subprocess
import tempfile
import urllib.error
import urllib.request
import zipfile
from pathlib import Path

UA = {"User-Agent": "panstwo-rp-prototyp/0.1"}
API = "https://api.sejm.gov.pl"


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=180) as r:
        return r.read()


def get_json(url):
    return json.loads(get(url))


# ---------- process & status ----------

# shortcut: status inferred from Polish stage names; verify against more processes (veto, TK referral) before relying on it
STATUS_RULES = [
    (r"zawetowa|odmówił podpisania", "weto"),
    (r"podpisał", "podpisana"),
    (r"Trybunał", "skierowana do TK"),
    (r"przekazano Prezydentowi", "u Prezydenta"),
    (r"Senat", "w Senacie"),
]


def flatten(stages):
    for s in stages:
        yield s
        yield from flatten(s.get("children", []))


def status_of(proc):
    stages = list(flatten(proc.get("stages", [])))
    for s in reversed(stages):
        name = s.get("stageName", "")
        for pattern, status in STATUS_RULES:
            if re.search(pattern, name):
                return status
        if s.get("decision") == "uchwalono":
            return "uchwalona przez Sejm"
    if proc.get("closureDate") and not proc.get("passed"):
        return "zakończona bez uchwalenia"
    return "w Sejmie"


def key_dates(proc):
    out = {}
    for s in flatten(proc.get("stages", [])):
        name, date = s.get("stageName", ""), s.get("date")
        if s.get("stageType") == "Start":
            out["wplynal"] = date
        elif s.get("decision") == "uchwalono":
            out["uchwalona"] = date
        elif "podpisał" in name:
            out["podpisana"] = date
    return out


# ---------- legal impact ----------

def act_summary(eli):
    """Title and reach of an amended act: executive acts and TK rulings attached to it.
    A consolidated-text announcement (obwieszczenie) is resolved to the base act it consolidates."""
    try:
        a = get_json(f"{API}/eli/acts/{eli}")
        refs = a.get("references") or {}
        base = refs.get("Tekst jednolity dla aktu")
        if base:
            a = get_json(f"{API}/eli/acts/{base[0]['id']}")
            eli, refs = base[0]["id"], a.get("references") or {}
    except urllib.error.HTTPError:
        return {"eli": eli, "tytul": None}
    return {
        "eli": eli,
        "tytul": a.get("title"),
        "status": a.get("status"),
        "akty_wykonawcze": len(refs.get("Akty wykonawcze", [])),
        "orzeczenia_tk": len(refs.get("Orzeczenie TK", [])),
        "url": f"https://isap.sejm.gov.pl/isap.nsf/DocDetails.xsp?id={a.get('address', '')}",
    }


def amended_from_eli(eli):
    """Published law: (act info, amended acts with entry-into-force date)."""
    a = get_json(f"{API}/eli/acts/{eli}")
    changed = (a.get("references") or {}).get("Akty zmienione", [])
    return ({"eli": eli, "tytul": a.get("title"), "dz_u": a.get("displayAddress"),
             "ogloszona": a.get("promulgation"), "status": a.get("status")},
            [dict(act_summary(c["id"]), wchodzi_w_zycie=c.get("date")) for c in changed])


def amended_from_text(print_nr, attachments):
    """Draft: acts cited in the bill text as '(Dz. U. z RRRR r. poz. NNN'.
    shortcut: these are consolidated-text addresses and may include acts only referenced, not amended;
    switch to ELI once the law is published."""
    doc = next((f for f in attachments if f.endswith("-ustawa.docx")), None)
    if not doc:
        return []
    xml = zipfile.ZipFile(io.BytesIO(get(f"{API}/sejm/term10/prints/{print_nr}/{doc}"))).read("word/document.xml").decode()
    text = re.sub(r"<[^>]+>", "", xml)
    cited = dict.fromkeys(f"DU/{y}/{p}" for y, p in re.findall(r"Dz\.\s*U\.\s*z\s*(\d{4})\s*r\.\s*poz\.\s*(\d+)", text))
    acts = [act_summary(e) for e in list(cited)[:15]]
    return list({a["eli"]: a for a in acts}.values())  # two citations may resolve to the same base act


# ---------- budget impact (OSR) ----------

OSR_ROWS = ("Dochody ogółem", "Wydatki ogółem", "Saldo ogółem")


def osr_from_pdf(print_nr):
    """OSR pkt 6 from the bill PDF: years and per-row values [mln zł]; raw block kept for AI context."""
    if not shutil.which("pdftotext"):
        return None
    try:
        pdf = get(f"{API}/sejm/term10/prints/{print_nr}/{print_nr}.pdf")
    except urllib.error.HTTPError:
        return None
    with tempfile.NamedTemporaryFile(suffix=".pdf") as f:
        f.write(pdf)
        f.flush()
        text = subprocess.run(["pdftotext", "-layout", f.name, "-"], capture_output=True, text=True).stdout
    m = re.search(r"Wpływ na sektor finansów publicznych(.*?)(?:\n\s*7\.\s|Źródła finansowania)", text, re.S)
    if not m:
        return None
    block = m[1]
    years = re.search(r"((?:20\d\d\s+){2,}20\d\d)", block)
    rows = {}
    for label in OSR_ROWS:
        r = re.search(label + r"[ \t]+([-–\d ,.\t]+)", block)
        if r:
            vals = [float(v.replace(",", ".").replace("–", "-")) for v in re.findall(r"-?–?\d+(?:[.,]\d+)?", r[1])]
            if vals:
                rows[label] = vals
    return {
        "lata": years[1].split() if years else [],
        "wiersze": rows,  # last value = „Łącznie” when the table has it
        "surowy_tekst": re.sub(r"\n{3,}", "\n\n", block.strip())[:6000],
    }


# ---------- record ----------

def build_record(proc_brief, prints_by_nr):
    nr = proc_brief["number"]
    proc = get_json(f"{API}/sejm/term10/processes/{nr}")
    pr = prints_by_nr.get(nr, {})
    rec = {
        "nr": nr,
        "tytul": proc.get("title"),
        "opis": proc.get("description"),
        "wnioskodawca": proc.get("title", "").split(" projekt")[0],
        "status": status_of(proc),
        "daty": key_dates(proc),
        "pilny": proc.get("urgencyStatus") not in (None, "NORMAL"),
        "url": f"https://www.sejm.gov.pl/Sejm10.nsf/PrzebiegProc.xsp?nr={nr}",
        "akt": None,
        "zmieniane_akty": [],
        "osr": None,
        "analiza": None,  # wypełni krok AI (do zrobienia)
    }
    if proc.get("ELI"):
        rec["akt"], rec["zmieniane_akty"] = amended_from_eli(proc["ELI"])
        rec["zrodlo_wplywu"] = "ELI (ustawa opublikowana)"
    else:
        rec["zmieniane_akty"] = amended_from_text(nr, pr.get("attachments", []))
        rec["zrodlo_wplywu"] = "tekst projektu (przywołane Dz. U.)"
    if rec["wnioskodawca"] == "Rządowy":
        rec["osr"] = osr_from_pdf(nr)
    return rec


# ---------- HTML view ----------

def fmt_mln(v):
    return f"{v:,.0f}".replace(",", " ") + " mln zł"


def osr_html(osr):
    if not osr:
        return "<p class=muted>Brak tabeli OSR (projekt nierządowy albo OSR bez skutków liczbowych).</p>"
    head = "".join(f"<th>{y}</th>" for y in osr["lata"]) + ("<th>Łącznie</th>" if osr["lata"] else "")
    body = "".join(f"<tr><td>{k}</td>" + "".join(f"<td>{v:g}</td>" for v in vals) + "</tr>" for k, vals in osr["wiersze"].items())
    totals = " · ".join(f"{k.split()[0]}: <b>{fmt_mln(v[-1])}</b>" for k, v in osr["wiersze"].items())
    return (f"<p>Skutki wg OSR (łącznie, 10 lat): {totals or '—'}</p>"
            f"<details><summary>Tabela OSR [mln zł]</summary><table><tr><th></th>{head}</tr>{body}</table>"
            f"<pre>{html.escape(osr['surowy_tekst'])}</pre></details>")


def acts_html(acts):
    if not acts:
        return "<p class=muted>Nie wykryto zmienianych aktów.</p>"
    li = "".join(
        f"<li><a href='{a.get('url', '#')}'>{html.escape(a.get('tytul') or a['eli'])}</a>"
        + (f" <span class=muted>· wchodzi w życie {a['wchodzi_w_zycie']}</span>" if a.get("wchodzi_w_zycie") else "")
        + (f" <span class=muted>· {a['akty_wykonawcze']} aktów wykonawczych, {a['orzeczenia_tk']} orz. TK</span>" if a.get("tytul") else "")
        + "</li>" for a in acts)
    return f"<ul>{li}</ul>"


def card(r):
    d = r["daty"]
    dates = " · ".join(f"{k}: {v}" for k, v in d.items() if v)
    akt = f"<p>Opublikowano: <b>{r['akt']['dz_u']}</b> ({r['akt']['ogloszona']})</p>" if r.get("akt") else ""
    return f"""<article data-status="{html.escape(r['status'])}">
<header><span class="badge s-{re.sub(r'\W+', '-', r['status'])}">{r['status']}</span> <a href="{r['url']}">druk {r['nr']}</a> <span class=muted>{r['wnioskodawca']} · {dates}</span></header>
<h3>{html.escape(r['tytul'] or '')}</h3>
<p>{html.escape(r['opis'] or '')}</p>{akt}
<h4>Na co wpływa (prawo) <span class=muted>· źródło: {r['zrodlo_wplywu']}</span></h4>{acts_html(r['zmieniane_akty'])}
<h4>Wpływ na budżet</h4>{osr_html(r['osr'])}
<h4>Analiza AI</h4><p class=muted>Jeszcze nie wygenerowana.</p>
</article>"""


def page(records):
    statuses = sorted({r["status"] for r in records})
    buttons = "".join(f'<button data-f="{s}">{s} ({sum(r["status"] == s for r in records)})</button>' for s in statuses)
    return f"""<!DOCTYPE html><html lang="pl"><head><meta charset="utf-8"><title>Ustawy – Państwo RP</title>
<meta name="viewport" content="width=device-width,initial-scale=1"><style>
:root{{--bg:#fff;--fg:#191919;--fg2:#666;--line:#e5e5e5;--acc:#257de0}}
@media (prefers-color-scheme:dark){{:root{{--bg:#191919;--fg:#efefef;--fg2:#9c9c9c;--line:#383838;--acc:#338ced}}}}
body{{font:15px/1.5 system-ui,sans-serif;background:var(--bg);color:var(--fg);max-width:980px;margin:2rem auto;padding:0 1rem}}
a{{color:var(--acc)}} .muted{{color:var(--fg2);font-size:.85rem}} h3{{margin:.4rem 0}} h4{{margin:1rem 0 .3rem;font-size:.95rem}}
article{{border:1px solid var(--line);border-radius:8px;padding:1rem;margin:1rem 0}}
.badge{{display:inline-block;padding:.05rem .5rem;border-radius:999px;border:1px solid var(--fg2);font-size:.8rem}}
.s-podpisana{{border-color:#0aac23}} .s-weto,.s-zakończona-bez-uchwalenia{{border-color:#dc3c3d}}
button{{font:inherit;margin:0 .3rem .3rem 0;padding:.2rem .6rem;border:1px solid var(--line);border-radius:6px;background:none;color:var(--fg);cursor:pointer}}
button.on{{border-color:var(--acc);color:var(--acc)}} table{{border-collapse:collapse;font-size:.8rem}} td,th{{border-bottom:1px solid var(--line);padding:.15rem .4rem;text-align:right}}
td:first-child{{text-align:left}} pre{{white-space:pre-wrap;font-size:.75rem;color:var(--fg2)}} ul{{padding-left:1.2rem}}
</style></head><body>
<h1>Ustawy: projekty i podpisane</h1>
<p class=muted>Dane: API Sejmu (proces, druki, OSR) i ELI (zmieniane akty). Kwoty OSR to prognoza rządu z projektu, nie wykonanie.</p>
<div><button data-f="" class=on>wszystkie ({len(records)})</button>{buttons}</div>
{''.join(card(r) for r in records)}
<script>
document.querySelectorAll('button[data-f]').forEach(b=>b.onclick=()=>{{
  document.querySelectorAll('button').forEach(x=>x.classList.toggle('on',x===b));
  document.querySelectorAll('article').forEach(a=>a.hidden=!!b.dataset.f&&a.dataset.status!==b.dataset.f);
}});
</script></body></html>"""


def main():
    ap = argparse.ArgumentParser(description="Rekordy ustaw z wpływem na prawo i budżet.")
    ap.add_argument("--limit", type=int, default=20, help="ile ostatnio zmienianych projektów ustaw")
    ap.add_argument("--nr", nargs="*", help="konkretne numery druków/procesów")
    ap.add_argument("--out", default="ustawy")
    a = ap.parse_args()

    procs = get_json(f"{API}/sejm/term10/processes?documentType=projekt%20ustawy&limit=5000")
    latest = sorted(procs, key=lambda p: p["changeDate"], reverse=True)[:a.limit]
    procs = latest + [p for p in procs if p["number"] in (a.nr or []) and p not in latest]
    prints_by_nr = {p["number"]: p for p in get_json(f"{API}/sejm/term10/prints")}
    records = []
    for p in procs:
        print(f"  druk {p['number']}: {p['title'][:70]}")
        try:
            records.append(build_record(p, prints_by_nr))
        except Exception as e:  # one broken process must not stop the batch
            print(f"    pominięto: {type(e).__name__}: {e}")
    Path(a.out + ".json").write_text(json.dumps(records, ensure_ascii=False, indent=1), encoding="utf-8")
    Path(a.out + ".html").write_text(page(records), encoding="utf-8")
    print(f"Gotowe: {len(records)} rekordów → {Path(a.out).resolve()}.json / .html")


if __name__ == "__main__":
    main()
