"""NOOR 1.5.0 string maintenance.

- removes the retired in-app update strings;
- refreshes the Share App copy to the official page;
- adds the handful of new interface strings the redesign needs.
"""

import pathlib
import re

LOCALES = {
    "app/src/main/res/values/strings.xml": {
        "share": (
            "اكتشف تطبيق نور — رفيقك اليومي للقرآن الكريم ومواقيت الصلاة والقبلة "
            "والأذكار.\\n\\nحمّل نور الآن من الموقع الرسمي:\\n%1$s"
        ),
        "qibla_aligned": "أنت تواجه القبلة",
        "athkar_repeat_action": "تكرار",
        "notification_adhan_by_prayer": "الأذان حسب الصلاة",
        "notification_adhan_by_prayer_hint": "فعّل الأذان أو ألغِه لكل صلاة على حدة.",
    },
    "app/src/main/res/values-en/strings.xml": {
        "share": (
            "Discover NOOR — your daily companion for the Holy Quran, prayer times, "
            "Qibla and daily remembrance.\\n\\nDownload NOOR from the official page:\\n%1$s"
        ),
        "qibla_aligned": "You are facing the Qibla",
        "athkar_repeat_action": "Repeat",
        "notification_adhan_by_prayer": "Adhan by Prayer",
        "notification_adhan_by_prayer_hint": "Enable or disable the Adhan for each prayer individually.",
    },
    "app/src/main/res/values-fr/strings.xml": {
        "share": (
            "Découvrez NOOR — votre compagnon quotidien pour le Coran, les horaires de "
            "prière, la Qibla et les invocations.\\n\\nTéléchargez NOOR depuis la page "
            "officielle :\\n%1$s"
        ),
        "qibla_aligned": "Vous faites face à la Qibla",
        "athkar_repeat_action": "Répéter",
        "notification_adhan_by_prayer": "Adhan par prière",
        "notification_adhan_by_prayer_hint": "Activez ou désactivez l'adhan pour chaque prière.",
    },
    "app/src/main/res/values-ru/strings.xml": {
        "share": (
            "Откройте для себя NOOR — ежедневный спутник для Священного Корана, "
            "времени намаза, киблы и зикра.\\n\\nСкачайте NOOR с официальной "
            "страницы:\\n%1$s"
        ),
        "qibla_aligned": "Вы обращены к Кибле",
        "athkar_repeat_action": "Повторить",
        "notification_adhan_by_prayer": "Азан по намазам",
        "notification_adhan_by_prayer_hint": "Включайте или отключайте азан для каждого намаза.",
    },
}

REMOVE = re.compile(
    r"^\s*<string name=\"(update_[^\"]*|settings_update_[^\"]*|settings_section_updates)\""
    r".*?</string>\s*$",
    re.DOTALL | re.MULTILINE,
)

for path, values in LOCALES.items():
    file = pathlib.Path(path)
    text = file.read_text(encoding="utf-8")
    text = REMOVE.sub("", text)
    text = re.sub(
        r"<string name=\"share_message\">.*?</string>",
        f'<string name="share_message">{values["share"]}</string>',
        text,
        flags=re.DOTALL,
    )
    for key in (
        "qibla_aligned",
        "athkar_repeat_action",
        "notification_adhan_by_prayer",
        "notification_adhan_by_prayer_hint",
    ):
        entry = f'    <string name="{key}">{values[key]}</string>\n'
        if f'name="{key}"' not in text:
            text = text.replace("</resources>", entry + "</resources>")
    text = re.sub(r"\n[ \t]*\n[ \t]*\n+", "\n\n", text)
    file.write_text(text, encoding="utf-8")
    print(f"updated {path}")
