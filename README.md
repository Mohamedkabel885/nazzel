# نزّل

تطبيق أندرويد (Kotlin) لتحميل الفيديو والصوت والصور من لينك واحد.

- الصق لينك، أو ابعت اللينك من Share، أو افتح بيه من أي تطبيق.
- يوتيوب، إنستجرام، تيك توك، إكس، فيسبوك، بينترست، وأي صورة مباشرة.
- تحميل الفيديو بجودة تختارها، أو الصوت لوحده، أو الصور.
- الحفظ في Movies/Nazzel و Music/Nazzel و Pictures/Nazzel عن طريق MediaStore.
- سجل آخر التحميلات، والضغط على أي عنصر يرجّع اللينك تاني.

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

الـ APK في صفحة Releases (`nazzel-1.0.apk`) مبني من السورس ده، والسورس هنا متقدّم عنه بسطرين مش مؤثرين في السلوك اتضافوا بعد البناء: تهيئة ffmpeg بقت بالـ reflection، واختيار الصيغة بقى متحوّط بـ `HAS_FFMPEG` (قيمته true في البناء الكامل). يعني الـ APK مطابق للسورس في السلوك، مش بايت-بايت.
