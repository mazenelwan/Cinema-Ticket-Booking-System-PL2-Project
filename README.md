# Cinema Ticket Booking System

مشروع Java Swing بتصميم MVC، بدون أي مكتبات خارجية. يحتاج **JDK 11 أو أحدث**.

## التشغيل

**Windows:** انقر مرتين على `run.bat`، أو من داخل مجلد المشروع:

```bat
mkdir out
javac -encoding UTF-8 -d out -sourcepath src src\app\Main.java
java -cp out app.Main
```

**Linux / macOS:**

```sh
sh run.sh
```

**IntelliJ IDEA:** افتح المجلد، ثم انقر يميناً على `src` واختر Mark Directory as > Sources Root، وحدد الـ SDK، ثم شغّل `app/Main.java`.

**Eclipse:** أنشئ Java Project (بدون module-info)، وانسخ محتوى `src` إلى `src` الخاص به، ثم Run As > Java Application على `Main`.

**ملف JAR (اختياري، بعد الترجمة):**

```sh
jar --create --file cinema.jar --main-class app.Main -C out .
java -jar cinema.jar
```

**الاختبارات:** `sh test.sh`، أو على Windows بعد الترجمة:

```bat
javac -encoding UTF-8 -cp out -d out test\SystemTest.java
java -cp out SystemTest
```

## حسابات التجربة

| الدور | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Customer | `sara` | `sara123` |

البيانات تُحفظ في `data/cinema.json` داخل المجلد الذي تشغّل منه. مواعيد العروض التجريبية محسوبة من وقت أول تشغيل، فإذا قدمت أو أردت البدء من جديد **أغلق البرنامج واحذف مجلد `data`** (يمسح كل البيانات).

## سيناريو للعرض أمام الدكتور

1. ادخل بـ `sara`، اختر عرض الغد، ثم Select seats وحدد مقعدين، ثم Reserve، ثم ادفع، وستظهر التذاكر.
2. افتح نفس العرض مرة أخرى: المقاعد أصبحت حمراء ولا يمكن حجزها.
3. من My Bookings جرّب Change seat و Cancel booking.
4. للـ Check-in: احجز وادفع للعرض الأول (يبدأ بعد 45 دقيقة من أول تشغيل)، وانسخ رقم التذكرة.
5. ادخل بـ `admin`: تبويب Bookings & Check-in، اكتب رقم التذكرة، وتصبح الحالة `USED`.
6. أضف فيلماً وصالة (اضغط على خلية لعمل ممر)، ثم جدول عرضاً. جرّب موعداً متداخلاً ليظهر الرفض.
7. افتح Reports: الإيرادات، الأفلام الأكثر مبيعاً، الرسوم، وتصدير CSV.

## بنية المشروع

| المجلد | المحتوى |
|---|---|
| `src/app` | `Main` نقطة التشغيل |
| `src/model` | `User` (abstract)، `Admin`، `Customer`، `Movie`، `Hall`، `Show`، `Booking`، `Ticket`، `Payment`، `PaymentMethod` (interface) مع `CashPayment` و `CardPayment`، والـ enums: `Role`، `Permission`، `BookingStatus`، `PaymentStatus` |
| `src/controller` | `AuthManager`، `CinemaManager`، `ShowScheduler`، `BookingManager`، `ReportGenerator`، `AppContext` |
| `src/storage` | `DataStore` (حفظ JSON)، `DemoData` |
| `src/util` | `Json`، `Passwords`، `Formats`، `Check`، `ValidationException` |
| `src/view` | `LoginFrame`، `RegistrationDialog` |
| `src/view/admin` | `AdminDashboard`، `MoviePanel`، `HallPanel`، `ShowPanel`، `CalendarPanel`، `ReportsView`، `BarChart` |
| `src/view/customer` | `CustomerDashboard`، `SeatSelectionView`، `PaymentDialog` |
| `src/view/common` | `Ui`، `Refreshable`، `DashboardFrame`، `ProfilePanel`، `BookingsPanel`، `TicketDialog` |
| `test` | `SystemTest` |

**تدفق MVC:** الـ View تستدعي الـ Controller، والـ Controller يتحقق من الصلاحية والقواعد ثم يعدّل الـ Model ويحفظ عبر `DataStore`، وبعدها تعيد الـ View تحميل البيانات.

## مفاهيم OOP (للمناقشة)

- **الوراثة:** `Admin` و `Customer` يرثان `User`.
- **التجريد:** `User` كلاس abstract، و `PaymentMethod` interface.
- **تعدد الأشكال:** `hasPermission()` و `validate()` و `describe()` يختلف سلوكها حسب النوع.
- **الكبسلة:** الحقول private، و `Hall` يعيد نسخة من مصفوفة المقاعد.

## قواعد العمل

- المقعد يُحجز مرة واحدة لكل عرض، والحجز المتعدد إما ينجح كله أو يفشل كله.
- لا يتداخل عرضان في نفس الصالة، مع 15 دقيقة تنظيف بينهما.
- السعر يثبت وقت الحجز.
- الإلغاء وتغيير المقعد متاحان حتى ساعة قبل العرض، وإلغاء المدفوع يُسجَّل `REFUNDED`.
- الحجز غير المدفوع يُلغى عند بدء العرض.
- الـ Check-in من ساعة قبل العرض حتى نهايته.
- لا يُحذف فيلم أو صالة مرتبطة بعروض، ولا عرض له سجل حجوزات.

## ملاحظات وحدود

- في المخطط دوال مثل `manageMovies()` و `bookTicket()`: هنا تمثل **صلاحية** الدور، والتنفيذ الفعلي في الـ Controllers حتى لا يعتمد الـ Model على المنطق.
- `seatGrid` في `Hall` يحدد أماكن المقاعد الفعلية، أما المحجوز فيُحسب لكل عرض من الحجوزات.
- الدفع بالبطاقة **محاكاة** (16 رقماً، ويُحفظ آخر 4 فقط)، والباركود على التذكرة شكلي.
- المشروع تعليمي لمستخدم واحد على جهاز واحد: ملف JSON وليس قاعدة بيانات.
