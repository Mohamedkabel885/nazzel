# نزّل

تطبيق أندرويد (Kotlin) لتحميل الفيديو والصوت والصور من لينك واحد.

- الصق لينك، أو ابعت اللينك من Share، أو افتح بيه من أي تطبيق.
- يوتيوب، إنستجرام، تيك توك، إكس، فيسبوك، بينترست، وأي صورة مباشرة.
- تحميل الفيديو بجودة تختارها، أو الصوت لوحده، أو الصور.
- الحفظ في Movies/Nazzel و Music/Nazzel و Pictures/Nazzel عن طريق MediaStore.
- سجل آخر التحميلات، والضغط على أي عنصر يرجّع اللينك تاني.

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

## المحرك

[ youtubedl-android ](https://github.com/yausername/youtubedl-android) — yt-dlp مع python، وموديول ffmpeg للدمج واستخراج الصوت.

## عن النسخة المرفوعة

السورس المنشور هنا هو سورس 1.0، ومتقدّم عنه بسطرين مش مؤثرين في السلوك اتضافوا بعد البناء: تهيئة ffmpeg بقت بالـ reflection، واختيار الصيغة بقى متحوّط بـ `HAS_FFMPEG` (قيمته true في البناء الكامل).

نسخة 1.1 المرفوعة فيها تغييرات مش في الشجرة دي لسه، وبتنزل مع دفعة السورس الجاية: تصميم أسود وبنفسجي، شرائح الجودة، مصادر تحميل أوسع، وتوافق مع أي شبكة أو VPN. يعني 1.0 مطابق للسورس في السلوك مش بايت-بايت، و1.1 متقدّم عن السورس المنشور.
