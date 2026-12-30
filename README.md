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

أحدث نسخة: [nazzel-3.8.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.8.apk) — الإصدار 3.8 (21)، 61.1 ميجا تقريبًا (64,030,113 بايت)، أندرويد 7 أو أحدث.

النسخ اللي قبلها لسه موجودة: [nazzel-3.7.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.7.apk) و [nazzel-3.6.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.6.apk) و [nazzel-3.4.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.4.apk) و [nazzel-3.3.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.3.apk) و [nazzel-3.2.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.2.apk) و [nazzel-3.1.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.1.apk) و [nazzel-3.0.apk](https://mohamedkabel885.github.io/nazzel/nazzel-3.0.apk) و [nazzel-2.0.apk](https://mohamedkabel885.github.io/nazzel/nazzel-2.0.apk) و [nazzel-1.9.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.9.apk) (1.9.1) و [nazzel-1.8.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.8.apk) و [nazzel-1.7.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.7.apk) و [nazzel-1.6.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.6.apk) و [nazzel-1.5.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.5.apk) و [nazzel-1.4.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.4.apk) و [nazzel-1.3.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.3.apk) و [nazzel-1.2.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.2.apk) و [nazzel-1.1.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.1.apk) و [nazzel-1.0.apk](https://mohamedkabel885.github.io/nazzel/nazzel-1.0.apk).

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

السورس المنشور هنا هو سورس 1.2. نسخة 3.8 المنشورة في نفس الريبو (versionCode 21) أحدث من الشجرة دي، وتغييراتها بتنزل مع دفعة السورس الجاية.
