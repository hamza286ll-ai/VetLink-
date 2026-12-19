import { Link, useRoute } from "wouter";
import { ArrowLeft, Clock3, Mail, MapPin, Phone, ShieldCheck, Stethoscope } from "lucide-react";
import { SiteLayout } from "@/components/SiteLayout";
import { serviceCategories } from "@/lib/serviceCatalog";
import { trpc } from "@/lib/trpc";

export default function ProviderProfile() {
  const [, params] = useRoute("/providers/:providerId");
  const providerId = Number(params?.providerId);
  const query = trpc.services.profile.useQuery({ providerId }, { enabled: Number.isInteger(providerId) && providerId > 0 });
  const provider = query.data;
  if (query.isLoading) return <SiteLayout><main className="inner-page page-wrap"><p className="dashboard-muted">جارٍ تحميل الملف…</p></main></SiteLayout>;
  if (query.isError || !provider) return <SiteLayout><main className="inner-page page-wrap profile-empty-page"><section className="profile-placeholder"><div className="profile-placeholder-icon"><ShieldCheck size={32} /></div><span className="section-kicker">دليل VetLink</span><h1>هذا الملف غير متاح أو غير موثّق.</h1><p>لا نعرض ملفات التسجيل المعلقة أو المرفوضة للعامة.</p><Link href="/providers" className="primary-button">العودة إلى الدليل <ArrowLeft size={16} /></Link></section></main></SiteLayout>;
  const hours = provider.workingHours ? Object.entries(provider.workingHours) : [];
  return <SiteLayout><main className="inner-page page-wrap profile-page"><div className="breadcrumbs"><Link href="/">الرئيسية</Link><span>/</span><Link href="/providers">دليل الخدمات</Link><span>/</span><span>ملف مقدم الخدمة</span></div>
    <section className="provider-profile-card"><div className="profile-banner"><span className="profile-banner-icon"><Stethoscope size={29} /></span><span className="verification-badge verification-verified"><ShieldCheck size={14} /> موثّق من المنصة</span></div><div className="profile-main"><div className="profile-title-row"><div><span className="section-kicker">{serviceCategories.find((item) => item.id === provider.serviceCategory)?.title}</span><h1>{provider.displayName}</h1><p><MapPin size={16} />{provider.location}{provider.address ? ` · ${provider.address}` : ""}</p></div><Link href={`/request?providerId=${provider.id}&category=${provider.serviceCategory}`} className="primary-button">طلب خدمة <ArrowLeft size={16} /></Link></div>
      {provider.description && <p className="profile-description">{provider.description}</p>}
      <div className="profile-details-grid"><section className="profile-detail"><h2><Phone size={17} /> معلومات التواصل</h2><a href={`tel:${provider.contactPhone}`} dir="ltr">{provider.contactPhone}</a>{provider.contactEmail && <a href={`mailto:${provider.contactEmail}`}><Mail size={15} />{provider.contactEmail}</a>}</section><section className="profile-detail"><h2><Clock3 size={17} /> ساعات العمل المقدمة</h2>{hours.length ? hours.map(([day, value]) => <p key={day}><b>{day}</b> {value}</p>) : <p>لم تُسجل ساعات عمل.</p>}</section><section className="profile-detail"><h2><Stethoscope size={17} /> نطاق الخدمة</h2><p>{provider.animalScope === "pets" ? "الحيوانات الأليفة" : provider.animalScope === "livestock" ? "الماشية وحيوانات المزارع" : "الحيوانات الأليفة والماشية"}</p><p>{provider.location}</p></section><section className="profile-detail profile-verification"><h2><ShieldCheck size={17} /> حالة التحقق</h2><p>تمت مراجعة ملف التسجيل من إدارة VetLink.</p><small>هذا لا يمثل اعتمادًا طبيًا للحالات أو العلاجات.</small></section></div>
    </div></section><div className="medical-disclaimer"><ShieldCheck size={17} /><span>الاستشارات والعلاجات البيطرية يجب أن يقدمها مختصون مؤهلون. تحقق من أوراق الاعتماد والجهات المهنية المحلية عند الحاجة.</span></div>
  </main></SiteLayout>;
}
