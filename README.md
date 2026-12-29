# نزّل

تطبيق أندرويد (Kotlin) لتحميل الفيديو والصوت والصور من لينك واحد.

- الصق لينك، أو ابعت اللينك من Share، أو افتح بيه من أي تطبيق.
- بحث داخلي على يوتيوب من غير ما تسيب التطبيق، والضغط على نتيجة بيحمّلها بنفس طريقة اللينك.
- يوتيوب، إنستجرام، تيك توك، إكس، فيسبوك، بينترست، وأي صورة مباشرة. أي لينك يشتغل مع yt-dlp بيشتغل هنا من غير قوائم مواقع ثابتة.
- تحميل الفيديو بجودة تختارها (أفضل / 1080 / 720 / 480 / 360)، أو الصوت لوحده، أو الصور.
- الحفظ في Movies/Nazzel و Music/Nazzel و Pictures/Nazzel عن طريق MediaStore.
- سجل آخر التحميلات، والضغط على أي عنصر يرجّع اللينك تاني.
- واجهة عربية RTL، أسود وبمبي، وشاشة بداية.

## التحميل

أحدث نسخة: [nazzel-1.2.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.2.apk) — 54 ميجا تقريبًا، أندرويد 7 أو أحدث.

النسخ اللي قبلها لسه موجودة: [nazzel-1.1.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.1.apk) و [nazzel-1.0.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.0.apk).

## البناء

المتطلبات: JDK 17، Android SDK (compileSdk 34، build-tools 34.0.0)، Gradle 8.9.

```
gradle assembleDebug
```

المخرج: `app/build/outputs/apk/debug/app-debug.apk` (موقّع بمفتاح debug).

لنسخة أخف بدون ffmpeg (يوتيوب بحد أقصى 720p، والصوت لوحده على يوتيوب فقط):

```
gradle -PnazzelLean=true assembleDebug
```

## لقطات الشاشة (Paparazzi)

```
gradle recordPaparazziDebug
```

الصور في `app/src/test/snapshots/images/`.

## المحرك

[ youtubedl-android ](https://github.com/yausername/youtubedl-android) — yt-dlp مع python، وموديول ffmpeg للدمج واستخراج الصوت.

## عن النسخة المرفوعة

السورس المنشور هنا هو سورس 1.2: نفس الإصدار اللي اتبنى منه الـ APK المنشور في نفس الريبو (versionName 1.2، versionCode 3)، ونفس الشجرة اللي فيها التصميم الأسود والبنفسجي وشرائح الجودة والبحث الداخلي.
