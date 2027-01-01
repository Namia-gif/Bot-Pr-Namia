from pathlib import Path
import secrets
import hashlib
import re
import shutil
import string

fichier = Path("app/src/main/java/com/namia/prbot/MainActivity.kt")
source = fichier.read_text()

alphabet = string.ascii_uppercase + string.digits
code = ''.join(secrets.choice(alphabet) for _ in range(8))
empreinte = hashlib.sha256(code.encode()).hexdigest()

motif = r'(private val EMPREINTES = setOf<String>\(\s*)(.*?)(\s*\))'
match = re.search(motif, source, re.S)

if not match:
    raise SystemExit("ERREUR : liste EMPREINTES introuvable.")

shutil.copy2(fichier, str(fichier) + ".bak_codes")

nouveau = match.group(1) + match.group(2).rstrip() + f'\n            "{empreinte}",' + match.group(3)
fichier.write_text(source[:match.start()] + nouveau + source[match.end():])

print("CODE NAMIA BOT :", code)
print("Format : 8 caractères alphanumériques.")
print("Empreinte ajoutée au projet.")
print("Reconstruis l'APK pour activer ce nouveau code.")
