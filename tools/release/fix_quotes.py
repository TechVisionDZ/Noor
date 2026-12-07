import pathlib
import re

PATHS = [
    "app/src/main/res/values/strings.xml",
    "app/src/main/res/values-en/strings.xml",
    "app/src/main/res/values-fr/strings.xml",
    "app/src/main/res/values-ru/strings.xml",
]

for path in PATHS:
    p = pathlib.Path(path)
    text = p.read_text(encoding="utf-8")
    match = re.search(r'<string name="share_message">(.*?)</string>', text, re.DOTALL)
    body = match.group(1).replace("\r\n", "\n").replace("\n", "\\n")
    if "'" in body and "\\'" not in body:
        body = body.replace("'", "\\'")
    text = text[: match.start(1)] + body + text[match.end(1):]
    text = text.replace("l'adhan", "l\\'adhan")
    p.write_text(text, encoding="utf-8")
    print("fixed", path)
