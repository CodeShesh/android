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

- שם החבילה של האפליקציה הוא עכשיו shesh.net, השם שלה ב-Google Play. מי שהתקין את גרסה 0.1.0 מ-GitHub צריך להסיר אותה ולהתקין את הגרסה החדשה, כי היא לא מתעדכנת מעליה. הקודים שנשמרו רק בטלפון לא עוברים, לכן כדאי לייצא אותם לפני ההסרה.
- מראה חדש לכל האפליקציה, אחיד עם התוכנה לשולחן העבודה ועם התוסף לדפדפן: רקע אפור, משטחים מעוגלים בלי מסגרות, וטבעת ספירה לאחור ליד כל קוד.
- לחיצה ארוכה על קוד בוחרת אותו ומציגה את הפעולות בסרגל בתחתית המסך, גם לכמה קודים יחד. תפריט שלוש הנקודות שבכל שורה הוסר.
- ההגדרות מסודרות לפי נושאים, וכל נושא נפתח בעמוד משלו.
- בתחתית המסך יש עכשיו שלוש לשוניות, קודים, חשבון והגדרות, גם בלי חשבון. הטלפונים ונעילת הכספת עברו לתוך ההגדרות.
- מסך הנעילה חודש, והכפתור בו נקרא עכשיו "כניסה".
- גם במסך הפתיחה ובמסך ההתחברות אפשר עכשיו להחליף שפה וערכת נושא.
- הטקסטים באפליקציה אחידים עכשיו עם התוכנה לשולחן העבודה ועם התוסף לדפדפן.
- המפתח שהאתר נותן בהגדרת אימות דו-שלבי נקרא עכשיו "מפתח הגדרה", והקוד שמקישים בשיחה נקרא "קוד אישי לשיחה".
- גם בטלפונים צרים יותר הקוד מוצג עכשיו בשורה אחת עם השם, ויורד לשורה משלו רק כשאין מקום.
- בלי חשבון, הכפתור בראש מסך הקודים נקרא "סנכרון", ובהגדרות מופיעה אזהרה שהקודים שמורים רק בטלפון הזה.
- קוד בלי לוגו מציג עכשיו עד שתי אותיות או ספרות מהשם שלו, בלי סימנים ואימוג'י.
- בעמוד הטלפונים בוחרים לכל טלפון "כל הקודים" או קודים מסוימים, מסירים קוד בלחיצה על ה-X שלו, והשינוי נשלח רק בלחיצה על "שמירת השינויים".
- "מחיקת החשבון" פותחת עכשיו את הכתובת החדשה של העמוד באתר, בשפה שבה האפליקציה מוצגת.
- הלוגואים של השירותים מוצגים עכשיו בצבע של המותג, גדולים יותר ובלי אריח מאחוריהם. קוד בלי לוגו עדיין מציג שתי אותיות על אריח. לשירותים של Microsoft יש עכשיו לוגו.
- הודעות השגיאה משתמשות עכשיו באותם שמות כמו שאר האפליקציה: "מפתח הגדרה", "קוד אישי" ו"תיקייה".
- על כל קוד ברשימה מוצג עכשיו המספר שלו, והרשימה מסודרת לפי הסדר שבחשבון.
- בעמוד הטלפונים, המספר של כל קוד הוא המספר שמקישים בשיחה, גם כשחלק מהקודים של אותו מספר לא נמצאים בטלפון הזה. קוד שמסירים ומחזירים עובר לסוף, ואפשר לשמור את השינוי.

### en

- The app's package name is now shesh.net, its name on Google Play. If you installed version 0.1.0 from GitHub, uninstall it and install the new version, because it cannot update over it. Codes kept only on the phone do not carry over, so export them before you uninstall.
- A new look for the whole app, shared with the desktop app and the browser extension: a grey page, rounded surfaces without frames, and a countdown ring beside each code.
- A long press on a code selects it and shows the actions in a bar at the bottom of the screen, for several codes at once too. The three-dot menu on each row is gone.
- Settings are arranged by topic, and each topic opens on its own page.
- The bottom of the screen now has three tabs, Codes, Account and Settings, also without an account. Phones and locking the vault moved into Settings.
- The lock screen has a new layout.
- The welcome and connect screens now let you change the language and the theme.
- The app's texts now match the desktop app and the browser extension.
- The key a website gives you when you set up two-factor authentication is now called "setup key", and the code you type during a call is called "personal call code".
- On narrower phones a code now stays on one line with its name, and moves to its own line only when there is no room.
- Without an account, the button at the top of the codes screen says "Sync", and Settings shows a warning that your codes are stored only on this phone.
- A code without a logo now shows up to two letters or digits from its name, without signs or emoji.
- On the Phones page you choose "All codes" or specific codes for each phone, remove a code with its X, and the change is sent only when you press "Save changes".
- "Delete account" now opens the page's new address on the website, in the language the app is shown in.
- Brand logos now show in the brand's own colour, larger and without a tile behind them. A code without a logo still shows its two letters on a tile. Microsoft services now have their logo.
- Error messages now use the same names as the rest of the app: "setup key", "personal code" and "folder".
- Each code in the list now shows its number, and the list follows the order of the account.
- On the Phones page, the number of each code is the one you key in a call, also when some codes of that phone number are not on this phone. A code that you remove and add again moves to the end, and you can save that change.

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
