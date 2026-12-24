# Translations

UI strings live in `src/main/resources/assets/antimojangplus/securitylang/`.
The loader reads these files directly from the classpath, so server resource packs
cannot override them.

## Files

`en_us.json` is the master file. Every other locale file must have the same keys.
Version 1.0.2 added new keys to all 10 files; non-English files use the English text
for the new keys until a translator reviews them.

Current locales: `de_de`, `en_us`, `es_es`, `hi_in`, `ja_jp`, `ko_kr`, `ru_ru`,
`vi_vn`, `zh_cn`, `zh_tw`.

## Adding or changing a string

1. Add the constant to `com.antimojangplus.utilities.lang.SecurityStrings`.
2. Add the value to `en_us.json` under the same key.
3. Add the key to every other locale file (copy the English value if you do not have
   a translation).
4. Run `python tests/style_check.py` to confirm key parity and valid JSON.
5. Use `%s` style format placeholders and keep the same number and order in every
   translation.

## Rules

- Do not use vanilla translation keys or `Component.translatable` for mod UI text.
  Use `SecurityLang.component(...)` or `SecurityLang.tr(...)`.
- Keep section headers short; values may use `§` colour codes like existing entries.
- Never include real hostnames, IPs, tokens or personal data in examples.
- If a translation is wrong or missing, open an issue with the locale and key.
