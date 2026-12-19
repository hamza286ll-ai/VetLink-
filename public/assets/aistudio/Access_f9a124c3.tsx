import { useState } from "react";
import { Link, useLocation, useRoute } from "wouter";
import { ArrowLeft, HeartPulse, PawPrint, Stethoscope } from "lucide-react";
import { SiteLayout } from "@/components/SiteLayout";
import { startLogin } from "@/const";
import { trpc } from "@/lib/trpc";
import { useAuth } from "@/_core/hooks/useAuth";

type AccountType = "owner" | "provider";

export default function Access() {
  const [, loginParams] = useRoute("/login/:accountType");
  const [, registerParams] = useRoute("/register/:accountType");
  const accountType = ((loginParams?.accountType ?? registerParams?.accountType) === "provider" ? "provider" : "owner") as AccountType;
  const isRegister = Boolean(registerParams);
  const auth = useAuth();
  const [location, setLocation] = useLocation();
  const [message, setMessage] = useState("");
  const mine = trpc.accounts.mine.useQuery(undefined, { enabled: auth.isAuthenticated, retry: false });
  const choose = trpc.accounts.chooseType.useMutation({
    onSuccess: (_, input) => setLocation(input.accountType === "provider" ? "/provider/dashboard" : "/dashboard"),
    onError: (error) => setMessage(error.message),
  });
  const roleLabel = accountType === "owner" ? "صاحب حيوان" : "مقدم خدمة بيطرية";
  const AuthIcon = accountType === "owner" ? PawPrint : Stethoscope;

  function continueWithAccount() {
    choose.mutate({ accountType });
  }
  function signIn() {
    try {
      startLogin(location);
    } catch {
      setMessage("تعذّر بدء تسجيل الدخول. حاول مرة أخرى أو تحقق من إعدادات المصادقة.");
    }
  }

  return (
    <SiteLayout>
      <main className="inner-page page-wrap access-page">
        <div className="breadcrumbs"><Link href="/">الرئيسية</Link><span>/</span><span>{isRegister ? "إنشاء حساب" : "تسجيل الدخول"}</span></div>
        <section className="access-card">
          <div className="access-aside"><div className="access-mark"><HeartPulse size={26} /></div><span className="section-kicker">حساب VetLink</span><h1>{isRegister ? "ابدأ رحلتك معنا." : "مرحبًا بعودتك."}</h1><p>{accountType === "owner" ? "نظّم معلومات حيواناتك وتابع طلبات الخدمات البيطرية من حساب واحد." : "أنشئ ملف مقدم الخدمة وأدر طلبات العملاء بعد مراجعة التوثيق."}</p><div className="access-role-mark"><AuthIcon size={18} /> {roleLabel}</div></div>
          <div className="access-main">
            <div className="access-tabs"><Link className={!isRegister ? "active" : ""} href={`/login/${accountType}`}>تسجيل الدخول</Link><Link className={isRegister ? "active" : ""} href={`/register/${accountType}`}>إنشاء حساب</Link></div>
            <div className="access-title"><h2>{isRegister ? `إنشاء حساب ${roleLabel}` : `تسجيل الدخول كـ ${roleLabel}`}</h2><p>{isRegister ? "سنستخدم حساب Manus للتحقق من هويتك. لا ننشئ كلمة مرور منفصلة." : "تابع بأمان عبر حساب Manus المرتبط بك."}</p></div>
            {!auth.isAuthenticated ? <button type="button" className="oauth-button" onClick={signIn}><span className="oauth-symbol">M</span><span>المتابعة بحساب Manus</span><ArrowLeft size={17} /></button> : <div className="access-authenticated"><span className="authenticated-dot" /><span>تم التعرف على حسابك{auth.user?.name ? `، ${auth.user.name}` : ""}.</span></div>}
            {auth.isAuthenticated && !mine.isLoading && mine.data?.accountType === accountType && <div className="access-existing"><p>هذا الحساب مضبوط بالفعل كـ {roleLabel}.</p><Link href={accountType === "provider" ? "/provider/dashboard" : "/dashboard"} className="primary-button">الانتقال إلى لوحة التحكم <ArrowLeft size={16} /></Link></div>}
            {auth.isAuthenticated && !mine.isLoading && mine.data?.accountType !== accountType && <div className="access-existing"><p>{mine.data ? "يمكنك متابعة الحساب بالنوع المختار. قد لا يمكن تغيير نوع حساب مقدم الخدمة بعد التوثيق." : `أكمل تسجيل حسابك كـ ${roleLabel} باستخدام هويتك الحالية.`}</p><button type="button" className="primary-button" disabled={choose.isPending} onClick={continueWithAccount}>{choose.isPending ? "جارٍ الإعداد…" : isRegister ? "إنشاء الحساب والمتابعة" : "المتابعة بهذا النوع"}<ArrowLeft size={16} /></button></div>}
            {message && <p className="access-error" role="alert">{message}</p>}
            <p className="access-legal">تسجيل الدخول يثبت هوية الحساب فقط. لا يمثل توثيقًا مهنيًا أو اعتمادًا طبيًا.</p>
            <div className="access-switch"><span>{accountType === "owner" ? "تقدم خدمات بيطرية؟" : "تبحث عن رعاية لحيوانك؟"}</span><Link href={accountType === "owner" ? (isRegister ? "/register/provider" : "/login/provider") : (isRegister ? "/register/owner" : "/login/owner")}>{accountType === "owner" ? "حساب مقدم خدمة" : "حساب مالك حيوان"}</Link></div>
          </div>
        </section>
      </main>
    </SiteLayout>
  );
}
