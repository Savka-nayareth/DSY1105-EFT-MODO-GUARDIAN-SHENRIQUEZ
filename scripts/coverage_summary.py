from pathlib import Path
import xml.etree.ElementTree as ET
import re
import html

root = Path("app/build/reports/coverage")
targets = ["EventsViewModel.kt", "AuthValidator"]

for target in targets:
    encontrado = False

    for archivo in root.rglob("*.xml"):
        try:
            report = ET.parse(archivo).getroot()
        except ET.ParseError:
            continue

        for node in report.iter():
            name = node.attrib.get("name", "")

            if name.split("/")[-1] == target:
                counter = node.find("counter[@type='LINE']")

                if counter is not None:
                    covered = int(counter.attrib["covered"])
                    missed = int(counter.attrib["missed"])
                    total = covered + missed
                    pct = 100 * covered / total if total else 0
                    print(f"{target}: {pct:.2f}% ({covered}/{total} líneas)")
                    encontrado = True

    if not encontrado:
        for archivo in root.rglob("index*.html"):
            contenido = archivo.read_text(errors="replace")

            for row in re.findall(r"<tr[^>]*>(.*?)</tr>", contenido, re.S):

                cols = [
                    html.unescape(re.sub(r"<[^>]+>", "", c)).strip()
                    for c in re.findall(r"<td[^>]*>(.*?)</td>", row, re.S)
                ]

                if len(cols) > 8 and cols[0] == target:
                    try:
                        missed = int(cols[7].replace(",", ""))
                        total = int(cols[8].replace(",", ""))
                        pct = 100 * (total - missed) / total
                        print(f"{target}: {pct:.2f}% de líneas")
                        encontrado = True
                    except (ValueError, ZeroDivisionError):
                        pass

    if not encontrado:
        print(f"{target}: consultar informe JaCoCo")
