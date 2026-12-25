# JM Pleyar — Android starter project

এই প্রজেক্টটি Kotlin + Android Media3 দিয়ে তৈরি একটি প্রাথমিক Native Android Player।

## Build
GitHub repository-তে এই ফাইলগুলো upload করুন। তারপর Actions > Build JM Pleyar APK > Run workflow চাপুন।
Build সফল হলে Artifacts থেকে `JM-Pleyar-APK` ZIP ডাউনলোড করে extract করুন।

## Floating permission
অ্যাপ খুলে ভিডিও/অডিও নির্বাচন করুন। তারপর Floating Panel চাপুন। Android Settings-এ গিয়ে JM Pleyar-এর
"Display over other apps" অনুমতি Allow করুন। আবার অ্যাপে ফিরে Floating Panel চালু করুন।

## বর্তমান সীমাবদ্ধতা
- এটি starter build; PiP, notification transport controls, audio-only floating card ও polished media library পরের iteration-এ যোগ করতে হবে।
- Export বাটন নির্বাচিত আসল ফাইল কপি করে; এটি MP3 conversion করে না।
- Overlay window Android version ও manufacturer-এর restrictions অনুযায়ী আচরণ করতে পারে।
- Debug APK পরীক্ষার জন্য; Play Store release-এর আগে signed release build ও পরীক্ষা প্রয়োজন।
