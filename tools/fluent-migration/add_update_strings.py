"""Adds the update / sharing strings to every supported locale."""
import pathlib

STRINGS = {
    "settings_section_updates": ("التحديثات والمشاركة", "Updates and sharing", "Mises à jour et partage", "Обновления и обмен"),
    "settings_update_title": ("تحديث التطبيق", "Update App", "Mettre à jour l'application", "Обновить приложение"),
    "settings_update_subtitle": ("تحقق من إصدار جديد على GitHub", "Check GitHub for a newer version", "Rechercher une nouvelle version sur GitHub", "Проверить новую версию на GitHub"),
    "settings_update_current_version": ("الإصدار المثبّت %1$s", "Installed version %1$s", "Version installée %1$s", "Установленная версия %1$s"),
    "settings_update_available_badge": ("يتوفر تحديث", "Update available", "Mise à jour disponible", "Доступно обновление"),
    "settings_update_mandatory_badge": ("مطلوب", "Required", "Obligatoire", "Обязательно"),
    "settings_share_title": ("مشاركة التطبيق", "Share App", "Partager l'application", "Поделиться приложением"),
    "settings_share_subtitle": ("أخبر الآخرين عن نور", "Tell others about NOOR", "Faire découvrir NOOR", "Расскажите другим о NOOR"),
    "share_chooser_title": ("مشاركة نور", "Share NOOR", "Partager NOOR", "Поделиться NOOR"),
    "share_message": ("اكتشف نور!\n\nحمّل التطبيق:\n%1$s", "Discover NOOR!\n\nDownload the application:\n%1$s", "Découvrez NOOR !\n\nTéléchargez l'application :\n%1$s", "Откройте для себя NOOR!\n\nСкачайте приложение:\n%1$s"),
    "share_unavailable": ("لا يوجد تطبيق لمشاركة نور.", "No app available to share NOOR.", "Aucune application disponible pour partager NOOR.", "Нет приложения для отправки NOOR."),
    "update_screen_title": ("تحديث التطبيق", "Update App", "Mise à jour", "Обновление"),
    "update_current_version_label": ("الإصدار المثبّت", "Installed version", "Version installée", "Установленная версия"),
    "update_current_version_value": ("الإصدار %1$s (رقم البناء %2$d)", "Version %1$s (build %2$d)", "Version %1$s (build %2$d)", "Версия %1$s (сборка %2$d)"),
    "update_latest_version_label": ("أحدث إصدار", "Latest version", "Dernière version", "Последняя версия"),
    "update_released_on_label": ("تاريخ النشر", "Released", "Publiée le", "Опубликовано"),
    "update_download_size_label": ("حجم التنزيل", "Download size", "Taille du téléchargement", "Размер загрузки"),
    "update_release_notes_title": ("ما الجديد", "What's new", "Nouveautés", "Что нового"),
    "update_no_release_notes": ("لا توجد ملاحظات لهذا الإصدار.", "This release has no notes.", "Cette version n'a pas de notes.", "Для этого выпуска нет заметок."),
    "update_checking": ("جارٍ التحقق من التحديثات…", "Checking for updates…", "Recherche de mises à jour…", "Проверка обновлений…"),
    "update_check_again": ("تحقق مرة أخرى", "Check again", "Vérifier à nouveau", "Проверить снова"),
    "update_last_checked": ("آخر تحقق %1$s", "Last checked %1$s", "Dernière vérification %1$s", "Последняя проверка %1$s"),
    "update_never_checked": ("لم يتم التحقق بعد", "Not checked yet", "Pas encore vérifié", "Ещё не проверялось"),
    "update_available_title": ("الإصدار %1$s متاح", "Version %1$s is available", "La version %1$s est disponible", "Доступна версия %1$s"),
    "update_up_to_date_title": ("لديك أحدث إصدار", "You're up to date", "Vous êtes à jour", "У вас последняя версия"),
    "update_up_to_date_body": ("نور %1$s هو أحدث إصدار.", "NOOR %1$s is the latest version.", "NOOR %1$s est la dernière version.", "NOOR %1$s — последняя версия."),
    "update_mandatory_notice": ("هذا التحديث مطلوب لمواصلة استخدام نور.", "This update is required to keep using NOOR.", "Cette mise à jour est obligatoire pour continuer à utiliser NOOR.", "Это обновление обязательно для дальнейшего использования NOOR."),
    "update_download_install": ("تنزيل وتثبيت", "Download and install", "Télécharger et installer", "Скачать и установить"),
    "update_retry_update": ("إعادة المحاولة", "Try again", "Réessayer", "Повторить"),
    "update_cancel": ("إلغاء", "Cancel", "Annuler", "Отмена"),
    "update_retry": ("إعادة المحاولة", "Try again", "Réessayer", "Повторить"),
    "update_downloading": ("جارٍ التنزيل… %1$s من %2$s", "Downloading… %1$s of %2$s", "Téléchargement… %1$s sur %2$s", "Загрузка… %1$s из %2$s"),
    "update_downloading_unknown": ("جارٍ التنزيل… %1$s", "Downloading… %1$s", "Téléchargement… %1$s", "Загрузка… %1$s"),
    "update_awaiting_confirmation": ("أكّد التثبيت في نافذة أندرويد.", "Confirm the installation in the Android dialog.", "Confirmez l'installation dans la fenêtre Android.", "Подтвердите установку в окне Android."),
    "update_install_permission_title": ("اسمح بالتثبيت من نور", "Allow installs from NOOR", "Autoriser l'installation depuis NOOR", "Разрешить установку из NOOR"),
    "update_install_permission_body": ("يحتاج أندرويد إلى إذنك لتثبيت التحديث الذي تم تنزيله.", "Android needs your permission to install the downloaded update.", "Android a besoin de votre autorisation pour installer la mise à jour téléchargée.", "Android требуется разрешение на установку загруженного обновления."),
    "update_open_permission_settings": ("فتح الإعدادات", "Open settings", "Ouvrir les réglages", "Открыть настройки"),
    "update_error_title": ("تعذّر إكمال التحديث", "The update could not be completed", "La mise à jour n'a pas pu être terminée", "Не удалось завершить обновление"),
    "update_error_network_title": ("تعذّر الوصول إلى GitHub", "Can't reach GitHub", "Impossible de joindre GitHub", "Не удаётся связаться с GitHub"),
    "update_error_network_body": ("تحقق من اتصالك وحاول مرة أخرى. لم يتم اتخاذ أي قرار بشأن التحديث.", "Check your connection and try again. No update decision was made.", "Vérifiez votre connexion et réessayez. Aucune décision de mise à jour n'a été prise.", "Проверьте подключение и повторите попытку. Решение об обновлении не принималось."),
    "update_error_offline_mandatory": ("أنت غير متصل. تم تأكيد تحديث مطلوب سابقًا ولا يزال مطلوبًا.", "You're offline. A required update was confirmed earlier and is still required.", "Vous êtes hors ligne. Une mise à jour obligatoire a été confirmée précédemment et reste obligatoire.", "Нет подключения. Обязательное обновление было подтверждено ранее и по-прежнему требуется."),
    "update_error_metadata_title": ("معلومات الإصدار غير مكتملة", "Release information is incomplete", "Les informations de version sont incomplètes", "Сведения о выпуске неполные"),
    "update_error_metadata_body": ("الإصدار المنشور يفتقد بيانات تحديث صالحة، لذلك لم يُعرض. %1$s", "The published release is missing valid update metadata, so it was not offered. %1$s", "La version publiée ne contient pas de métadonnées valides ; elle n'a pas été proposée. %1$s", "В опубликованном выпуске нет корректных метаданных обновления, поэтому он не предложен. %1$s"),
    "update_error_no_release_title": ("لا يوجد إصدار منشور", "No published release", "Aucune version publiée", "Нет опубликованного выпуска"),
    "update_error_no_release_body": ("لم يتم العثور على إصدار منشور لنور.", "No published release was found for NOOR.", "Aucune version publiée de NOOR n'a été trouvée.", "Опубликованный выпуск NOOR не найден."),
    "update_error_http_title": ("استجابة غير متوقعة من GitHub", "Unexpected response from GitHub", "Réponse inattendue de GitHub", "Неожиданный ответ GitHub"),
    "update_error_http_body": ("أعاد GitHub رمز الحالة %1$d. حاول مرة أخرى لاحقًا.", "GitHub returned status %1$d. Try again later.", "GitHub a renvoyé le statut %1$d. Réessayez plus tard.", "GitHub вернул код %1$d. Повторите попытку позже."),
    "update_error_rate_limit_title": ("تم تقييد الطلبات مؤقتًا", "Requests are temporarily limited", "Requêtes temporairement limitées", "Запросы временно ограничены"),
    "update_error_rate_limit_body": ("يقوم GitHub بتقييد الطلبات مؤقتًا. حاول مرة أخرى بعد قليل.", "GitHub is temporarily limiting requests. Try again in a little while.", "GitHub limite temporairement les requêtes. Réessayez dans un moment.", "GitHub временно ограничивает запросы. Повторите попытку чуть позже."),
    "update_error_download": ("فشل التنزيل. يمكنك إعادة المحاولة بأمان.", "The download failed. You can retry safely.", "Le téléchargement a échoué. Vous pouvez réessayer sans risque.", "Загрузка не удалась. Можно безопасно повторить."),
    "update_error_checksum": ("الملف الذي تم تنزيله لا يطابق بصمة التحقق المنشورة، لذلك حُذف.", "The downloaded file did not match its published checksum and was discarded.", "Le fichier téléchargé ne correspond pas à son empreinte publiée et a été supprimé.", "Загруженный файл не совпал с опубликованной контрольной суммой и был удалён."),
    "update_error_package": ("الملف الذي تم تنزيله ليس حزمة نور.", "The downloaded file is not a NOOR package.", "Le fichier téléchargé n'est pas un paquet NOOR.", "Загруженный файл не является пакетом NOOR."),
    "update_error_downgrade": ("سيؤدي هذا الملف إلى خفض إصدار نور، لذلك رُفض.", "That file would downgrade NOOR, so it was rejected.", "Ce fichier rétrograderait NOOR, il a donc été refusé.", "Этот файл понизил бы версию NOOR, поэтому отклонён."),
    "update_error_signature": ("الملف الذي تم تنزيله غير موقّع بمفتاح نور. تم منع التثبيت.", "The downloaded file is not signed by NOOR's signing key. Installation was blocked.", "Le fichier téléchargé n'est pas signé par la clé de NOOR. L'installation a été bloquée.", "Загруженный файл не подписан ключом NOOR. Установка заблокирована."),
    "update_error_install": ("تعذّر على أندرويد تثبيت التحديث.", "Android could not install the update.", "Android n'a pas pu installer la mise à jour.", "Android не смог установить обновление."),
    "update_error_install_detail": ("تعذّر على أندرويد تثبيت التحديث: %1$s", "Android could not install the update: %1$s", "Android n'a pas pu installer la mise à jour : %1$s", "Android не смог установить обновление: %1$s"),
    "update_mandatory_screen_title": ("التحديث مطلوب", "Update required", "Mise à jour obligatoire", "Требуется обновление"),
    "update_mandatory_screen_body": ("لم يعد الإصدار المثبّت من نور مدعومًا. ثبّت الإصدار %1$s للمتابعة.", "Your installed version of NOOR is no longer supported. Install version %1$s to continue.", "Votre version installée de NOOR n'est plus prise en charge. Installez la version %1$s pour continuer.", "Установленная версия NOOR больше не поддерживается. Установите версию %1$s, чтобы продолжить."),
    "update_mandatory_why": ("يتضمن هذا التحديث تغييرات مطلوبة ولا يمكن تجاوزه.", "This update contains required changes and cannot be skipped.", "Cette mise à jour contient des changements obligatoires et ne peut pas être ignorée.", "Это обновление содержит обязательные изменения, его нельзя пропустить."),
    "update_mandatory_required_version": ("رقم البناء المطلوب: %1$d", "Required build number: %1$d", "Numéro de build requis : %1$d", "Требуемый номер сборки: %1$d"),
    "update_mandatory_footer": ("يُفتح التطبيق تلقائيًا بعد تثبيت الإصدار المطلوب.", "The app unlocks automatically once the required version is installed.", "L'application se débloque dès que la version requise est installée.", "Приложение разблокируется автоматически после установки требуемой версии."),
}

FILES = [
    ("app/src/main/res/values/strings.xml", 0),
    ("app/src/main/res/values-en/strings.xml", 1),
    ("app/src/main/res/values-fr/strings.xml", 2),
    ("app/src/main/res/values-ru/strings.xml", 3),
]


def escape(value: str) -> str:
    return value.replace("\\", "\\\\").replace("&", "&amp;").replace("<", "&lt;").replace("'", "\\'").replace('"', '\\"')


def main() -> None:
    for path, index in FILES:
        file = pathlib.Path(path)
        text = file.read_text(encoding="utf-8")
        block = ["", "    <!-- NOOR update system and app sharing -->"]
        for key, values in STRINGS.items():
            if f'name="{key}"' in text:
                continue
            block.append(f'    <string name="{key}">{escape(values[index])}</string>')
        if len(block) == 2:
            print(f"{path}: nothing to add")
            continue
        text = text.replace("</resources>", "\n".join(block) + "\n</resources>")
        file.write_text(text, encoding="utf-8")
        print(f"{path}: added {len(block) - 2} strings")


if __name__ == "__main__":
    main()
