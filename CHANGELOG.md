# Changelog

<!--
  The release workflow reads this file through tools/release_notes.py. Keep to the format:

      ## [Unreleased]            the section you edit with each change
      ### he
      - one short line per change, in Hebrew
      ### en
      - one short line per change, in English

      ## [1.2.3] - 2027-01-31    written by the version pull request

  Every change adds a bullet under [Unreleased] in both languages, phrased for a user, with no issue
  numbers or file names. Only "- " lines are read. A released section needs at least one bullet in
  each language, or the release stops. RELEASING.md describes the version pull request.
-->

## [Unreleased]

### he

- מראה חדש לכל האפליקציה, אחיד עם התוכנה לשולחן העבודה ועם התוסף לדפדפן: רקע אפור, משטחים מעוגלים בלי מסגרות, וטבעת ספירה לאחור ליד כל קוד.
- לחיצה ארוכה על קוד בוחרת אותו ומציגה את הפעולות בסרגל בתחתית המסך, גם לכמה קודים יחד. תפריט שלוש הנקודות שבכל שורה הוסר.
- ההגדרות מסודרות לפי נושאים, וכל נושא נפתח בעמוד משלו.
- בתחתית המסך יש עכשיו שלוש לשוניות, קודים, חשבון והגדרות, גם בלי חשבון. הטלפונים ונעילת הכספת עברו לתוך ההגדרות.
- מסך הנעילה חודש, והכפתור בו נקרא עכשיו "כניסה".
- גם במסך הפתיחה ובמסך ההתחברות אפשר עכשיו להחליף שפה וערכת נושא.
- הטקסטים באפליקציה אחידים עכשיו עם התוכנה לשולחן העבודה ועם התוסף לדפדפן.

### en

- A new look for the whole app, shared with the desktop app and the browser extension: a grey page, rounded surfaces without frames, and a countdown ring beside each code.
- A long press on a code selects it and shows the actions in a bar at the bottom of the screen, for several codes at once too. The three-dot menu on each row is gone.
- Settings are arranged by topic, and each topic opens on its own page.
- The bottom of the screen now has three tabs, Codes, Account and Settings, also without an account. Phones and locking the vault moved into Settings.
- The lock screen has a new layout.
- The welcome and connect screens now let you change the language and the theme.
- The app's texts now match the desktop app and the browser extension.

## [0.1.0] - 2026-12-21

### he

- הגרסה הראשונה של קוד שש ל-Android: כספת מוצפנת של קודי אימות דו-שלבי בטלפון, שעובדת גם בלי רשת ונפתחת בסיסמה או בנעילת המסך.
- הוספת קודים בסריקת קוד QR, מתמונה, מקישור otpauth או בהקלדה, ייבוא וייצוא מאפליקציות אימות אחרות, תיקיות וחיפוש.
- חיבור לחשבון קוד שש לסנכרון הקודים והתיקיות עם האתר, התוכנה לשולחן העבודה והתוסף לדפדפן, וקישור למחיקת החשבון באתר.
- עברית ואנגלית, ערכת נושא בהירה, כהה או לפי המערכת.
- בטלפון שלא מחובר לחשבון, "מחיקת נתוני האפליקציה" בהגדרות מוחקת את הכספת ואת ההגדרות ומתחילה מחדש.

### en

- The first version of Code Shesh for Android: an encrypted vault of two-factor codes on your phone that works offline and opens with your password or screen lock.
- Add codes by scanning a QR code, from an image, from an otpauth link or by typing them; import and export with other authenticator apps; folders and search.
- Connect to your Code Shesh account to sync codes and folders with the website, the desktop app and the browser extension, and a link to delete the account on the website.
- Hebrew and English, and a light, dark or system theme.
- On a phone without an account, "Delete app data" in Settings erases the vault and the settings and starts over.
