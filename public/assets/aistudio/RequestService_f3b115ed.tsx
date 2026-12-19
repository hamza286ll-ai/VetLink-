import { useState, type FormEvent } from "react";
import { Link, useLocation } from "wouter";
import { ArrowLeft, ClipboardList, HeartPulse, Info } from "lucide-react";
import { SiteLayout } from "@/components/SiteLayout";
import { useAuth } from "@/_core/hooks/useAuth";
import { trpc } from "@/lib/trpc";
import { serviceCategories } from "@/lib/serviceCatalog";

export default function RequestService() {
  const auth = useAuth(); const [, setLocation] = useLocation();
  const searchParams = new URLSearchParams(window.location.search);
  const requestedProviderId = searchParams.get("providerId") ?? "";
  const requestedCategory = searchParams.get("category");
  const initialCategory = serviceCategories.some((item) => item.id === requestedCategory) ? requestedCategory as "doctors" | "pharmacies" | "labs" | "clinics" | "home-visits" | "livestock" : "doctors";
  const account = trpc.accounts.mine.useQuery(undefined, { enabled: auth.isAuthenticated });
  const pets = trpc.animals.list.useQuery(undefined, { enabled: auth.isAuthenticated && account.data?.accountType === "owner" });
  const utils = trpc.useUtils();
  const [category, setCategory] = useState<"doctors" | "pharmacies" | "labs" | "clinics" | "home-visits" | "livestock">(initialCategory);
  const [location, setRegion] = useState("الخرطوم"); const [error, setError] = useState("");
  const providers = trpc.services.search.useQuery({ serviceCategory: category, location }, { enabled: true });
  const submit = trpc.serviceRequests.create.useMutation({ onSuccess: async () => { setError(""); await utils.serviceRequests.mine.invalidate(); setLocation("/dashboard"); }, onError: (e) => setError(e.message) });
  function sendRequest(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget); const providerValue = String(form.get("providerId") || ""); const animalValue = String(form.get("animalId") || ""); const preferred = String(form.get("preferredAt") || "");
    submit.mutate({ serviceCategory: category, location, description: String(form.get("description")), providerId: providerValue ? Number(providerValue) : undefined, animalId: animalValue ? Number(animalValue) : undefined, preferredAt: preferred ? new Date(preferred).toISOString() : undefined });
  }
  return <SiteLayout><main className="inner-page request-page page-wrap"><div className="breadcrumbs"><Link href="/">الرئيسية</Link><span>/</span><span>طلب خدمة</span></div><div className="request-page-grid">
    <section className="request-intro"><span className="section-kicker">طلب خدمة بيطرية</span><h1>ما الرعاية التي <span>تبحث عنها؟</span></h1><p>قدّم طلبًا لمقدم خدمة موثّق أو أرسله دون تحديد مقدم بعينه. يبقى الطلب قيد الانتظار حتى يراجعه مقدم الخدمة.</p><div className="request-note"><Info size={19} /><span><b>تنبيه صحي</b><br />الطلب لا يمثل تشخيصًا أو استشارة طارئة. الحالات العاجلة تتطلب التواصل المباشر مع طبيب بيطري مؤهل.</span></div><div className="request-illustration"><div><ClipboardList size={31} /><HeartPulse size={24} /></div><span>لا توجد رسوم أو مدفوعات داخل VetLink.</span></div></section>
    {!auth.isAuthenticated ? <section className="request-form request-auth-gate"><h2>تسجيل الدخول مطلوب</h2><p>احفظ طلب الخدمة وتابعه من لوحة حسابك.</p><Link href="/login/owner" className="primary-button">الدخول كمالك حيوان <ArrowLeft size={16} /></Link><Link href="/register/owner" className="text-link">إنشاء حساب مالك</Link></section> : account.data?.accountType !== "owner" && !account.isLoading ? <section className="request-form request-auth-gate"><h2>حساب مالك الحيوان</h2><p>تقديم طلب الخدمة متاح من حساب مالك الحيوان.</p><Link href="/register/owner" className="primary-button">إعداد حساب المالك <ArrowLeft size={16} /></Link></section> : <form className="request-form" onSubmit={sendRequest}><div className="form-title"><span className="form-icon"><ClipboardList size={19} /></span><div><h2>تفاصيل طلب الخدمة</h2><p>يُحفظ الطلب في حسابك، دون أي دفع إلكتروني.</p></div></div>
      <label className="form-label">الحيوان المرتبط بالطلب<select name="animalId" defaultValue=""><option value="">لم أحدد حيوانًا</option>{pets.data?.map((pet) => <option key={pet.id} value={pet.id}>{pet.name} · {pet.species}</option>)}</select></label>
      <label className="form-label">نوع الخدمة<select value={category} onChange={(e) => setCategory(e.target.value as typeof category)}>{serviceCategories.map((item) => <option key={item.id} value={item.id}>{item.title}</option>)}</select></label>
      <label className="form-label">المنطقة<select value={location} onChange={(e) => setRegion(e.target.value)}><option>الخرطوم</option><option>أم درمان</option><option>بحري</option><option>منطقة أخرى</option></select></label>
      <label className="form-label">مقدم الخدمة (اختياري)<select name="providerId" defaultValue={requestedProviderId}><option value="">أرسل دون تحديد مقدم خدمة</option>{providers.data?.map((provider) => <option key={provider.id} value={provider.id}>{provider.displayName} · {provider.location}</option>)}</select>{providers.data?.length === 0 && <small className="field-help">لا توجد ملفات موثّقة مطابقة الآن؛ يمكنك إرسال طلب عام.</small>}</label>
      <label className="form-label">موعد مفضل (اختياري)<input type="datetime-local" name="preferredAt" /></label>
      <label className="form-label">وصف الطلب<textarea name="description" required minLength={5} maxLength={4000} rows={3} placeholder="صف الخدمة المطلوبة بإيجاز. لا تستخدم هذا الحقل للطوارئ." /></label>
      <button type="submit" className="primary-button form-submit" disabled={submit.isPending}>{submit.isPending ? "جارٍ حفظ الطلب…" : "إرسال طلب الخدمة"}<ArrowLeft size={17} /></button>{error && <p className="access-error" role="alert">{error}</p>}<p className="form-privacy">لن يُرسل طلب إلا بعد الضغط على الزر. لا توجد مدفوعات أو حجوزات مضمونة.</p>
    </form>}
  </div></main></SiteLayout>;
}
