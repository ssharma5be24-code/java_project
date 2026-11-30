#!/usr/bin/env python3
"""
Builds docs/report/ParkSmart_Report.md from report-template.md by inserting REAL code
excerpts ({{S:path:start:end:lang}} = lines start..end of path), then converts it to
ParkSmart_Report.docx with pandoc (if installed).

Run from the project root:  python3 docs/report/build_report.py
"""
import re
import shutil
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
REPORT = ROOT / "docs" / "report"


def snippet(m):
    path, start, end, lang = m.group(1), int(m.group(2)), int(m.group(3)), m.group(4)
    lines = (ROOT / path).read_text(encoding="utf-8").splitlines()[start - 1:end]
    indent = min((len(l) - len(l.lstrip()) for l in lines if l.strip()), default=0)
    body = "\n".join(l[indent:] for l in lines)
    return f"```{lang}\n{body}\n```"


text = (REPORT / "report-template.md").read_text(encoding="utf-8")
text = re.sub(r"\{\{S:([^:]+):(\d+):(\d+):(\w+)\}\}", snippet, text)
out = REPORT / "ParkSmart_Report.md"
# Markdown viewers / browsers: CSS page break. Word: a real page break (raw OpenXML).
out.write_text(text.replace("<!-- pagebreak -->", '<div style="page-break-after: always;"></div>'), encoding="utf-8")
docx_src = REPORT / ".report-docx.md"
docx_src.write_text(text.replace("<!-- pagebreak -->",
                                 '```{=openxml}\n<w:p><w:r><w:br w:type="page"/></w:r></w:p>\n```'), encoding="utf-8")
print("wrote", out)

if shutil.which("pandoc"):
    docx = REPORT / "ParkSmart_Report.docx"
    subprocess.run(["pandoc", docx_src.name, "-o", str(docx.name), "--resource-path=.",
                    "--highlight-style=tango", "-f", "markdown-implicit_figures+implicit_figures"],
                   cwd=REPORT, check=True)
    print("wrote", docx)
docx_src.unlink()
