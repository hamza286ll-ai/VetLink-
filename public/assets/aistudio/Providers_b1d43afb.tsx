import { useState, type FormEvent } from "react";
import { Link } from "wouter";
import { ArrowLeft, ArrowUpLeft, MapPin, Search, ShieldCheck } from "lucide-react";
import { SiteLayout } from "@/components/SiteLayout";
import { serviceCategories } from "@/lib/serviceCatalog";
import { trpc } from "@/lib/trpc";

type Category = "doctors" | "pharmacies" | "labs" | "clinics" | "home-visits" | "livestock";

export default function Providers() {
  const params = new URLSearchParams(window.location.search);
  const [selectedCategory, setSelectedCategory] = useState(params.get("category") ?? "");
  const [selectedLocation, setSelectedLocation] = useState("الخرطوم");
  const [searchText, setSearchText] = useState("");
  const [appliedFilters, setAppliedFilters] = useState<{ serviceCategory?: Category; location?: string; search?: string }>({ serviceCategory: serviceCategories.some((item) => item.id === params.get("category")) ? params.get("category") as Category : undefined, location: "الخرطوم" });
  const providers = trpc.services.search.useQuery(appliedFilters);
  const categoryName = serviceCategories.find((item) => item.id === (appliedFilters.serviceCategory ?? selectedCategory))?.title;
  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setAppliedFilters({ serviceCategory: selectedCategory ? selectedCategory as Category : undefined, location: selectedLocation, search: searchText.trim() || undefined });
  }
  return <SiteLayout><main className="inner-page page-wrap">
    <div className="breadcrumbs"><Link href="/">الرئيسية</Link><span>/</span><span>دليل الخدمات</span></div>
    <div className="inner-page-heading"><div><span className="section-kicker">دليل VetLink</span><h1>استكشف <span>الخدمات البيطرية.</span></h1><p>نتائج البحث تشمل ملفات مقدمي الخدمة التي اعتمدتها الإدارة فقط.</p></div><div className="inner-count"><b>{providers.data?.length ?? "—"}</b><span>ملفًا موثقًا<br />حسب التصفية</span></div></div>
    <form className="directory-toolbar" onSubmit={applyFilters}>
      <label className="directory-search"><Search size={18} /><input aria-label="ابحث عن خدمة" placeholder="ابحث عن اسم أو موقع أو خدمة" value={searchText} onChange={(event) => setSearchText(event.target.value)} /></label>
      <label className="directory-select"><span>التخصص</span><select value={selectedCategory} onChange={(event) => setSelectedCategory(event.target.value)}><option value="">كل التخصصات</option>{serviceCategories.map((item) => <option key={item.id} value={item.id}>{item.title}</option>)}</select></label>
      <label className="directory-select"><span>المنطقة</span><select value={selectedLocation} onChange={(event) => setSelectedLocation(event.target.value)}><option>الخرطوم</option><option>أم درمان</option><option>بحري</option><option>كل المناطق</option></select></label>
      <button className="outline-button" type="submit">تطبيق التصفية</button>
    </form>
    <div className="directory-selected"><span className="selected-dot" />{categoryName ? `الفئة: ${categoryName}` : "كل فئات الخدمات"}<span className="directory-location">{appliedFilters.location}</span></div>
    {providers.isLoading ? <p className="dashboard-muted">جارٍ البحث في الملفات الموثّقة…</p> : providers.isError ? <div className="dashboard-notice">تعذّر تحميل الدليل الآن. حاول تحديث الصفحة لاحقًا.</div> : providers.data?.length ? <section className="verified-provider-grid">{providers.data.map((provider) => <article className="verified-provider-card" key={provider.id}><div className="provider-card-top"><span className="category-icon mint"><ShieldCheck size={21} /></span><span className="verification-badge verification-verified"><ShieldCheck size={13} /> موثّق من المنصة</span></div><h2>{provider.displayName}</h2><p className="provider-card-category">{serviceCategories.find((item) => item.id === provider.serviceCategory)?.title}</p><div className="provider-location"><MapPin size={15} />{provider.location}{provider.address ? ` · ${provider.address}` : ""}</div><p className="provider-card-description">{provider.description || "معلومات إضافية عن الخدمة متاحة في الملف."}</p><Link href={`/providers/${provider.id}`} className="text-link">عرض الملف <ArrowLeft size={16} /></Link></article>)}</section> : <section className="provider-empty-page"><div className="empty-illustration"><div className="empty-ring"><Search size={34} /></div><span className="empty-spark spark-a">✦</span><span className="empty-spark spark-b">✦</span></div><span className="empty-badge"><span /> لا نتائج مطابقة</span><h2>لا توجد ملفات موثّقة في هذا البحث</h2><p>لا توجد حاليًا بيانات مقدمي خدمة مطابقة للفئة أو المنطقة المختارة. لا نعرض سجلات تجريبية على أنها أعمال حقيقية.</p><Link href="/register/provider" className="text-link">تقدّم كمقدم خدمة للمراجعة <ArrowLeft size={16} /></Link></section>}
    <div className="directory-backlink"><Link href="/" className="text-link"><ArrowUpLeft size={16} /> العودة إلى الصفحة الرئيسية</Link></div>
  </main></SiteLayout>;
}
