# قرارات تصميم MiniSocial

**تاريخ المراجعة** 2026-12-19 · [نص التكليف](../../docs/MOB2-Final-Project-V1.pdf) · [المواصفة](spec.md)

هذه نتائج مرحلة البحث. اختار صاحب المشروع Kotlin. الإصدارات والحدود التالية اختيارات هندسية للتنفيذ، وتحتاج إلى إثبات بالبناء وتجربة جهازين.

## 1. بيئة البناء

**القرار** — مشروع Android Studio بوحدة `app` واحدة، Kotlin 2.3.21 وGradle Kotlin DSL، وJDK 17 لهدف JVM 17، وAGP 8.13.2 مع Gradle Wrapper 8.13. نستخدم SDK 36 للبناء والاستهداف وBuild Tools 35.0.0، وندعم API 24 فأعلى. يمكن استخدام Android Studio Otter 2 Feature Drop 2025.2.2 أو إصدار يدعم هذه المجموعة.

**السبب** — تتقاطع [مصفوفة Kotlin](https://kotlinlang.org/docs/gradle-configure-project.html) مع [متطلبات AGP 8.13.2](https://developer.android.com/build/releases/agp-8-13-0-release-notes) و[توافق Android Studio](https://developer.android.com/build/releases/about-agp). نثبت Google Services 4.6.0 وFirebase BoM 35.3.0. يحدد [جدول Firebase](https://firebase.google.com/support/release-notes/android) الإصدارات Auth 25.0.0 وFirestore 27.3.0 وDatabase وStorage 23.0.1. روجعت بيانات الحزم الأربع لتحديد الحد الأدنى API 24.

**البدائل** — لا نضيف حزم Firebase المنفصلة ذات اللاحقة `-ktx`، فقد انتقلت ميزاتها إلى [الوحدات الرئيسية](https://firebase.google.com/docs/android/setup). بيئة الجهاز المرصودة تضم JDK 17 وSDK 33 و34 وBuild Tools 34 ومحاكي API 34، وتحتاج تثبيت مكوّنات SDK المختارة قبل البناء. يمكن استخدام المحاكي الحالي لاختبار التشغيل.

## 2. الالتزام الحرفي بواجهة المساق

**القرار** — واجهات XML مع View Binding، وMaterial Components 1.13.0 وActivity KTX 1.11.0 وFragment KTX 1.8.9 وViewPager 1.1.0 وRecyclerView 1.4.0. يربط `TabLayout.setupWithViewPager` أربع صفحات ثابتة بواسطة `FragmentPagerAdapter` مع `BEHAVIOR_RESUME_ONLY_CURRENT_FRAGMENT`. يبدأ اشتراك عرض القائمة عند `RESUMED` ويتوقف بمغادرتها. تبقى متابعة نتيجة الحفظ في ViewModel الخاص بالجلسة حتى لو انتقل المستخدم بين الصفحات.

**السبب** — يذكر التكليف المكوّنات بالاسم. يوثّق Android [الربط بالتبويبات](https://developer.android.com/reference/com/google/android/material/tabs/TabLayout) و[سلوك المحوّل](https://developer.android.com/reference/androidx/fragment/app/FragmentPagerAdapter) و[متطلبات RecyclerView](https://developer.android.com/jetpack/androidx/releases/recyclerview). تمنع العناية [بحواف النظام ولوحة المفاتيح](https://developer.android.com/develop/ui/views/layout/edge-to-edge) حجب زر الإرسال. يبقى اتجاه الواجهة ثابتًا، ويتحدد اتجاه محتوى المستخدم من أول حرف قوي في كل حقل وفق [إرشادات النص ثنائي الاتجاه](https://developer.android.com/training/basics/supporting-devices/languages).

**البدائل** — يُفضّل Android عادةً ViewPager2، لكن [ViewPager الأصلي](https://developer.android.com/jetpack/androidx/releases/viewpager) يحسم المطابقة في التقييم. نعزل استعمال المحوّل المتقادم في ملف التبويبات وحده، ونبقي تحذيرات بقية المشروع مفعلة. لا حاجة إلى Compose أو شاشة تنقل إضافية.

## 3. الجلسة وبيانات الكاتب

**القرار** — مصادقة البريد وكلمة المرور عبر [Firebase Authentication](https://firebase.google.com/docs/auth/android/password-auth). نتحقق من الجلسة قبل إظهار المحتوى المحمي، ونميّز فشل الاتصال عن بطلان الاعتماد. بعد التسجيل ننشئ وثيقتي الاسم والملف معًا في Firestore. إذا نجح إنشاء الحساب وحده، يستكمل المستخدم ملفه على الحساب نفسه.

**السبب** — قد يكون [المستخدم المحلي](https://firebase.google.com/docs/auth/android/manage-users) موجودًا رغم بطلان جلسته. وتسمح [قواعد Firestore](https://firebase.google.com/docs/firestore/security/rules-fields) بقراءة الوثيقة كاملة. لذلك نضع اسم العرض وحده في وثيقة يمكن جلبها بمعرّف صاحبها بعد الدخول، ونحصر النبذة والصورة في وثيقة خاصة. يبقى البريد في خدمة المصادقة. يربط [getAfter](https://firebase.google.com/docs/firestore/security/rules-conditions) اكتمال الإنشاء وتحديث الاسم بوجود الملف الخاص.

**البدائل** — تخزين الاسم بجوار رابط الصورة في وثيقة يقرؤها الجميع يكشف الرابط. نسخ اسم يدخله مرسل الرسالة مباشرة يسمح بتباين الاسم عن الملف. نقرأ اسمًا واحدًا لكل مرسل مميّز في جلسة الدردشة من وثيقة الاسم. تتبع الدردشة الاسم الحالي، وتحفظ المنشورات الاسم وقت النشر كما طلب المستخدم.

## 4. النشر والمحادثة وانقطاع الشبكة

**القرار** — يستمع Home إلى منشورات Firestore بترتيب تنازلي. نثبّت معرّف الصف المرئي وإزاحته قبل إدراج محتوى أعلاه. يُنشأ معرّف واحد للنشر خارج [معاملة Firestore](https://firebase.google.com/docs/firestore/manage-data/transactions) التي تقرأ الاسم الحالي وتكتب النص مرة واحدة. نفصل [النتائج المحلية عن الحفظ المؤكد](https://firebase.google.com/docs/firestore/query-data/listen) ونستخدم [ذاكرة مؤقتة غير دائمة](https://firebase.google.com/docs/firestore/manage-data/enable-offline).

تستخدم الدردشة [Realtime Database](https://firebase.google.com/docs/database/android/lists-of-data) للسجل والكتابة والمزامنة، بمفتاح واحد لكل رسالة وتوقيت الخادم. يناسب السجل الكامل حجم عرض المساق. تُراجع كلفة قراءة كامل السجل قبل توسيع الجمهور.

**السبب** — إيقاف التخزين على القرص وحده لا يمنع [طابور الكتابات](https://firebase.google.com/docs/database/android/offline-capabilities). قبل أي كتابة نتحقق من [حالة الشبكة على Android](https://developer.android.com/develop/connectivity/network-ops/reading-network-state) ومن `.info/connected` للدردشة. عند انقطاع سابق أو حالة مجهولة يبقى النص في الحقل دون طلب كتابة. لا يبدأ استرجاع الاتصال إرسالًا. إذا انقطع الاتصال بعد بدء الطلب، تُحسم العملية نفسها عبر [إقرار الخادم](https://firebase.google.com/docs/database/android/read-and-write) للمفتاح الأصلي في الدردشة أو التحقق من وثيقة المنشور على الخادم وفق [عقد الحفظ](contracts/firebase.md). لا يُعد الصدى المحلي إقرارًا. عند الخروج نلغي المعلّق محليًا عبر [purgeOutstandingWrites](https://firebase.google.com/docs/reference/android/com/google/firebase/database/FirebaseDatabase) دون افتراض التراجع عن عملية وصلت الخادم.

**البدائل** — الكتابة العادية عند انعدام الاتصال قد ترسل لاحقًا دون ضغطة جديدة. لا يضمن فحص الاتصال استمرار الشبكة بعد الضغطة، لذا فصلنا حالة الطلب الجاري. لا نستخدم استطلاعًا دوريًا أو طابورًا خلفيًا أو قاعدة محادثة ثانية.

## 5. صورة شخصية لها رابط تنزيل خاص

**القرار** — يختار المستخدم صورة واحدة عبر [PickVisualMedia](https://developer.android.com/reference/androidx/activity/result/contract/ActivityResultContracts.PickVisualMedia). تُفك بحجم محدود وتُعاد كتابتها كصورة JPEG دون بيانات الموقع. ترفع إلى كائن جديد خاص بالمستخدم. نخزّن في Firestore عنوان HTTPS للتنزيل الموثّق دون رمز مشاركة. يتحقق التطبيق من العنوان ثم يحمّل الصورة عبر [StorageReference](https://firebase.google.com/docs/storage/android/download-files) بجلسة المالك. تتطابق صيغة العنوان مع [بناء مسار الكائن](https://github.com/firebase/firebase-android-sdk/blob/main/firebase-storage/src/main/java/com/google/firebase/storage/internal/StorageReferenceUri.java) و[طلب محتوى الملف](https://github.com/firebase/firebase-android-sdk/blob/main/firebase-storage/src/main/java/com/google/firebase/storage/network/GetNetworkRequest.java) في SDK.

**السبب** — يتطلب التكليف رابط تنزيل محفوظًا، وتتطلب المواصفة خصوصية الصورة. تنطبق [قواعد المالك والحجم والنوع](https://firebase.google.com/docs/storage/security/rules-conditions) على القراءة الموثّقة. نختبر قراءة العنوان نفسه من المالك وحساب آخر ومن دون تسجيل، في المحاكي ثم في المشروع السحابي. يُعتمد الرابط الجديد بعد نجاح الحفظ فقط.

**البدائل** — ينتج [getDownloadUrl](https://firebase.google.com/docs/reference/android/com/google/firebase/storage/StorageReference) رابط مشاركة طويل الأجل يحمل رمزًا، وقد يكفي تداوله للوصول إلى الصورة. حفظ المسار وحده لا يفي بشرط الرابط. استبدال الملف القديم في مكانه يعرّض الصورة السابقة للضياع عند فشل تحديث الملف الشخصي.

## 6. بيئتا التحقق والتسليم

**القرار** — توجيه نسخة `debug` إلى مشروع `demo-minisocial` الوهمي في خدمات المحاكي الأربع، ونسخة `release` فقط إلى مشروع المساق. نفصل [إعدادات كل نسخة](https://firebase.google.com/docs/android/google-services-plugin-and-file). نختبر صلاحيات القراءة والكتابة بعملاء Android فعليين وحسابات اختبار محلية. لا يحتاج ذلك إلى تطبيق خادم إضافي.

**السبب** — يتيح [مشروع المحاكيات التجريبي](https://firebase.google.com/docs/emulator-suite/connect_rtdb) اختبارات معزولة. نختار Firebase CLI 16.0.1 مع Node.js 22 أو 24 وJDK 25 لعملية المحاكيات وحدها، وفق [شروط التشغيل](https://firebase.google.com/docs/emulator-suite/install_and_configure) و[تغييرات الإصدار 16](https://firebase.google.com/support/release-notes/cli). الطرفية الحالية تستخدم Node.js 20 وJava 17، ولم يُعثر على Firebase CLI ضمن مسارها.

**البدائل** — تشغيل الاختبارات الرافضة في مشروع حي يخلط بيانات التجربة ببيانات العرض. المحاكي وحده لا يثبت جاهزية الملف المسلّم. يشترط [Cloud Storage السحابي خطة Blaze](https://firebase.google.com/docs/storage/faqs-storage-changes-announced-sept-2024) مع فوترة مفعّلة. يلزم مشروع مساق مخوّل قبل التحقق السحابي، ولا نفترض وجوده أو الموافقة على أي تكلفة.
