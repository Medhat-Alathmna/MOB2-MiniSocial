# MiniSocial

مشروع مساق **Mobile App Development 2**. يتيح تطبيق Android للمستخدمين نشر نصوص بأسمائهم وتبادل الرسائل لحظيًا وتحديث ملفاتهم الشخصية بعد تسجيل الدخول.

[ملف التكليف الأصلي](docs/MOB2-Final-Project-V1.pdf) · [مواصفة التطبيق](specs/001-mini-social-app/spec.md) · [مراجعة المتطلبات](specs/001-mini-social-app/checklists/requirements.md)

يتضمن المشروع تطبيق Android أصليًا بلغة Kotlin. نسخة التطوير مخصّصة لمحاكيات Firebase المحلية. لا توجد نسخة تسليم منشورة أو روابط فيديو بعد.

## متطلبات المساق وتوزيع العلامات

الجدول يربط كل بند تقييم في الصفحة الثالثة بشروطه الإلزامية في الصفحتين الأولى والثانية. أرقام القصص تحيل إلى المواصفة.

| بند التقييم | ما يجب إثباته عند التسليم | القصة | العلامة |
| --- | --- | --- | ---: |
| التصميم وتجربة الاستخدام | نص مقروء ومسافات وألوان متناسقة، وعنصر مصمم خصيصًا واحد على الأقل، ومؤشرات انتظار ورسائل نجاح وفشل | 1–4 | 2 |
| Firebase Authentication | إنشاء حساب والدخول بالبريد وكلمة المرور واستمرار الجلسة وتسجيل الخروج ومنع الوصول دون تسجيل | 1 | 3 |
| Cloud Firestore | حفظ المنشورات النصية الفعلية واسترجاعها مع معرّف الكاتب واسمه ووقت النشر، وحفظ بيانات الملف الشخصي ورابط تنزيل الصورة | 2 و4 | 3 |
| Firebase Realtime Database | حفظ رسائل الدردشة واسترجاعها ومزامنتها لحظيًا مع معرّف المرسل والنص ووقت الإرسال. لا تُحفظ المحادثة في Cloud Firestore | 3 | 3 |
| Firebase Storage والملف الشخصي | رفع ملف صورة المستخدم أو استبداله، ثم عرض الصورة وبيانات الحساب الحالي المحفوظة في Cloud Firestore | 4 | 3 |
| التنقل | استخدام `TabLayout` مع `ViewPager` و`Fragments` للتبويبات الأربعة Home وAdd Post وChat وProfile. استخدام `RecyclerView` إلزامي لكل من قائمتي المنشورات والرسائل | 1–3 | 2 |
| الفيديو المسجل | عرض الوظائف كاملة وشرح دور كل خدمة من خدمات Firebase الأربع في فيديو واضح ومحرر مدته 8–10 دقائق | 5 | 4 |
| **المجموع** | | | **20** |

## اختيار الأفاتار

افتح **Profile** ثم **Change avatar** واختر أحد الرسومات الستة. تظهر المعاينة فورًا. استخدم **Save** لحفظ الاختيار أو **Discard preview** للتراجع. يظهر الثعلب تلقائيًا إذا لم تكن لديك صورة أو اختيار سابق. يظهر الأفاتار لصاحب الحساب فقط، ويظهر اسم العرض وحده مع المنشورات والرسائل.

تُضمّن الرسومات في التطبيق ويُحفظ معرّف الأفاتار في وثيقة الملف الخاصة على Firestore. لا يتطلب اختياره تحميل ملف أو تفعيل الفوترة. تدعم النسخة المحلية أيضًا زر **Change photo** لرفع صورة عبر محاكي Storage. عند حفظ أفاتار مكان صورة مرفوعة، يُستبدل رابطها ويبدأ تنظيف الصورة السابقة بعد تأكيد الحفظ. ما زال بند رفع الصور إلى Firebase Storage ضمن متطلبات المساق.

## التشغيل على جهاز التطوير المجهّز

على جهاز Windows الذي جُهّز عليه المشروع، شغّل `.local\Run-MiniSocial.cmd` من مستكشف الملفات لفتح محاكي Android وبدء خدمات Firebase وتثبيت ملف APK المحلي. انتظر ظهور شاشة الدخول ثم اختر **Create account**. عند الانتهاء أغلق نافذة محاكي Android أولًا واترك الطرفية تنتهي تلقائيًا ليُحفظ محتوى التجربة في `.local\demo-data`. استخدم بيانات اختبار فقط.

يستخدم هذا الاختصار ملف APK المبني مسبقًا، لذلك أعد البناء بعد تعديل الكود. لا تُشغّله بالتزامن مع نسخة أخرى من محاكيات Firebase. يُستبعد مجلد `.local` الخاص بهذا الجهاز من أرشيف المصدر. اتبع الخطوات التالية للبناء من المصدر على جهاز آخر.

## تشغيل نسخة التطوير

1. افتح المجلد الذي يحتوي على `settings.gradle.kts` في Android Studio مع JDK 17 وAndroid SDK 36 وBuild Tools 35.0.0 وPlatform Tools. حدّد موقع SDK من Android Studio أو في `local.properties` محليًا. استخدم جهاز Android افتراضيًا من API 24 فأعلى، ويفضل API 34 و36 للتجربة الثنائية. لا يحتاج تشغيل debug إلى مشروع Firebase حقيقي.
2. يعتمد البناء على Gradle Wrapper 8.13 وAGP 8.13.2 وKotlin 2.3.21 وGoogle Services 4.6.0 وFirebase BoM 35.3.0. يستخدم التطبيق XML وView Binding وViewModel. تُستخدم coroutines مع مهام Firebase لانتظار تأكيد الكتابة دون حجب الشاشة.
3. افتح طرفية مستقلة في جذر المشروع مع JDK 25 وNode.js 22 أو 24 وpnpm 10. شغّل الخدمات المحلية واترك الطرفية مفتوحة. يتطلب أول تشغيل اتصالًا لتنزيل الأدوات.

```powershell
java --version
node --version
pnpm --version
pnpm dlx firebase-tools@16.0.1 emulators:start --project demo-minisocial --only "auth,firestore,database,storage"
```

تستخدم الحزمة `edu.mob2.minisocial.debug` الملف التجريبي `app/src/debug/google-services.json`. يتصل محاكي Android عبر `10.0.2.2` بخدمات Auth وFirestore وRealtime Database وStorage على المنافذ 9099 و8080 و9000 و9199 بالترتيب. راجع `firebase.json` وتأكد من تحميل القواعد الثلاث دون تحذير. استخدم حسابات اختبار وصورًا غير شخصية.

4. افتح طرفية ثانية على JDK 17. تأكد من اتصال محاكي الاختبار فقط عند تشغيل اختبارات الجهاز. نفّذ من جذر المشروع على Windows.

```powershell
.\gradlew.bat --version
.\gradlew.bat :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
adb devices
adb reverse tcp:9000 tcp:9000
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat :app:installDebug
```

أعد تنفيذ `adb reverse tcp:9000 tcp:9000` بعد كل تشغيل للمحاكي وقبل الاختبارات. تستخدم الدردشة `10.0.2.2` عند أول اتصال، ثم يُرجع محاكي Realtime Database عنوان المضيف المحلي `127.0.0.1:9000` عند إعادة الاتصال. يوجّه الربط هذا المنفذ إلى حاسوب التطوير. إذا شغّلت جهازين، نفّذ الأمر لكل واحد مع اختيار رقمه من `adb devices`، مثل `adb -s emulator-5554 reverse tcp:9000 tcp:9000`. تخص هذه الخطوة نسخة التطوير فقط.

ملف التثبيت المحلي الناتج هو `app/build/outputs/apk/debug/app-debug.apk`. راجع تقارير الاختبار في `app/build/reports/`. استخدم [دليل التحقق](specs/001-mini-social-app/quickstart.md) لتجربة الحسابين وقياس المزامنة وفحص الانقطاع. أنشئ حسابًا ثالثًا بعد تبادل الرسائل للتحقق من السجل السابق.

## تجربة Firebase السحابية من دون فوترة

يستخدم إصدار التجربة السحابي الحزمة `edu.mob2.minisocial`. يعتمد تسجيل الدخول على Email/Password، وتُحفظ المنشورات وبيانات الملف الشخصي في Firestore، والرسائل في Realtime Database. احتفظ بنسخة التطوير `edu.mob2.minisocial.debug` لتجربة رفع الصور عبر محاكي Storage.

لتشغيل النسخة السحابية على محاكي Android في جهاز التطوير المجهّز، افتح `.local\Run-MiniSocial-Firebase.cmd`. يتطلب هذا الوضع اتصالًا بالإنترنت وتُحفظ البيانات في مشروع Firebase الفعلي. يوجد ملف التثبيت السحابي في `.local\MiniSocial-Firebase.apk`. لتحديثه بعد تغيير الكود، نفّذ `powershell.exe -NoProfile -File .\.local\build-preview.ps1`. يستخدم هذا الأمر مفتاح الاختبار المحلي في `%LOCALAPPDATA%\MiniSocial\firebase-preview` مع كلمة مرور محمية بحساب Windows. احتفظ بالمفتاح لتثبيت التحديثات. ملفات هذا الجهاز غير مرفقة بأرشيف المصدر.

للبناء من المصدر على جهاز آخر، ضع ملف Firebase الخاص بمشروعك في المسار الموضح أدناه. يمكنك فحص الملف قبل إعداد التوقيع بالأمر الأول. يتطلب الأمر الثاني تهيئة التوقيع، ويوقف رفع الصور من الهاتف في النسخة السحابية مع إبقاء اختيار الأفاتار متاحًا.

```powershell
.\gradlew.bat :app:verifyFirebaseConfig
.\gradlew.bat "-PminiSocialPhotoUploads=false" :app:lintRelease :app:assembleRelease
```

يتحقق الفحص المحلي من ملف التطبيق ومعرّف الحزمة وعنوان القاعدة واسم الحاوية. إذا غاب `project_info.firebase_url`، نزّل ملف Android مجددًا بعد إنشاء Realtime Database. ظهور اسم الحاوية في الملف لا يؤكد تفعيل Storage. يلزم تفعيل الخدمة ومراجعة قواعدها واختبار رفع الصور قبل اعتماد نسخة التسليم الكاملة.

## إعداد نسخة التسليم

- سجّل الحزمة `edu.mob2.minisocial` في مشروع Firebase مخوّل للمساق. فعّل Email/Password وأنشئ Firestore وRealtime Database وStorage وفق متطلبات الفوترة الواردة في دليل التحقق. راجع `firestore.rules` و`database.rules.json` و`storage.rules` وطبّقها على المشروع المخوّل قبل تجربة أي بيانات حقيقية.
- من إعدادات تطبيق Android في Firebase Console نزّل `google-services.json` بعد إنشاء قاعدة البيانات والحاوية. ضع الملف محليًا في `app/src/release/google-services.json`. احتفظ بمفتاح التوقيع خارج المستودع. اضبط متغيرات البيئة `MINISOCIAL_STORE_FILE` لمسار المفتاح المطلق و`MINISOCIAL_STORE_PASSWORD` و`MINISOCIAL_KEY_ALIAS` و`MINISOCIAL_KEY_PASSWORD` من مدير أسرار محلي.
- شغّل الفحص والبناء أدناه في طرفية Android مع توفر `apksigner` في مسار الأوامر. يتحقق `verifyRelease` من الحزمة والعناوين وإعداد التوقيع قبل بناء الإصدار. لا تُرفع ملفات الإعداد الخاصة أو أسرار التوقيع إلى GitHub.

```powershell
.\gradlew.bat :app:verifyRelease :app:lintRelease :app:assembleRelease
apksigner verify --verbose .\app\build\outputs\apk\release\app-release.apk
Get-FileHash -Algorithm SHA256 .\app\build\outputs\apk\release\app-release.apk
```

يجب اختبار التسجيل والدخول وحفظ البيانات ومزامنة الدردشة ورفع الصورة والخروج قبل التسليم. يتضمن مستودع GitHub كود Android Studio كاملًا ومنظمًا مع تعليقات عند الحاجة. يوضع ملف APK العامل داخل المستودع أو في GitHub Release، ويُذكر مساره أو رابط الإصدار هنا. يُسلّم رابط المستودع، ويُمنع استخدام Google Drive للكود أو ملف APK.

يُرفع فيديو MP4 إلى Google Drive أو YouTube بصفة «غير مدرج» (Unlisted). يُدرج رابط المشاهدة القابل للمشاركة هنا أو في نموذج التسليم.
