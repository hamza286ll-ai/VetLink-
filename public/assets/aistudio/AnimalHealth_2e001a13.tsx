import { useState, type FormEvent } from "react";
import { Link, useRoute } from "wouter";
import { ArrowLeft, ClipboardPlus, HeartPulse, Syringe } from "lucide-react";
import { SiteLayout } from "@/components/SiteLayout";
import { useAuth } from "@/_core/hooks/useAuth";
import { trpc } from "@/lib/trpc";

const typeLabel: Record<string, string> = { vaccination: "تطعيم", treatment: "علاج", visit: "زيارة بيطرية" };
export default function AnimalHealth() {
  const [, params] = useRoute("/dashboard/animals/:animalId/health");
  const animalId = Number(params?.animalId);
  const auth = useAuth();
  const utils = trpc.useUtils();
  const [adding, setAdding] = useState(false);
  const [error, setError] = useState("");
  const pets = trpc.animals.list.useQuery(undefined, { enabled: auth.isAuthenticated });
  const records = trpc.animals.healthRecords.useQuery({ animalId }, { enabled: auth.isAuthenticated && Number.isInteger(animalId) && animalId > 0, retry: false });
  const addRecord = trpc.animals.addHealthRecord.useMutation({ onSuccess: async () => { setAdding(false); setError(""); await records.refetch(); }, onError: (e) => setError(e.message) });
  function saveRecord(event: FormEvent<HTMLFormElement>) {
    event.preventDefault(); const form = new FormData(event.currentTarget);
    addRecord.mutate({ animalId, recordType: String(form.get("recordType")) as "vaccination" | "treatment" | "visit", title: String(form.get("title")), recordedAt: String(form.get("recordedAt")), notes: String(form.get("notes") || "") || undefined, professionalName: String(form.get("professionalName") || "") || undefined });
  }
  const animal = pets.data?.find((item) => item.id === animalId);
  return <SiteLayout><main className="dashboard-page page-wrap"><div className="breadcrumbs"><Link href="/">الرئيسية</Link><span>/</span><Link href="/dashboard">لوحة المالك</Link><span>/</span><span>السجل الصحي</span></div>
    <div className="dashboard-welcome"><div><span className="section-kicker">سجل يضيفه المالك</span><h1>السجل <span>الصحي.</span></h1><p>{animal ? `سجل التطعيمات والعلاجات والزيارات لـ ${animal.name}.` : "سجلات حيواناتك الصحية."}</p></div><button className="primary-button" onClick={() => setAdding(!adding)}><ClipboardPlus size={17} /> إضافة سجل</button></div>
    <div className="medical-disclaimer"><HeartPulse size={18} /><span>هذه ملاحظات تحفظها أنت للتذكير والمتابعة، ولا تُعد تشخيصًا أو سجلًا طبيًا رسميًا. استشر طبيبًا بيطريًا مؤهلًا بشأن الرعاية والعلاج.</span></div>
    {!auth.isAuthenticated && <section className="dashboard-notice"><p>سجّل الدخول لعرض سجلات حيواناتك.</p><Link href="/login/owner" className="primary-button">تسجيل الدخول</Link></section>}
    {adding && <form className="compact-form record-form" onSubmit={saveRecord}><label className="form-label">نوع السجل<select name="recordType"><option value="vaccination">تطعيم</option><option value="treatment">علاج</option><option value="visit">زيارة بيطرية</option></select></label><label className="form-label">العنوان<input name="title" required maxLength={180} placeholder="مثل: جرعة تذكيرية" /></label><label className="form-label">التاريخ<input name="recordedAt" type="date" required defaultValue={new Date().toISOString().slice(0, 10)} /></label><label className="form-label">اسم المختص (اختياري)<input name="professionalName" maxLength={160} /></label><label className="form-label form-wide">ملاحظات<textarea name="notes" rows={3} maxLength={3000} /></label><div className="form-wide form-actions"><button type="submit" className="primary-button" disabled={addRecord.isPending}>{addRecord.isPending ? "جارٍ الحفظ…" : "حفظ الملاحظة"}</button>{error && <span className="access-error">{error}</span>}</div></form>}
    {records.isLoading ? <p className="dashboard-muted">جارٍ تحميل السجل…</p> : records.data?.length ? <section className="health-record-list">{records.data.map((record) => <article className="health-record" key={record.id}><div className="record-icon"><Syringe size={18} /></div><div><span className="record-type">{typeLabel[record.recordType]}</span><h3>{record.title}</h3><p>{new Date(record.recordedAt).toLocaleDateString("ar")}{record.professionalName ? ` · الاسم المدخل: ${record.professionalName}` : ""}</p>{record.notes && <small>{record.notes}</small>}</div></article>)}</section> : records.isError ? <div className="dashboard-empty">لا يمكن تحميل هذا السجل، أو أن الحيوان لا يتبع حسابك.</div> : <div className="dashboard-empty"><HeartPulse size={24} /><p>لا توجد ملاحظات صحية مسجلة لهذا الحيوان.</p></div>}
    <Link href="/dashboard" className="text-link health-back"><ArrowLeft size={16} /> العودة إلى لوحة المالك</Link>
  </main></SiteLayout>;
}
