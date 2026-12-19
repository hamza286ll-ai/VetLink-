import { useState, type FormEvent } from "react";
import { Link } from "wouter";
import {
  ArrowLeft, ArrowUpLeft, Check, ClipboardList,
  HeartPulse, MapPin, PawPrint, Search, ShieldCheck, Stethoscope, Tractor,
} from "lucide-react";
import { SiteLayout } from "@/components/SiteLayout";
import { serviceCategories as categories } from "@/lib/serviceCatalog";

export default function Home() {
  const [service, setService] = useState("");
  const [location, setLocation] = useState("الخرطوم");
  const [searchHint, setSearchHint] = useState(false);

  function handleSearch(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setSearchHint(true);
    document.getElementById("directory")?.scrollIntoView({ behavior: "smooth", block: "center" });
  }

  return (
    <SiteLayout>
      <main>
        <section className="hero-section">
          <div className="hero-grid page-wrap">
            <div className="hero-copy">
              <div className="eyebrow"><span className="eyebrow-icon"><HeartPulse size={15} /></span> رعاية بيطرية، بروح أقرب</div>
              <h1>لأن العناية بهم<br /><span>تستحق أن تكون أسهل.</span></h1>
              <p className="hero-description">ابحث عن الخدمات البيطرية التي تحتاجها لحيوانك الأليف أو لثروتك الحيوانية — في مكان واحد، وبخطوات واضحة.</p>
              <div className="hero-tags"><span><PawPrint size={15} /> للحيوانات الأليفة</span><span><Tractor size={15} /> للمزارع والماشية</span></div>
              <form className="search-panel" onSubmit={handleSearch}>
                <label className="search-field service-field"><span className="search-field-icon"><Search size={18} /></span><span className="field-content"><span className="field-label">ما الخدمة التي تبحث عنها؟</span><select aria-label="نوع الخدمة" value={service} onChange={(e) => setService(e.target.value)}><option value="">كل الخدمات البيطرية</option>{categories.map((item) => <option value={item.id} key={item.id}>{item.title}</option>)}</select></span></label>
                <span className="search-divider" />
                <label className="search-field location-field"><MapPin size={19} className="location-icon" /><span className="field-content"><span className="field-label">المنطقة</span><select aria-label="المنطقة" value={location} onChange={(e) => setLocation(e.target.value)}><option>الخرطوم</option><option>أم درمان</option><option>بحري</option><option>كل المناطق</option></select></span></label>
                <button className="search-submit" type="submit"><Search size={18} /><span>ابحث الآن</span></button>
              </form>
              <div className="search-caption"><ShieldCheck size={15} /> نعرض المعلومات بوضوح — ولا نضيف مقدم خدمة قبل التحقق منه.</div>
            </div>
            <div className="hero-art" aria-label="رسم توضيحي للرعاية البيطرية" role="img">
              <div className="art-orbit orbit-one" /><div className="art-orbit orbit-two" />
              <div className="art-sun" />
              <div className="art-circle art-circle-back"><Tractor size={82} strokeWidth={1.15} /></div>
              <div className="art-circle art-circle-main"><PawPrint size={96} strokeWidth={1.25} /></div>
              <div className="art-cross"><HeartPulse size={25} /></div>
              <div className="art-card art-card-top"><span className="art-card-icon"><Stethoscope size={18} /></span><span><b>رعاية متخصصة</b><small>تبدأ بالاختيار الصحيح</small></span><Check size={17} className="art-check" /></div>
              <div className="art-card art-card-bottom"><span className="art-pin"><MapPin size={17} /></span><span><b>قريب منك</b><small>الخرطوم وأم درمان</small></span></div>
              <div className="art-mini-pill"><HeartPulse size={17} /></div>
              <span className="art-label">رعاية للحيوان<br />والإنسان الذي يحبه</span>
            </div>
          </div>
          <div className="hero-wave" />
        </section>

        <section className="trust-strip" aria-label="مبادئ المنصة"><div className="page-wrap trust-inner"><div><span className="trust-icon"><ShieldCheck size={19} /></span><span><b>وضوح وثقة</b><small>معلومات دقيقة بلا مبالغة</small></span></div><div><span className="trust-icon"><PawPrint size={19} /></span><span><b>لكل حيوان</b><small>من الرفيق الأليف إلى القطيع</small></span></div><div><span className="trust-icon"><MapPin size={19} /></span><span><b>قريبة من منطقتك</b><small>نبدأ بالخرطوم وأم درمان</small></span></div></div></section>

        <section className="categories-section section-space" id="categories">
          <div className="page-wrap">
            <div className="section-heading"><div><span className="section-kicker">اكتشف ما تحتاجه</span><h2>خدمات بيطرية، <span>تجمعها وجهة واحدة.</span></h2><p>اختر نوع الرعاية لتبدأ البحث في منطقتك.</p></div><Link href="/providers" className="text-link">كل الخدمات <ArrowLeft size={17} /></Link></div>
            <div className="category-grid">{categories.map(({ id, title, detail, icon: Icon, tone }, index) => <Link href={`/providers?category=${id}`} className="category-card" key={id}><div className={`category-icon ${tone}`}><Icon size={23} strokeWidth={1.8} /></div><div className="category-copy"><h3>{title}</h3><p>{detail}</p></div><span className="category-number">0{index + 1}</span><ArrowUpLeft size={18} className="category-arrow" /></Link>)}</div>
          </div>
        </section>

        <section className="directory-section" id="directory">
          <div className="page-wrap directory-inner">
            <div className="directory-heading"><div><span className="section-kicker">دليل مقدمي الخدمة</span><h2>اعثر على من <span>يهتم.</span></h2><p>{searchHint ? `بحثك عن ${service ? categories.find((item) => item.id === service)?.title : "الخدمات البيطرية"} في ${location} محفوظ هنا للعرض فقط.` : "تصفّح مقدمي الخدمات البيطرية في منطقتك."}</p></div><Link href="/providers" className="outline-button">تصفح الدليل <ArrowLeft size={16} /></Link></div>
            <div className="empty-listing"><div className="empty-illustration"><div className="empty-ring"><ClipboardList size={35} strokeWidth={1.5} /></div><span className="empty-spark spark-a">✦</span><span className="empty-spark spark-b">✦</span></div><div className="empty-copy"><span className="empty-badge"><span /> بداية جديدة</span><h3>الدليل في طور التجهيز</h3><p>لم نضف بعد مقدمي خدمات موثّقين في الدليل. نفضّل أن نعرض لك معلومات مؤكدة فقط — ترقّبوا انضمام مقدمي الخدمة قريبًا.</p><Link href="/providers" className="text-link">اعرف المزيد عن الدليل <ArrowLeft size={16} /></Link></div><div className="empty-aside"><span className="aside-number">01</span><span>لا توجد ملفات<br />أو تقييمات توضيحية</span></div></div>
          </div>
        </section>

        <section className="request-band"><div className="page-wrap request-band-inner"><div className="request-badge"><HeartPulse size={20} /></div><div className="request-band-copy"><span>خطوتك التالية</span><h2>هل تحتاج إلى رعاية لحيوانك؟</h2><p>أخبرنا بنوع الخدمة التي تبحث عنها — هذه الواجهة استكشافية حاليًا ولا ترسل طلبًا فعليًا.</p></div><Link href="/request" className="request-band-link">استعرض نموذج الطلب <ArrowLeft size={17} /></Link></div></section>
      </main>
    </SiteLayout>
  );
}
