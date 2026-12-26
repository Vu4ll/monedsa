# Monedsa - Income & Expense Tracker

[Turkish](README_TR.md) | English | [Dutch](README_NL.md)

**Track your income and expenses on your phone, with no account, no server and no ads.** Monedsa works fully offline: your data stays on your device and can optionally be backed up to your own Google Drive.

> [!NOTE]
> **Coming from Monedsa 1.x?** The old Monedsa server shut down on 20 December 2026. If you exported your data in Monedsa 1.6 (*Settings → Export my data*), bring it back in 2.0 with *Settings → Import from file*. Didn't export in time? Until 1 May 2027 you can request your old data by emailing [contact@vu4ll.nl](mailto:contact@vu4ll.nl).

![Version](https://img.shields.io/badge/version-2.2-blue.svg)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7f52ff.svg)
![Android](https://img.shields.io/badge/Android-7.0+-3ddc84.svg)
![License](https://img.shields.io/badge/license-GPL3-yellow.svg)

![Banner](/web/public/og-en.png)

[<img src="https://play.google.com/intl/en_us/badges/images/generic/en_badge_web_generic.png" 
alt="Download from Google Play" height="80">](https://play.google.com/store/apps/details?id=com.vu4ll.monedsa)

**Monedsa** is an income and expense tracker for Android. It works without an account or a server: everything you enter stays on your phone, and backups go to your own Google Drive if you want them.

Website: [monedsa.vu4ll.nl](https://monedsa.vu4ll.nl)

It is for anyone who wants to see, each month, what came in, what went out, and what is left — without an account.

## 📱 Features

- **Income and expenses:** add, edit and delete transactions with an amount, category, date and optional description
- **Monthly overview:** income, expenses and balance per month, with spending broken down by category
- **Categories:** your own income and expense categories, each with an icon and colour
- **Sort, filter and search:** by amount, date, category or description
- **Currency:** pick the currency you count in (Turkish lira, euro, dollar, pound and more)
- **Light and dark theme:** follows your phone, or choose one yourself
- **Languages:** English, Turkish and Dutch
- **Google Drive backup (optional):** back up now, or automatically every day or week, to a private app folder only Monedsa can open
- **Import from file:** restore a backup file, or bring over your data from Monedsa 1.6

## 💾 How backup works

Backup is your choice. If you turn it on, Monedsa saves a copy to a private app folder in your own Google Drive; only Monedsa can open that folder. You can back up now, or let it run each day or each week. If you change phones, connect the same Google account and choose *Restore from Google Drive*.

## 🔒 Privacy

Monedsa has no server, no account, no ads and no analytics. Your data is stored in the app on your device. Google Drive backup uses the `drive.appdata` permission, which only gives access to a hidden app folder in your Drive, not to your other files. See the [privacy policy](https://monedsa.vu4ll.nl/privacy-policy/).

## 🚀 Building from source

### Requirements

- **Android Studio** (recent stable) with JDK 17
- **Android SDK 36**
- An Android 7.0 (API 24) or newer device or emulator

### Build and run

```bash
git clone https://github.com/Vu4ll/monedsa.git
cd monedsa
./gradlew installDebug
```

Or open the project in Android Studio and run the `app` configuration. Debug builds install as `com.vu4ll.monedsa.debug`, next to the Play Store version.

Release signing reads its values from a `signing.properties` file in the project root (not committed). Without it, `assembleRelease` builds an unsigned APK.

Google Drive backup only works when the package name and the signing key's SHA-1 are registered as an Android OAuth client in a Google Cloud project with the Drive API enabled.

## 🏗️ Project Structure

```
monedsa/
├── app/                       # Android app (Kotlin, Jetpack Compose)
│   └── src/main/java/com/vu4ll/monedsa/
│       ├── data/              # Room database, DAOs, preferences
│       ├── backup/            # Backup file format, Google Drive, WorkManager
│       └── ui/                # Screens, components and theme
└── web/                       # Website (Astro, static)
```

`web/` holds the landing page and privacy policy for [monedsa.vu4ll.nl](https://monedsa.vu4ll.nl). See [web/README.md](web/README.md).

## 🔧 Technologies

- **Kotlin** and **Jetpack Compose** (Material 3)
- **Room** - local database
- **DataStore** - settings
- **WorkManager** - automatic backups
- **Google Play services auth** and the **Google Drive REST API** - backups
- **kotlinx.serialization** - backup and import files
- **Astro** - website

## 🐛 Issues

Found a bug or have an idea? [Open an issue](https://github.com/Vu4ll/monedsa/issues/new). You can also get there from *Settings → Report an issue* in the app.

## 🤝 Contributing

1. Fork this project
2. Create a new feature branch (`git checkout -b feature/new-feature`)
3. Commit your changes (`git commit -am 'Add new feature'`)
4. Push your branch (`git push origin feature/new-feature`)
5. Create a Pull Request

## 📝 License

- This project is licensed under the GPL3 License. See the [LICENSE](LICENSE) file for details.
- **Privacy Policy**: [monedsa.vu4ll.nl/privacy-policy](https://monedsa.vu4ll.nl/privacy-policy/)

## 📞 Contact

- **Website:** [vu4ll.nl](https://vu4ll.nl)
- **E-mail:** [contact@vu4ll.nl](mailto:contact@vu4ll.nl)

---

**Monedsa** - Easily track your financial situation and keep your budget under control! 💰📊
