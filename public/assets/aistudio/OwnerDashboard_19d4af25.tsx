import { useState, type FormEvent } from "react";
import { Link } from "wouter";
import { ArrowLeft, CalendarDays, ClipboardList, HeartPulse, PawPrint, Plus, Stethoscope } from "lucide-react";
import { SiteLayout } from "@/components/SiteLayout";
import { useAuth } from "@/_core/hooks/useAuth";
import { trpc } from "@/lib/trpc";

const statusText: Record<string, string> = { requested: "بانتظار الرد", accepted: "قُبل الطلب", declined: "لم يُقبل الطلب", completed: "مكتمل", cancelled: "ملغي" };

export default function OwnerDashboard() {
  const auth = useAuth();
  const utils = trpc.useUtils();
  const [open, setOpen] = useState(false);
  const [error, setError] = useState("");
  const account = trpc.accounts.mine.useQuery(undefined, { enabled: auth.isAuthenticated });
  const dashboard = trpc.accounts.ownerDashboard.useQuery(undefined, { enabled: auth.isAuthenticated && account.data?.accountType === "owner" });
  const createAnimal = trpc.animals.create.useMutation({
    onSuccess: async () => { setOpen(false); setError(""); await Promise.all([utils.accounts.ownerDashboard.invalidate(), utils.animals.list.invalidate()]); },
    onError: (e) => setError(e.message),
  });
  const setHealthAccess = trpc.serviceRequests.setProviderHealthAccess.useMutation({
    onSuccess: async () => { await utils.accounts.ownerDashboard.invalidate(); },
    onError: (e) => setError(e.message),
  });
  async function addAnimal(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget);
    createAnimal.mutate({ name: String(form.get("name")), species: String(form.get("species")), breed: String(form.get("breed") || "") || undefined, animalType: String(form.get("animalType")) as "pet" | "livestock", sex: String(form.get("sex")) as "female" | "male" | "unknown", birthDate: String(form.get("birthDate") || "") || undefined, notes: String(form.get("notes") || "") || undefined });
  }

  return <SiteLayout><main className="dashboard-page page-wrap">
    <div className="dashboard-welcome"><div><span className="section-kicker">مساحة المالك</span><h1>لوحة <span>حسابك.</span></h1><p>حيواناتك وطلبات الرعاية، في مكان واحد.</p></div><Link href="/request" className="primary-button">طلب خدمة بيطرية <ArrowLeft size={16} /></Link></div>
    {!auth.isAuthenticated && <section className="dashboard-notice"><p>سجّل الدخول للوصول إلى بياناتك الخاصة.</p><Link href="/login/owner" className="primary-button">تسجيل الدخول <ArrowLeft size={16} /></Link></section>}
    {auth.isAuthenticated && account.data?.accountType !== "owner" && !account.isLoading && <section className="dashboard-notice"><p>اختر حساب مالك حيوان لإدارة الحيوانات والطلبات.</p><Link href="/register/owner" className="primary-button">إعداد حساب المالك <ArrowLeft size={16} /></Link></section>}
    {auth.isAuthenticated && account.data?.accountType === "owner" && <>
      <div className="dashboard-stat-row"><div className="dashboard-stat"><span className="dashboard-stat-icon"><PawPrint size={19} /></span><span><b>{dashboard.data?.pets.length ?? "—"}</b><small>حيوان مسجل</small></span></div><div className="dashboard-stat"><span className="dashboard-stat-icon"><ClipboardList size={19} /></span><span><b>{dashboard.data?.requests.length ?? "—"}</b><small>طلب خدمة</small></span></div><div className="dashboard-stat"><span className="dashboard-stat-icon"><HeartPulse size={19} /></span><span><b>السجل</b><small>ملاحظات صحية</small></span></div></div>
      <section className="dashboard-panel"><div className="dashboard-panel-head"><div><span className="section-kicker">ملف الحيوانات</span><h2>حيواناتي</h2></div><button type="button" className="outline-button" onClick={() => setOpen(!open)}><Plus size={16} /> إضافة حيوان</button></div>
        {open && <form className="compact-form" onSubmit={addAnimal}><label className="form-label">اسم الحيوان<input name="name" required maxLength={120} /></label><label className="form-label">النوع/الفصيلة<input name="species" required maxLength={80} placeholder="مثل: قط، بقرة، ماعز" /></label><label className="form-label">السلالة<input name="breed" maxLength={120} /></label><label className="form-label">الفئة<select name="animalType"><option value="pet">حيوان أليف</option><option value="livestock">ماشية / حيوان مزرعة</option></select></label><label className="form-label">الجنس<select name="sex"><option value="unknown">غير محدد</option><option value="female">أنثى</option><option value="male">ذكر</option></select></label><label className="form-label">تاريخ الميلاد<input name="birthDate" type="date" /></label><label className="form-label form-wide">ملاحظات عامة<textarea name="notes" rows={2} maxLength={2000} /></label><div className="form-wide form-actions"><button className="primary-button" disabled={createAnimal.isPending} type="submit">{createAnimal.isPending ? "جارٍ الحفظ…" : "حفظ ملف الحيوان"}</button>{error && <span className="access-error">{error}</span>}</div></form>}
        {dashboard.isLoading ? <p className="dashboard-muted">جارٍ تحميل الحيوانات…</p> : dashboard.data?.pets.length ? <div className="animal-grid">{dashboard.data.pets.map((pet) => <article className="animal-card" key={pet.id}><div className="animal-avatar"><PawPrint size={22} /></div><div className="animal-card-main"><h3>{pet.name}</h3><p>{pet.species}{pet.breed ? ` · ${pet.breed}` : ""}</p><span>{pet.animalType === "pet" ? "حيوان أليف" : "ماشية / مزرعة"}</span></div><Link href={`/dashboard/animals/${pet.id}/health`} className="text-link">السجل الصحي <ArrowLeft size={15} /></Link></article>)}</div> : <div className="dashboard-empty"><PawPrint size={23} /><p>لم تسجّل حيوانات بعد.</p><button type="button" className="text-link" onClick={() => setOpen(true)}>أضف أول حيوان <ArrowLeft size={15} /></button></div>}
      </section>
      <section className="dashboard-panel"><div className="dashboard-panel-head"><div><span className="section-kicker">متابعة الطلبات</span><h2>طلبات الخدمة</h2></div><Link href="/request" className="text-link">طلب جديد <ArrowLeft size={16} /></Link></div>
        {dashboard.data?.requests.length ? <div className="request-list">{dashboard.data.requests.map((item) => <article className="request-row" key={item.id}><span className="request-row-icon"><Stethoscope size={18} /></span><div className="request-row-main"><b>{item.description.slice(0, 75)}{item.description.length > 75 ? "…" : ""}</b><small>{item.location} · {new Date(item.createdAt).toLocaleDateString("ar")}</small>{item.requestStatus === "accepted" && item.animalId && <small className="health-sharing-note">{item.providerHealthAccessGranted ? "سمحت لمقدم الخدمة المعيّن بقراءة سجل هذا الحيوان لهذا الطلب." : "سجل الحيوان خاص بك، ولم تمنح مقدم الخدمة حق الاطلاع."}</small>}</div><span className={`request-status status-${item.requestStatus}`}>{statusText[item.requestStatus]}</span>{item.requestStatus === "accepted" && item.animalId && <button type="button" className="outline-button" disabled={setHealthAccess.isPending} onClick={() => setHealthAccess.mutate({ requestId: item.id, granted: !item.providerHealthAccessGranted })}>{item.providerHealthAccessGranted ? "سحب إذن السجل" : "السماح بقراءة السجل"}</button>}</article>)}</div> : <p className="dashboard-muted"><CalendarDays size={15} /> لا توجد طلبات بعد. لا تُنفّذ أي مدفوعات عبر VetLink.</p>}{error && <p className="access-error">{error}</p>}
      </section>
    </>}
  </main></SiteLayout>;
}
