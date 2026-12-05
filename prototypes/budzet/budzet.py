#!/usr/bin/env python3
"""Państwo RP, prototyp: budżet państwa z otwartych danych, wynik jako jeden plik HTML z wykresami.

Źródła (wszystkie publiczne, bez klucza):
  * wykonanie budżetu: dane.gov.pl, zbiór 163 (Ministerstwo Finansów), ZIP z arkuszami XLS/XLSX
  * projekt budżetu na kolejny rok: API Sejmu, druk „Rządowy projekt ustawy budżetowej”, plik DOCX

Wymaga tylko Pythona 3 (stdlib) i LibreOffice (`soffice`) do konwersji starych plików .xls.
Niczego nie zapisuje poza plikiem HTML (pobrane pliki trafiają do katalogu tymczasowego).

Użycie:
  python3 budzet.py                       # ostatni rok z wykonaniem i najnowszy projekt
  python3 budzet.py --lata 2023 2024 2025 # kilka lat do porównania
"""
import argparse
import html
import io
import json
import re
import shutil
import subprocess
import tempfile
import urllib.request
import xml.etree.ElementTree as ET
import zipfile
from pathlib import Path

UA = {"User-Agent": "panstwo-rp-prototyp/0.1"}
DATASET = "https://api.dane.gov.pl/1.4/datasets/163/resources?per_page=100"
# shortcut: tylko 10. kadencja Sejmu, przy porównaniach starszych projektów kadencja ma być parametrem
SEJM_PRINTS = "https://api.sejm.gov.pl/sejm/term10/prints"
XL = "{http://schemas.openxmlformats.org/spreadsheetml/2006/main}"


def get(url):
    with urllib.request.urlopen(urllib.request.Request(url, headers=UA), timeout=300) as r:
        return r.read()


# ---------- dane.gov.pl: wykonanie budżetu ----------

def sprawozdania():
    """rok -> URL do ZIP-a ze sprawozdaniem z wykonania budżetu."""
    out = {}
    for x in json.loads(get(DATASET))["data"]:
        a = x["attributes"]
        m = re.search(r"w (\d{4})", a["title"])
        if m:
            out[int(m[1])] = a.get("download_url") or a.get("file_url")
    return out


def rozpakuj(data, cel):
    """Rozpakowuje ZIP razem z ZIP-ami zagnieżdżonymi w środku (MF pakuje tomy osobno)."""
    with zipfile.ZipFile(io.BytesIO(data)) as z:
        z.extractall(cel)
    for p in [p for p in Path(cel).rglob("*") if p.suffix.lower() == ".zip"]:
        rozpakuj(p.read_bytes(), p.with_suffix(""))


def znajdz(katalog, *slowa):
    """Arkusz, którego nazwa zawiera wszystkie słowa (bez stron tytułowych). Tylko ASCII, bo ZIP-y MF mają różne kodowania nazw."""
    for p in sorted(Path(katalog).rglob("*")):
        n = p.name.upper()
        if p.suffix.lower() in (".xls", ".xlsx") and "TYTU" not in n and all(s in n for s in slowa):
            return p
    raise FileNotFoundError(f"brak arkusza z {slowa} w {katalog}")


def wiersze(sciezka):
    """Arkusz -> lista słowników {kolumna: wartość}. .xls konwertuje przez LibreOffice."""
    if sciezka.suffix.lower() == ".xls":
        if not shutil.which("soffice"):
            raise SystemExit("Do plików .xls potrzebny jest LibreOffice (soffice).")
        subprocess.run(["soffice", "--headless", "--convert-to", "xlsx", "--outdir", str(sciezka.parent), str(sciezka)],
                       check=True, capture_output=True)
        sciezka = sciezka.with_suffix(".xlsx")
    z = zipfile.ZipFile(sciezka)
    ss = []
    if "xl/sharedStrings.xml" in z.namelist():
        ss = ["".join(t.text or "" for t in si.iter(XL + "t"))
              for si in ET.fromstring(z.read("xl/sharedStrings.xml")).findall(XL + "si")]
    arkusz = sorted(n for n in z.namelist() if n.startswith("xl/worksheets/sheet"))[0]
    out = []
    for r in ET.fromstring(z.read(arkusz)).iter(XL + "row"):
        w = {}
        for c in r.findall(XL + "c"):
            col = re.match(r"[A-Z]+", c.get("r"))[0]
            v = c.find(XL + "v")
            if v is not None:
                w[col] = ss[int(v.text)] if c.get("t") == "s" else v.text
            elif c.find(XL + "is") is not None:
                w[col] = "".join(t.text or "" for t in c.iter(XL + "t"))
        out.append(w)
    return out


def liczba(s):
    try:
        return float(s)
    except (TypeError, ValueError):
        return None


def zestawienie_ogolne(rows):
    """Dochody, wydatki i deficyt: (plan wg ustawy, wykonanie) w tys. zł."""
    out = {}
    for w in rows:
        tekst = " ".join(" ".join(str(v) for v in w.values()).split()).upper()
        m = re.search(r"\d\.\s*(DOCHODY|WYDATKI|DEFICYT) BUDŻETU PAŃSTWA", tekst)
        nums = [x for x in map(liczba, w.values()) if x is not None]
        if m and len(nums) >= 2 and m[1] not in out:
            out[m[1]] = (nums[0], nums[1])
    return out


def wydatki_wg_dzialow(rows):
    """Lista (kod, nazwa, plan, wykonanie) w tys. zł oraz suma OGÓŁEM z arkusza.
    Układ MF: wiersz działu ma oznaczenie 'a' (plan wg ustawy), dwa wiersze niżej 'c' (wykonanie).
    Kwoty bierzemy z kolumny z nagłówkiem 'Razem' (jej litera zmienia się między latami)."""
    kol = next(k for w in rows for k, v in w.items() if str(v).strip() == "Razem")
    razem = lambda w: liczba(w.get(kol)) or 0.0

    dzialy, ogolem, biezacy = [], None, None
    for w in rows:
        znacznik = next((v for v in w.values() if v in ("a", "c")), None)
        if znacznik == "a":
            kod = w.get("A", "").strip()
            nazwa = " ".join(str(w.get("B") or w.get("C") or "").split())
            biezacy = [kod, nazwa, razem(w), None] if kod.isdigit() or nazwa == "OGÓŁEM" else None
        elif znacznik == "c" and biezacy:
            biezacy[3] = razem(w)
            if biezacy[1] == "OGÓŁEM":
                ogolem = biezacy[3]
            else:
                dzialy.append(tuple(biezacy))
            biezacy = None
    # samokontrola parsera: suma działów musi dać OGÓŁEM z arkusza
    suma = sum(d[3] for d in dzialy)
    assert ogolem and abs(suma - ogolem) / ogolem < 0.001, f"suma działów {suma} != OGÓŁEM {ogolem}"
    return dzialy


def dochody_wg_zrodel(rows):
    """Dochody wg źródeł (VAT, akcyza, CIT, PIT…): lista (numer, nazwa, plan, wykonanie) w tys. zł.
    Bierze wiersze typu '1.1. Podatek od towarów i usług' z planem i wykonaniem
    (MF dokleja pod tabelą drugi blok z samym planem, który tu odpada)."""
    out = []
    for w in rows:
        etyk = next((m for v in w.values() if (m := re.match(r"^\s*(\d\.(?:\d+\.)?)\s*(.+)", str(v)))), None)
        nums = [x for x in map(liczba, w.values()) if x is not None]
        if etyk and len(nums) >= 2 and etyk[1] not in {o[0] for o in out}:
            out.append((etyk[1], " ".join(etyk[2].split()), nums[-2], nums[-1]))
    # samokontrola: składniki „1.x.” sumują się do „1.” (dochody podatkowe)
    pod = next(o for o in out if o[0] == "1.")
    suma = sum(o[3] for o in out if re.match(r"1\.\d", o[0]))
    assert abs(suma - pod[3]) / pod[3] < 0.001, f"podatki: suma {suma} != {pod[3]}"
    return out


def rok_wykonania(rok, url, tmp):
    kat = Path(tmp) / str(rok)
    print(f"  {rok}: pobieram sprawozdanie MF…")
    rozpakuj(get(url), kat)
    return {
        "ogolne": zestawienie_ogolne(wiersze(znajdz(kat, "ZESTAWIENIE OG"))),
        "dzialy": wydatki_wg_dzialow(wiersze(znajdz(kat, "WYDATKI", "DZIA"))),
        "dochody": dochody_wg_zrodel(wiersze(znajdz(kat, "DOCHODY", "OG"))),
    }


# ---------- API Sejmu: projekt ustawy budżetowej ----------

def kwota(wzor, tekst):
    m = re.search(wzor + r"\s*([\d\s ]+?)\s*tys", tekst, re.S)
    return float(re.sub(r"\D", "", m[1])) if m else None


def projekt_budzetu():
    druki = [p for p in json.loads(get(SEJM_PRINTS))
             if p["title"].startswith("Rządowy projekt ustawy budżetowej na rok")]
    p = max(druki, key=lambda p: p["title"])
    rok = int(re.search(r"(\d{4})", p["title"])[1])
    plik = next(a for a in p["attachments"] if a.endswith("-ustawa.docx"))
    print(f"  projekt na {rok}: druk nr {p['number']}")
    xml = zipfile.ZipFile(io.BytesIO(get(f"{SEJM_PRINTS}/{p['number']}/{plik}"))).read("word/document.xml").decode()
    tekst = re.sub(r"<[^>]+>", "", re.sub(r"</w:p>", "\n", xml))
    return {
        "rok": rok, "druk": p["number"],
        "url": f"https://www.sejm.gov.pl/Sejm10.nsf/druk.xsp?nr={p['number']}",
        "DOCHODY": kwota(r"dochodów budżetu państwa w wysokości", tekst),
        "WYDATKI": kwota(r"wydatków budżetu państwa w wysokości", tekst),
        "DEFICYT": kwota(r"Deficyt budżetu państwa.*?kwotę nie większą niż", tekst),
    }


# ---------- HTML ----------

def mld(tys):
    return f"{tys / 1e6:,.1f}".replace(",", " ").replace(".", ",")


def wykres_pozycji(pozycje, opis, top=15):
    """Poziome słupki plan vs wykonanie dla listy (kod, nazwa, plan, wykonanie) + tabela pod spodem."""
    dz = sorted(pozycje, key=lambda d: -d[3])
    reszta = dz[top:]
    dz = dz[:top] + ([("", f"Pozostałe ({len(reszta)})", sum(d[2] for d in reszta), sum(d[3] for d in reszta))] if reszta else [])
    lab, szer, h = 300, 520, 26
    mx = max(max(d[2], d[3]) for d in dz)
    svg = [f'<svg viewBox="0 0 {lab + szer + 90} {len(dz) * h + 10}" role="img" aria-label="{html.escape(opis)}">']
    for i, (kod, nazwa, plan, wyk) in enumerate(dz):
        y = i * h + 4
        svg.append(f'<text x="{lab - 8}" y="{y + 13}" text-anchor="end" class="lbl">{html.escape(nazwa if len(nazwa) <= 42 else nazwa[:41] + "…")}</text>')
        for j, (v, cls, opis) in enumerate(((plan, "plan", "plan wg ustawy"), (wyk, "wyk", "wykonanie"))):
            w = max(v / mx * szer, 1)
            svg.append(f'<rect x="{lab}" y="{y + j * 10}" width="{w:.1f}" height="8" rx="2" class="{cls}">'
                       f'<title>{html.escape(nazwa)}: {opis} {mld(v)} mld zł</title></rect>')
        svg.append(f'<text x="{lab + wyk / mx * szer + 6:.1f}" y="{y + 17}" class="val">{mld(wyk)}</text>')
    svg.append("</svg>")
    tabela = "".join(f"<tr><td>{k}</td><td>{html.escape(n)}</td><td>{mld(p)}</td><td>{mld(w)}</td><td>{w / p * 100 if p else 0:.0f}%</td></tr>"
                     for k, n, p, w in sorted(pozycje, key=lambda d: -d[3]))
    return ("".join(svg) +
            f'<details><summary>Tabela: {html.escape(opis)}</summary><table><tr><th>Kod</th><th>Nazwa</th>'
            f'<th>Plan [mld zł]</th><th>Wykonanie [mld zł]</th><th>%</th></tr>{tabela}</table></details>')


def wykres_lat(lata, projekt):
    """Wydatki budżetu państwa rok po roku; projekt oznaczony kreskowaniem i podpisem."""
    pkt = [(r, d["ogolne"]["WYDATKI"][1], False) for r, d in sorted(lata.items())]
    if projekt and projekt["WYDATKI"]:
        pkt.append((projekt["rok"], projekt["WYDATKI"], True))
    if len(pkt) < 2:
        return ""
    mx, H, bw, gap = max(v for _, v, _ in pkt), 200, 48, 24
    svg = [f'<svg viewBox="0 0 {len(pkt) * (bw + gap) + 20} {H + 50}" role="img" aria-label="Wydatki budżetu państwa w latach">']
    for i, (r, v, proj) in enumerate(pkt):
        x, h = 10 + i * (bw + gap), v / mx * H
        svg.append(f'<rect x="{x}" y="{H - h + 20}" width="{bw}" height="{h:.1f}" rx="4" class="wyk{" proj" if proj else ""}">'
                   f'<title>{r}: {mld(v)} mld zł {"(projekt)" if proj else "(wykonanie)"}</title></rect>')
        svg.append(f'<text x="{x + bw / 2}" y="{H - h + 14:.1f}" text-anchor="middle" class="val">{mld(v)}</text>')
        svg.append(f'<text x="{x + bw / 2}" y="{H + 36}" text-anchor="middle" class="lbl">{r}{" P" if proj else ""}</text>')
    svg.append("</svg>")
    return "<h2>Wydatki budżetu państwa w latach [mld zł]</h2><p class=note>P = projekt ustawy budżetowej (plan), pozostałe = wykonanie.</p>" + "".join(svg)


PODATKI = {"VAT": "towarów i usług", "Akcyza": "akcyzowy", "CIT": "osób prawnych", "PIT": "osób fizycznych"}


def tabela_podatkow(lata):
    """Główne podatki rok po roku: tu widać skutki ustaw podatkowych (np. Polski Ład 2022, reforma JST 2025)."""
    if len(lata) < 2:
        return ""
    wiersze_ = []
    for r, d in sorted(lata.items()):
        kom = [next((mld(w) for k, n, p, w in d["dochody"] if k.startswith("1.") and klucz in n), "–") for klucz in PODATKI.values()]
        razem = next(w for k, n, p, w in d["dochody"] if k == "1.")
        wiersze_.append(f"<tr><td>{r}</td>" + "".join(f"<td>{c}</td>" for c in kom) + f"<td>{mld(razem)}</td></tr>")
    return (f'<details><summary>Główne podatki rok po roku (wykonanie)</summary><table><tr><th>Rok</th>'
            + "".join(f"<th>{p}</th>" for p in PODATKI) + "<th>Podatkowe razem</th></tr>" + "".join(wiersze_) + "</table>"
            + '<p class=note>„–” = w tym roku MF nie podał pozycji osobno (np. 2015: VAT i akcyza łącznie jako podatki pośrednie).</p></details>')


def strona(lata, projekt):
    ost = max(lata)
    legenda = ('<p class="legend"><span><i style="background:var(--s2)"></i>plan wg ustawy budżetowej</span>'
               '<span><i style="background:var(--s1)"></i>wykonanie</span></p>')
    kafle = "".join(f'<div class=tile><div class=k>{n.capitalize()} {ost}</div><div class=v>{mld(lata[ost]["ogolne"][n][1])} mld zł</div>'
                    f'<div class=note>plan: {mld(lata[ost]["ogolne"][n][0])}</div></div>' for n in ("DOCHODY", "WYDATKI", "DEFICYT"))
    if projekt:
        kafle += "".join(f'<div class="tile proj-t"><div class=k>{n.capitalize()} {projekt["rok"]} (projekt)</div>'
                         f'<div class=v>{mld(projekt[n])} mld zł</div></div>' for n in ("DOCHODY", "WYDATKI", "DEFICYT") if projekt[n])
    zrodla = (f'Wykonanie: Ministerstwo Finansów przez <a href="https://dane.gov.pl/pl/dataset/163">dane.gov.pl, zbiór 163</a>. '
              + (f'Projekt: <a href="{projekt["url"]}">druk sejmowy nr {projekt["druk"]}</a>.' if projekt else ""))
    return f"""<!DOCTYPE html><html lang="pl"><head><meta charset="utf-8"><title>Budżet państwa {ost}</title>
<meta name="viewport" content="width=device-width,initial-scale=1"><style>
:root{{--bg:#fff;--fg:#191919;--fg2:#666;--s1:#257de0;--s2:#f47230;--grid:#e5e5e5}}
@media (prefers-color-scheme:dark){{:root{{--bg:#191919;--fg:#efefef;--fg2:#9c9c9c;--s1:#338ced;--s2:#e76624;--grid:#383838}}}}
body{{font:15px/1.5 system-ui,sans-serif;background:var(--bg);color:var(--fg);max-width:980px;margin:2rem auto;padding:0 1rem}}
h1{{font-size:1.6rem}} h2{{font-size:1.15rem;margin-top:2.5rem}} a{{color:var(--s1)}}
.tiles{{display:grid;grid-template-columns:repeat(auto-fit,minmax(170px,1fr));gap:.75rem}}
.tile{{border:1px solid var(--grid);border-radius:8px;padding:.75rem}} .proj-t{{border-style:dashed}}
.k{{color:var(--fg2);font-size:.85rem}} .v{{font-size:1.35rem;font-weight:600}} .note{{color:var(--fg2);font-size:.85rem}}
svg{{width:100%;height:auto}} .lbl{{fill:var(--fg);font-size:12px}} .val{{fill:var(--fg2);font-size:11px}}
rect.plan{{fill:var(--s2)}} rect.wyk{{fill:var(--s1)}} rect.proj{{fill:var(--s1);fill-opacity:.45;stroke:var(--s1);stroke-dasharray:4 3}}
rect:hover{{opacity:.75}} .legend span{{display:inline-flex;align-items:center;gap:.35rem;margin-right:1rem}}
.legend i{{width:12px;height:12px;border-radius:2px;display:inline-block}}
table{{border-collapse:collapse;width:100%;font-size:.85rem}} td,th{{border-bottom:1px solid var(--grid);padding:.25rem .4rem;text-align:right}}
td:nth-child(2),th:nth-child(2){{text-align:left}} summary{{cursor:pointer;margin:.75rem 0}}
</style></head><body>
<h1>Budżet państwa</h1>
<p class=note>Kwoty w mld zł. Najedź na słupek, aby zobaczyć dokładną wartość. {zrodla}</p>
<div class=tiles>{kafle}</div>
{wykres_lat(lata, projekt)}
<h2>Dochody {ost} według źródeł [mld zł]</h2>
<p class=note>To dochody <b>budżetu państwa</b>. Część PIT i CIT trafia do samorządów i nie ma jej tutaj (od 2025 znacznie większa część PIT).</p>
{legenda}
{wykres_pozycji([d for d in lata[ost]["dochody"] if re.fullmatch(r"1\.\d+\.|[23]\.", d[0])], f"Dochody {ost} według źródeł")}
{tabela_podatkow(lata)}
<h2>Wydatki {ost} według działów [mld zł]</h2>
{legenda}
{wykres_pozycji(lata[ost]["dzialy"], f"Wydatki {ost} według działów")}
</body></html>"""


def main():
    ap = argparse.ArgumentParser(description="Budżet państwa z otwartych danych, wynik w HTML.")
    ap.add_argument("--lata", type=int, nargs="*", help="lata wykonania (domyślnie: ostatni dostępny)")
    ap.add_argument("--bez-projektu", action="store_true", help="nie pobieraj projektu z Sejmu")
    ap.add_argument("--out", default="budzet.html")
    a = ap.parse_args()

    dostepne = sprawozdania()
    print(f"Dostępne lata wykonania: {sorted(dostepne)}")
    lata = a.lata or [max(dostepne)]
    with tempfile.TemporaryDirectory() as tmp:
        dane = {r: rok_wykonania(r, dostepne[r], tmp) for r in lata}
    projekt = None if a.bez_projektu else projekt_budzetu()
    Path(a.out).write_text(strona(dane, projekt), encoding="utf-8")
    print(f"Gotowe: {Path(a.out).resolve()}")


if __name__ == "__main__":
    main()
