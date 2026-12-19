# ৫ সঙ্গী — Android অ্যাপ প্রজেক্ট

Riya · Taniya · Neha · Sona · Mira। কথা বলা (বাংলা), বাংলায় উত্তর শোনা, WhatsApp/YouTube ইত্যাদির শর্টকাট বোতাম।

## APK বানানোর সহজ উপায় (শুধু ফোন লাগবে)
Termux-এ সরাসরি Android build খুব ঝামেলার, তাই Termux দিয়ে কোড GitHub-এ পাঠাও, build করবে GitHub (ফ্রি)।

1. github.com-এ একাউন্ট খোলো। নতুন একটা **খালি** repository বানাও (যেমন নাম: companions)।
2. GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic) → Generate new token।
   Scope: **repo** আর **workflow** টিক দাও। token কপি করে রাখো।
3. zip ফাইলটা ফোনের Download ফোল্ডারে রাখো। Termux খুলে:

```
termux-setup-storage
pkg update -y && pkg install -y git unzip
cd ~ && cp ~/storage/downloads/companions-app.zip . && unzip -o companions-app.zip
cd companions-app
git config --global user.name "Boss"
git config --global user.email "boss@example.com"
git init -b main
git add -A
git commit -m "first"
git remote add origin https://github.com/তোমার-USERNAME/companions.git
git push -u origin main
```
Username চাইলে GitHub username, Password চাইলে **token** দাও।

4. GitHub-এ repo → **Actions** ট্যাব → "Build APK" চলবে (৫–৮ মিনিট)। সবুজ টিক এলে সেই run খোলো → নিচে **Artifacts** → `companions-apk` ডাউনলোড করো।
5. ডাউনলোড হয় zip আকারে। Files অ্যাপ দিয়ে Extract করলে `app-debug.apk` পাবে।
6. APK ট্যাপ করো। "Install unknown apps" অনুমতি চাইলে দাও। Play Protect সতর্কতা দিলে "Install anyway"।

## প্রথমবার খুলে
- মাইকের অনুমতিতে **Allow**।
- 🔑 বোতামে নিজের Anthropic API key বসাও (console.anthropic.com)। key শুধু ফোনে থাকে। প্রতিটি উত্তরে সামান্য খরচ হয়।
- বাংলা কথা শুনতে/বলতে ফোনে Google অ্যাপ আপডেট থাকতে হবে, আর Settings → Text-to-speech-এ Bengali ভয়েস ডাউনলোড করা থাকতে হবে।

## সীমাবদ্ধতা
- অ্যাপ নিজে অন্য অ্যাপ চালায় না, মেসেজ পাঠায় না। শর্টকাট বোতাম অ্যাপ খুলে দেয়, পাঠানো তোমার হাতে।
- এই কোড কম্পাইল করে আমি পরীক্ষা করতে পারিনি। build-এ error এলে Actions-এর লগের লাল অংশ কপি করে আমাকে পাঠাও।
