(() => {
  "use strict";

  // Default GitHub repository used for resolving the latest APK release.
  const DEFAULT_REPO = "hamza286ll-ai/VetLink-";
  const RELEASE_TAG = "latest-apk";
  const DEFAULT_APK_NAME = "app-debug.apk";

  const I18N = {
    ar: {
      pageTitle: "تحميل تطبيق VetLink — الرعاية البيطرية في ولاية الخرطوم",
      langSwitch: "EN",
      topStrip: "تغطي ولاية الخرطوم كاملة · المحليات السبع · رابط تحميل رسمي مباشر",
      navDownload: "التحميل",
      navInstall: "طريقة التثبيت",
      navFeatures: "المميزات",
      navFaq: "الأسئلة الشائعة",
      navCta: "تحميل APK",
      eyebrow: "رعاية بيطرية، بروح أقرب",
      heroLine1: "لأن العناية بهم",
      heroLine2: "تستحق أن تكون أسهل.",
      heroDesc:
        "ثبّت أحدث نسخة رسمية من تطبيق VetLink مباشرة على هاتفك الأندرويد بدون إعلانات أو روابط وسيطة. يتم رفع التحديثات هنا تلقائيًا فور صدور كل نسخة جديدة.",
      badgeVerified: "رسمي وآمن",
      statVersion: "الإصدار",
      statSize: "الحجم",
      statUpdated: "آخر تحديث",
      downloadCta: "تحميل التطبيق مجانًا (APK)",
      downloadChecking: "جارٍ التحقق من أحدث نسخة...",
      downloadReadySub: (size, build) => {
        const parts = [];
        if (size) parts.push(`الحجم: ${size}`);
        if (build) parts.push(`بناء #${build}`);
        parts.push("تنزيل مباشر بدون إعلانات");
        return parts.join(" · ");
      },
      downloadUnavailable: "الرابط سيكون جاهزًا فور اكتمال أول بناء على GitHub",
      copyLink: "نسخ الرابط",
      shareWhatsapp: "مشاركة واتساب",
      shareNative: "مشاركة",
      copy: "نسخ",
      artCaption: "للحيوانات الأليفة وللمزارع والماشية",
      changelogTag: "تحديث تلقائي مباشر",
      releaseNotesDefault:
        "تُبنى هذه الصفحة وتُحدّث تلقائيًا مع كل نسخة جديدة من تطبيق VetLink، لتجد دائمًا أحدث ملف APK جاهزًا للتثبيت بنفس الرابط الثابت.",
      viewOnGithub: "عرض سجل الإصدارات على GitHub",
      downloadsLabel: (n) => `عدد التحميلات: ${n}`,
      installTitle: "طريقة التثبيت في 3 خطوات بسيطة",
      installSubtitle: "يعمل على هواتف أندرويد 7.0 والأحدث",
      step1Title: "حمّل ملف التطبيق",
      step1Desc: "اضغط على زر «تحميل التطبيق مجانًا (APK)» بالأعلى وانتظر اكتمال التنزيل على هاتفك.",
      step2Title: "اسمح بالتثبيت وافتح الملف",
      step2Desc:
        "اضغط على الملف الذي تم تنزيله. إذا طلب النظام السماح بالتثبيت من المتصفح أو مدير الملفات، فعّل الخيار ثم اضغط «تثبيت».",
      step3Title: "ابدأ استخدام VetLink",
      step3Desc:
        "افتح التطبيق وسجّل الدخول بحساب Google لحفظ ملفات حيواناتك وسجل الفحوصات بأمان، وستصلك التحديثات الجديدة من نفس هذه الصفحة.",
      localitiesTitle: "محليات ولاية الخرطوم (7 محليات)",
      localitiesSubtitle: "تغطية واضحة ومباشرة في متناولك",
      pillar1Title: "وضوح وثقة",
      pillar1Desc: "معلومات دقيقة وتوثيق رسمي بلا مبالغة",
      pillar2Title: "لكل حيوان",
      pillar2Desc: "من الرفيق الأليف إلى القطيع والمزارع",
      pillar3Title: "تغطي ولاية الخرطوم",
      pillar3Desc: "جميع المحليات السبع في متناولك",
      pillar4Title: "تحديث تلقائي مباشر",
      pillar4Desc: "نفس الرابط الثابت يعرض دائمًا أحدث نسخة APK",
      featuresTitle: "أبرز مميزات VetLink",
      featuresSubtitle: "كل ما تحتاجه لرعاية حيواناتك في مكان واحد",
      feat1Title: "استشارة أونلاين برسالة",
      feat1Desc: "تواصل مع طبيب بيطري موثق بالرسائل والصور عن بُعد دون الحاجة لقدوم الطبيب.",
      feat2Title: "فحص ذكي للشهادات والإشعارات",
      feat2Desc: "تحقق مبدئي بالذكاء الاصطناعي من شهادات الأطباء وإشعارات الدفع مع مراجعة الإدارة.",
      feat3Title: "تتبع المسار بخريطة قمر صناعي",
      feat3Desc: "تابع موقع الطبيب والمسافة المتبقية عبر خرائط الشوارع والقمر الصناعي بدقة.",
      feat4Title: "ملف حيواناتي وسجل الفحوصات",
      feat4Desc: "احفظ بيانات كل حيوان أو قطيع وتطعيماته وفحوصاته بأمان داخل حسابك الشخصي.",
      feat5Title: "طوارئ بيطرية عاجلة",
      feat5Desc: "اعثر على أقرب طبيب بيطري موثق ومتصل فورًا داخل ولاية الخرطوم للحالات العاجلة.",
      feat6Title: "تسعير عادل وحسابات رسمية",
      feat6Desc: "حدود سعرية عادلة ومعلنة مسبقًا مع إمكانية إرفاق إشعار التحويل ومراجعته داخل التطبيق.",
      faqTitle: "الأسئلة الشائعة",
      faqSubtitle: "كل ما قد تحتاج معرفته قبل التثبيت أو التحديث",
      faq1Q: "كيف أحصل على التحديثات الجديدة؟",
      faq1A:
        "في كل مرة يصدر فيها تحديث جديد لتطبيق VetLink، يتم بناؤه ورفعه تلقائيًا إلى هذه الصفحة بنفس الرابط. كل ما عليك هو زيارة الصفحة والضغط على زر التحميل وتثبيت الملف فوق النسخة السابقة.",
      faq2Q: "هل ستُحذف بياناتي أو حيواناتي عند التحديث؟",
      faq2A:
        "لا، لأن جميع نسخ التطبيق تُوقَّع بنفس المفتاح الرسمي وتُحفظ بياناتك وملفات حيواناتك وسجل الفحوصات بأمان داخل حسابك في Google وFirebase.",
      faq3Q: "لماذا يظهر تحذير «قد يكون هذا الملف ضارًا» عند تنزيل APK؟",
      faq3A:
        "هذه رسالة تلقائية من نظام Android ومتصفحات الويب لأي ملف APK يتم تنزيله خارج متجر Google Play. ملف VetLink الرسمي موقّع وآمن، ويمكنك مطابقة بصمة SHA-256 المعروضة أسفل زر التحميل.",
      faq4Q: "ماذا أفعل إذا ظهرت رسالة «التطبيق غير مثبت»؟",
      faq4A:
        "تأكد من وجود مساحة فارغة كافية على الهاتف، وأن نظامك Android 7.0 أو أحدث. إذا كنت قد ثبّتَّ نسخة تجريبية قديمة بمفتاح مختلف سابقًا، احذفها أولًا ثم ثبّت هذه النسخة الجديدة.",
      bottomCtaTitle: "جاهز لتجربة VetLink على هاتفك؟",
      bottomCtaDesc: "حمّل النسخة الرسمية المحدّثة الآن وشارك الرابط مع أصدقائك ومربي الحيوانات في ولاية الخرطوم.",
      bottomCtaBtn: "الذهاب لزر التحميل",
      privacyLink: "سياسة الخصوصية",
      contactLink: "تواصل مع الإدارة",
      footerLocations: "ولاية الخرطوم: الخرطوم · أم درمان · بحري · شرق النيل · كرري · أمبدة · جبل أولياء",
      footerCopyright: "© 2026 VetLink — جميع الحقوق محفوظة",
      privacyTitle: "سياسة الخصوصية",
      privacyBody1:
        "يحترم تطبيق VetLink خصوصيتك بالكامل. تُحفظ بيانات حيواناتك وسجل الفحوصات وإشعارات الدفع بشكل خاص وآمن داخل Firebase Firestore عبر تسجيل الدخول بحساب Google، ولا يتم بيع بياناتك أو مشاركتها مع أي جهة إعلانية.",
      privacyBody2:
        "يُستخدم الموقع الجغرافي فقط عند ضغطك صراحةً على تحديد موقعك للعثور على أقرب محلية أو طبيب، كما يعتمد التطبيق على منتقي الصور والمستندات الآمن دون طلب صلاحيات وصول شاملة لملفاتك. للاستفسارات أو طلب حذف البيانات: hamza286ll@gmail.com",
      toastCopied: "تم نسخ رابط صفحة التحميل",
      toastHashCopied: "تم نسخ بصمة SHA-256",
      toastStarted: "بدأ تحميل أحدث نسخة من VetLink...",
      pendingSetupNote:
        "هذه الصفحة جاهزة للنشر التلقائي: عند رفع المشروع إلى GitHub وتفعيل GitHub Pages، سيُنشأ ملف APK ويُحدّث رابط التحميل وبيانات الإصدار تلقائيًا بعد كل تحديث.",
      gsiReady: "Google Sign-In جاهز",
      gsiMissing: "Google Sign-In يحتاج تهيئة",
      shareText: (url) => `حمّل أحدث نسخة من تطبيق VetLink للرعاية البيطرية في ولاية الخرطوم:\n${url}`,
    },
    en: {
      pageTitle: "Download VetLink — Veterinary Care in Khartoum State",
      langSwitch: "عربي",
      topStrip: "Covering all 7 Khartoum State localities · Direct official APK link",
      navDownload: "Download",
      navInstall: "How to Install",
      navFeatures: "Features",
      navFaq: "FAQ",
      navCta: "Download APK",
      eyebrow: "Veterinary care, closer to you",
      heroLine1: "Because caring for them",
      heroLine2: "deserves to be easier.",
      heroDesc:
        "Install the latest official VetLink Android APK directly with no ads or middleman links. Updates are uploaded here automatically after every new build.",
      badgeVerified: "Official & Signed",
      statVersion: "Version",
      statSize: "Size",
      statUpdated: "Updated",
      downloadCta: "Download App Free (APK)",
      downloadChecking: "Checking latest release...",
      downloadReadySub: (size, build) => {
        const parts = [];
        if (size) parts.push(`Size: ${size}`);
        if (build) parts.push(`Build #${build}`);
        parts.push("Direct download · No ads");
        return parts.join(" · ");
      },
      downloadUnavailable: "Download will appear right after the first GitHub build",
      copyLink: "Copy Link",
      shareWhatsapp: "WhatsApp",
      shareNative: "Share",
      copy: "Copy",
      artCaption: "For pets, farms & livestock",
      changelogTag: "Auto-Updated Release",
      releaseNotesDefault:
        "This page updates automatically with every new VetLink build, so you always find the latest APK ready to install at the same permanent link.",
      viewOnGithub: "View Releases on GitHub",
      downloadsLabel: (n) => `Downloads: ${n}`,
      installTitle: "Install in 3 Simple Steps",
      installSubtitle: "Requires Android 7.0 or newer",
      step1Title: "Download the APK",
      step1Desc: "Tap “Download App Free (APK)” above and wait for the file to finish downloading.",
      step2Title: "Allow Install & Open File",
      step2Desc:
        "Tap the downloaded file. If prompted, allow installing from your browser or file manager, then tap Install.",
      step3Title: "Start Using VetLink",
      step3Desc:
        "Open VetLink and sign in with Google to save your animal profiles safely. Return to this same link anytime for new updates.",
      localitiesTitle: "Khartoum State Localities (7)",
      localitiesSubtitle: "Clear local coverage right in your pocket",
      pillar1Title: "Clarity & Trust",
      pillar1Desc: "Verified listings and honest information",
      pillar2Title: "For Every Animal",
      pillar2Desc: "From family pets to livestock herds",
      pillar3Title: "All Khartoum State",
      pillar3Desc: "All seven localities within reach",
      pillar4Title: "Automatic Updates",
      pillar4Desc: "The same permanent link always serves the newest APK",
      featuresTitle: "Key VetLink Features",
      featuresSubtitle: "Everything you need for animal care in one app",
      feat1Title: "Online Message Consultations",
      feat1Desc: "Message verified vets with photos remotely — no clinic trip required.",
      feat2Title: "AI Certificate & Receipt Checks",
      feat2Desc: "Preliminary AI verification for vet licenses and payment receipts with admin review.",
      feat3Title: "Satellite Route Tracking",
      feat3Desc: "Track arrival distance and route over street and satellite maps.",
      feat4Title: "Private Animal Profiles",
      feat4Desc: "Save each animal or herd’s checkups and vaccines securely in your account.",
      feat5Title: "Urgent Emergency Dispatch",
      feat5Desc: "Match the nearest online verified veterinarian across Khartoum State.",
      feat6Title: "Fair Capped Pricing",
      feat6Desc: "Clear SDG price caps and direct receipt upload reviewed inside the app.",
      faqTitle: "Frequently Asked Questions",
      faqSubtitle: "Helpful answers before installing or updating",
      faq1Q: "How do I get future updates?",
      faq1A:
        "Every time a new VetLink version is pushed, it builds and publishes automatically to this exact page. Just tap Download again and install over the previous version.",
      faq2Q: "Will updating delete my animals or account?",
      faq2A:
        "No. Every APK is signed with the same official keystore, and your animal profiles and checkup logs are stored safely in your Google/Firebase account.",
      faq3Q: "Why does Android warn “File might be harmful”?",
      faq3A:
        "Android shows this standard warning for any APK downloaded outside Google Play. VetLink builds are signed automatically, and you can compare the SHA-256 fingerprint shown below the download button.",
      faq4Q: "What if I see “App not installed”?",
      faq4A:
        "Make sure you have enough free storage and Android 7.0+. If you previously installed an older test build signed with a different key, uninstall it first before installing this update.",
      bottomCtaTitle: "Ready to install VetLink?",
      bottomCtaDesc: "Download the latest official release now and share this permanent link with fellow animal owners.",
      bottomCtaBtn: "Go to Download",
      privacyLink: "Privacy Policy",
      contactLink: "Contact Admin",
      footerLocations: "Khartoum State: Khartoum · Omdurman · Bahri · East Nile · Karari · Ombada · Jabal Awliya",
      footerCopyright: "© 2026 VetLink — All rights reserved",
      privacyTitle: "Privacy Policy",
      privacyBody1:
        "VetLink respects your privacy. Animal profiles, checkup logs, and payment receipts are stored privately in Firebase Firestore under your Google account and are never sold or shared with ad networks.",
      privacyBody2:
        "Location is used only when you explicitly request detection to find nearby localities or vets. Document and image uploads use Android’s secure system picker without broad storage permissions. Contact: hamza286ll@gmail.com",
      toastCopied: "Download page link copied",
      toastHashCopied: "SHA-256 fingerprint copied",
      toastStarted: "Downloading the latest VetLink APK...",
      pendingSetupNote:
        "This portal is ready for automatic updates: once pushed to GitHub with GitHub Pages enabled, every build updates the APK link and version info automatically.",
      gsiReady: "Google Sign-In Ready",
      gsiMissing: "Google Sign-In Pending Config",
      shareText: (url) => `Download the latest VetLink veterinary app for Khartoum State:\n${url}`,
    },
  };

  let currentLang = "ar";
  let releaseState = {
    versionName: "1.0",
    buildNumber: 0,
    sizeLabel: "",
    sizeBytes: 0,
    updatedAt: "",
    apkFileName: "VetLink-latest.apk",
    downloadUrl: "",
    releasesPageUrl: "",
    sha256: "",
    releaseNotes: "",
    downloadCount: 0,
    gsiStatus: "PENDING",
    minAndroid: "Android 7.0+",
  };

  const $ = (id) => document.getElementById(id);

  function safeHttpsUrl(url) {
    if (!url || typeof url !== "string") return "";
    const trimmed = url.trim();
    if (trimmed.startsWith("https://")) return trimmed;
    if (trimmed.startsWith("./") || trimmed.startsWith("/")) return trimmed;
    return "";
  }

  function formatBytes(bytes) {
    const num = Number(bytes);
    if (!Number.isFinite(num) || num <= 0) return "";
    const mb = num / (1024 * 1024);
    return `${mb.toFixed(1)} MB`;
  }

  function formatDate(iso) {
    if (!iso) return "—";
    const date = new Date(iso);
    if (Number.isNaN(date.getTime())) return "—";
    return date.toLocaleDateString(currentLang === "ar" ? "ar-SD" : "en-US", {
      year: "numeric",
      month: "short",
      day: "numeric",
    });
  }

  function detectGitHubRepo() {
    const params = new URLSearchParams(window.location.search);
    const paramRepo = params.get("repo");
    if (paramRepo && /^[A-Za-z0-9_.-]+\/[A-Za-z0-9_.-]+$/.test(paramRepo)) {
      return paramRepo;
    }
    const host = window.location.hostname || "";
    if (host.endsWith(".github.io")) {
      const owner = host.slice(0, -".github.io".length);
      const segments = window.location.pathname.split("/").filter(Boolean);
      const repo = segments[0] || `${owner}.github.io`;
      if (owner && repo) return `${owner}/${repo}`;
    }
    return DEFAULT_REPO;
  }

  function showToast(message) {
    const toast = $("toast");
    if (!toast) return;
    toast.textContent = message;
    toast.classList.add("is-show");
    clearTimeout(showToast._timer);
    showToast._timer = setTimeout(() => toast.classList.remove("is-show"), 2600);
  }

  function renderRelease() {
    const t = I18N[currentLang];
    const verText = releaseState.buildNumber > 0
      ? `v${releaseState.versionName} (#${releaseState.buildNumber})`
      : `v${releaseState.versionName || "1.0"}`;
    const sizeText = releaseState.sizeLabel || formatBytes(releaseState.sizeBytes) || "—";

    $("fileName").textContent = releaseState.apkFileName || "VetLink-latest.apk";
    $("statVersion").textContent = verText;
    $("statSize").textContent = sizeText;
    $("statUpdated").textContent = formatDate(releaseState.updatedAt);
    $("minAndroidBadge").textContent = releaseState.minAndroid || "Android 7.0+";

    const gsiBadge = $("gsiBadge");
    if (releaseState.gsiStatus === "READY") {
      gsiBadge.hidden = false;
      gsiBadge.className = "mini-badge mini-badge--safe";
      gsiBadge.textContent = t.gsiReady;
    } else if (releaseState.gsiStatus === "MISSING") {
      gsiBadge.hidden = false;
      gsiBadge.className = "mini-badge mini-badge--warn";
      gsiBadge.textContent = t.gsiMissing;
    } else {
      gsiBadge.hidden = true;
    }

    const downloadBtn = $("downloadBtn");
    const downloadBtnSub = $("downloadBtnSub");
    const statusNote = $("statusNote");
    const statusNoteText = $("statusNoteText");
    const safeUrl = safeHttpsUrl(releaseState.downloadUrl);

    if (safeUrl) {
      downloadBtn.href = safeUrl;
      downloadBtn.classList.remove("is-disabled");
      downloadBtn.setAttribute("download", "");
      downloadBtnSub.textContent = t.downloadReadySub(
        sizeText === "—" ? "" : sizeText,
        releaseState.buildNumber > 0 ? releaseState.buildNumber : ""
      );
      statusNote.hidden = true;
    } else {
      downloadBtn.href = "#download";
      downloadBtn.classList.add("is-disabled");
      downloadBtn.removeAttribute("download");
      downloadBtnSub.textContent = t.downloadUnavailable;
      statusNote.hidden = false;
      statusNote.classList.add("is-warn");
      statusNoteText.textContent = t.pendingSetupNote;
    }

    const notesEl = $("releaseNotesText");
    notesEl.textContent = releaseState.releaseNotes || t.releaseNotesDefault;

    const dlCount = $("downloadsCount");
    if (releaseState.downloadCount > 0) {
      dlCount.hidden = false;
      dlCount.textContent = t.downloadsLabel(releaseState.downloadCount);
    } else {
      dlCount.hidden = true;
    }

    const ghLink = $("githubReleaseLink");
    const safeGh = safeHttpsUrl(releaseState.releasesPageUrl);
    if (safeGh) {
      ghLink.hidden = false;
      ghLink.href = safeGh;
    } else {
      ghLink.hidden = true;
    }

    const hashRow = $("hashRow");
    if (releaseState.sha256) {
      hashRow.hidden = false;
      $("shaValue").textContent = releaseState.sha256;
    } else {
      hashRow.hidden = true;
    }

    const pageUrl = window.location.href.split("#")[0];
    $("whatsappBtn").href = `https://wa.me/?text=${encodeURIComponent(t.shareText(pageUrl))}`;
  }

  function applyLanguage(lang) {
    currentLang = lang === "en" ? "en" : "ar";
    const t = I18N[currentLang];
    document.documentElement.lang = currentLang;
    document.documentElement.dir = currentLang === "ar" ? "rtl" : "ltr";
    document.title = t.pageTitle;
    $("langLabel").textContent = t.langSwitch;

    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      if (typeof t[key] === "string") {
        el.textContent = t[key];
      }
    });

    document.querySelectorAll("#localitiesList .locality-pill").forEach((pill) => {
      const label = pill.getAttribute(currentLang === "ar" ? "data-ar" : "data-en");
      if (label) pill.textContent = label;
    });

    try {
      localStorage.setItem("vetlink_web_lang", currentLang);
    } catch (_) {
      // ignore storage errors
    }

    renderRelease();
  }

  async function fetchJsonWithTimeout(url, ms = 6000) {
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), ms);
    try {
      const res = await fetch(url, { signal: controller.signal, cache: "no-store" });
      if (!res.ok) return null;
      return await res.json();
    } catch (_) {
      return null;
    } finally {
      clearTimeout(timer);
    }
  }

  async function loadLatestReleaseInfo() {
    // 1. Local version.json generated automatically by GitHub Actions on every build
    const localMeta = await fetchJsonWithTimeout("./version.json");
    if (localMeta) {
      releaseState.versionName = localMeta.versionName || releaseState.versionName;
      releaseState.buildNumber = Number(localMeta.buildNumber) || 0;
      releaseState.sizeBytes = Number(localMeta.sizeBytes) || 0;
      releaseState.sizeLabel = localMeta.sizeLabel || "";
      releaseState.updatedAt = localMeta.updatedAt || "";
      releaseState.apkFileName = localMeta.apkFileName || releaseState.apkFileName;
      releaseState.downloadUrl = safeHttpsUrl(localMeta.apkDownloadUrl);
      releaseState.releasesPageUrl = safeHttpsUrl(localMeta.releasesPageUrl);
      releaseState.sha256 = localMeta.sha256 || "";
      releaseState.releaseNotes = localMeta.releaseNotes || "";
      releaseState.gsiStatus = localMeta.gsiStatus || "PENDING";
      releaseState.minAndroid = localMeta.minAndroid || "Android 7.0+";
    }

    // 2. Live enrichment from GitHub Releases API when hosted on GitHub Pages
    const repo = (localMeta && localMeta.repo) || detectGitHubRepo();
    if (repo) {
      if (!releaseState.downloadUrl) {
        releaseState.downloadUrl = `https://github.com/${repo}/releases/download/${RELEASE_TAG}/${DEFAULT_APK_NAME}`;
      }
      if (!releaseState.releasesPageUrl) {
        releaseState.releasesPageUrl = `https://github.com/${repo}/releases/tag/${RELEASE_TAG}`;
      }

      const apiRelease = await fetchJsonWithTimeout(
        `https://api.github.com/repos/${repo}/releases/tags/${RELEASE_TAG}`
      );
      if (apiRelease && Array.isArray(apiRelease.assets)) {
        const apkAsset = apiRelease.assets.find((a) =>
          typeof a.name === "string" && a.name.toLowerCase().endsWith(".apk")
        );
        if (apkAsset) {
          releaseState.apkFileName = apkAsset.name;
          releaseState.downloadUrl = safeHttpsUrl(apkAsset.browser_download_url) || releaseState.downloadUrl;
          releaseState.sizeBytes = Number(apkAsset.size) || releaseState.sizeBytes;
          releaseState.sizeLabel = formatBytes(releaseState.sizeBytes) || releaseState.sizeLabel;
          releaseState.updatedAt = apkAsset.updated_at || apiRelease.published_at || releaseState.updatedAt;
          releaseState.downloadCount = Number(apkAsset.download_count) || 0;
        }
        if (apiRelease.html_url) {
          releaseState.releasesPageUrl = safeHttpsUrl(apiRelease.html_url) || releaseState.releasesPageUrl;
        }
        if (apiRelease.body && !releaseState.releaseNotes) {
          releaseState.releaseNotes = apiRelease.body;
        }
      }
    }

    renderRelease();
  }

  function setupInteractions() {
    $("langToggle").addEventListener("click", () => {
      applyLanguage(currentLang === "ar" ? "en" : "ar");
    });

    $("downloadBtn").addEventListener("click", (e) => {
      if ($("downloadBtn").classList.contains("is-disabled")) {
        e.preventDefault();
        showToast(I18N[currentLang].downloadUnavailable);
        return;
      }
      showToast(I18N[currentLang].toastStarted);
    });

    $("copyLinkBtn").addEventListener("click", async () => {
      const url = window.location.href.split("#")[0];
      try {
        await navigator.clipboard.writeText(url);
        showToast(I18N[currentLang].toastCopied);
      } catch (_) {
        showToast(url);
      }
    });

    $("copyHashBtn").addEventListener("click", async () => {
      const hash = releaseState.sha256;
      if (!hash) return;
      try {
        await navigator.clipboard.writeText(hash);
        showToast(I18N[currentLang].toastHashCopied);
      } catch (_) {
        showToast(hash);
      }
    });

    $("shareBtn").addEventListener("click", async () => {
      const url = window.location.href.split("#")[0];
      const text = I18N[currentLang].shareText(url);
      if (navigator.share) {
        try {
          await navigator.share({ title: "VetLink APK", text, url });
          return;
        } catch (_) {
          // user cancelled or unavailable — fall back to copy
        }
      }
      try {
        await navigator.clipboard.writeText(url);
        showToast(I18N[currentLang].toastCopied);
      } catch (_) {
        showToast(url);
      }
    });

    // FAQ Accordion
    document.querySelectorAll(".faq-item").forEach((item) => {
      const btn = item.querySelector(".faq-q");
      const panel = item.querySelector(".faq-a");
      if (item.classList.contains("is-open")) {
        panel.style.maxHeight = `${panel.scrollHeight + 24}px`;
      }
      btn.addEventListener("click", () => {
        const open = item.classList.toggle("is-open");
        panel.style.maxHeight = open ? `${panel.scrollHeight + 24}px` : "0px";
      });
    });

    // Privacy modal
    const modal = $("privacyModal");
    $("openPrivacyBtn").addEventListener("click", () => modal.classList.add("is-open"));
    $("closePrivacyBtn").addEventListener("click", () => modal.classList.remove("is-open"));
    modal.addEventListener("click", (e) => {
      if (e.target === modal) modal.classList.remove("is-open");
    });
    document.addEventListener("keydown", (e) => {
      if (e.key === "Escape") modal.classList.remove("is-open");
    });

    // Scroll reveal
    const reveals = document.querySelectorAll(".reveal");
    if ("IntersectionObserver" in window) {
      const observer = new IntersectionObserver(
        (entries) => {
          entries.forEach((entry) => {
            if (entry.isIntersecting) {
              entry.target.classList.add("is-visible");
              observer.unobserve(entry.target);
            }
          });
        },
        { threshold: 0.12 }
      );
      reveals.forEach((el) => observer.observe(el));
    } else {
      reveals.forEach((el) => el.classList.add("is-visible"));
    }
  }

  let initialLang = "ar";
  try {
    const saved = localStorage.getItem("vetlink_web_lang");
    if (saved === "en" || saved === "ar") initialLang = saved;
  } catch (_) {
    // ignore
  }

  setupInteractions();
  applyLanguage(initialLang);
  loadLatestReleaseInfo();
})();
