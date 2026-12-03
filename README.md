# জনসাথী BD (Jonosathi BD)

**ট্যাগলাইন:** "জনগণের প্রয়োজনে, সবসময় পাশে"  
**প্রতিষ্ঠাতা ও নির্মাতা:** MD Ridowan Hossain

---

## ১. পরিচিতি
**জনসাথী BD** বাংলাদেশের সাধারণ মানুষের দৈনন্দিন নাগরিক সেবা, চাকরি ও সিভি তৈরি, স্বাস্থ্যসেবা, স্থানীয় টেকনিশিয়ান, শিক্ষা ও পরীক্ষার প্রস্তুতি, বাজার তথ্য, মানচিত্র দিকনির্দেশনা এবং বাংলা **Gemini AI** সহায়তাকে এক প্ল্যাটফর্মে নিয়ে আসা একটি পূর্ণাঙ্গ Android (Kotlin + Jetpack Compose) সুপার অ্যাপ।

- **ডিফল্ট ভাষা:** বাংলা (ইংরেজি পরিবর্তনের সুবিধা সহ)
- **থিম:** নীল, সাদা এবং সবুজের সমন্বয়ে লাইট ও ডার্ক মোড
- **ডাটাবেস ও অথেনটিকেশন:** Firebase Authentication (Google Sign-In via Credential Manager) + Cloud Firestore (`ai-studio-android-bd-87e4cbd3-d509-4713-ab9f-fad13f442578`)
- **AI ইঞ্জিন:** Firebase AI Logic (`gemini-3.8-flash`) + Firebase App Check (ক্লায়েন্ট কোডে কোনো API কী রাখা হয়নি)

---

## ২. মূল ফোল্ডার কাঠামো
- `app/src/main/java/com/example/MainActivity.kt` — App Check ও Auth গেটিংসহ মূল অ্যাপ এন্ট্রি
- `app/src/main/java/com/example/core/` — App Check হেল্পার, Firestore এরর হ্যান্ডলার, DataStore ভাষা/থিম ও বাংলা/ইংরেজি স্ট্রিং
- `app/src/main/java/com/example/data/` — Firestore মডেল, Credential Manager অথ, এবং `JonosathiRepository`
- `app/src/main/java/com/example/ai/` — `GeminiAiService` (বাংলা চ্যাট, সিভি, ইন্টারভিউ, স্টাডি, ডকুমেন্ট সামারি ও AI ফাইল ইমপোর্ট)
- `app/src/main/java/com/example/viewmodel/` — `MainViewModel`
- `app/src/main/java/com/example/ui/screens/` — Auth, Home, ServicesHub, AiAssistant, Search & Profile, ও Private Admin Panel
- `firestore.rules` ও `firebase-blueprint.json` — জিরো-ট্রাস্ট Firestore নিরাপত্তা নিয়ম ও ডাটাবেস স্কিমা
- `firestore.test.js` — Firestore নিরাপত্তা নিয়ম যাচাইয়ের ইউনিট টেস্ট

---

## ৩. প্রাইভেট অ্যাডমিন প্যানেল ও নিরাপত্তা
- অ্যাডমিন অ্যাক্সেস কেবল অনুমোদিত প্রতিষ্ঠাতা অ্যাকাউন্ট অথবা `/admins/{uid}` ডকুমেন্টধারী অ্যাডমিনদের জন্য সংরক্ষিত।
- সাধারণ ব্যবহারকারীরা কখনোই অ্যাডমিন প্যানেল বা ড্রাফট/অডিট লগ দেখতে বা পরিবর্তন করতে পারবেন না (সার্ভার-সাইড `firestore.rules` দ্বারা সুরক্ষিত)।
- **AI স্মার্ট ফাইল আমদানি:** অ্যাডমিন প্যানেল থেকে CSV, JSON, TXT, PDF, XLSX বা ছবি আপলোড করলে Gemini AI সেগুলো বিশ্লেষণ করে ক্যাটাগরি, ডুপ্লিকেট এবং অসম্পূর্ণ তথ্য চিহ্নিত করে প্রিভিউ দেখায়। অ্যাডমিনের অনুমোদন ছাড়া কোনো তথ্য প্রকাশিত হয় না।
- **রোলব্যাক ও সংস্করণ ইতিহাস:** প্রতিটি কনটেন্ট আপডেটের আগে সংস্করণ সংরক্ষিত হয়, যাতে প্রয়োজনে এক ক্লিকে আগের সংস্করণে ফেরা যায়।

---

## ৪. Android APK বিল্ড ও GitHub Actions নির্দেশনা
১. এই প্রজেক্টে `.github/workflows/build-apk.yml` যুক্ত করা হয়েছে। কোড GitHub-এ push করার সাথে সাথেই GitHub Actions স্বয়ংক্রিয়ভাবে Android APK তৈরি করবে।
২. GitHub-এ আপনার রেপোজিটরির **Actions** ট্যাবে গিয়ে **Build Jonosathi BD Android APK** সিলেক্ট করুন (প্রয়োজনে **Run workflow** চাপুন) এবং রান শেষ হলে নিচের **Artifacts -> jonosathi-bd-debug-apk** থেকে সরাসরি `.apk` ডাউনলোড করুন।
৩. লোকাল টার্মিনাল থেকে ডিবাগ APK তৈরি করতে:
```bash
gradle :app:assembleDebug
```
৪. রিলিজ APK/AAB তৈরি করতে:
```bash
gradle :app:assembleRelease
```
(রিলিজ কীস্টোর পাসওয়ার্ড এনভায়রনমেন্ট ভ্যারিয়েবল `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD` হিসেবে সেট করতে হবে।)

---

## ৫. টেস্টিং ও ডিপ্লয়মেন্ট নির্দেশনা
- **Firestore Security Rules পরীক্ষা (Emulator):**
```bash
FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
```
- **Kotlin কম্পাইলেশন যাচাই:**
```bash
gradle :app:compileDebugKotlin
```
- **ব্যাকআপ ও রিকভারি:** অ্যাডমিন প্যানেলের `ড্যাশবোর্ড -> ব্যাকআপ JSON তৈরি ও কপি করুন` বোতামের মাধ্যমে যেকোনো সময় প্রকাশিত তালিকা, ব্যানার ও কনফিগারেশনের JSON ব্যাকআপ নেওয়া যায়।
