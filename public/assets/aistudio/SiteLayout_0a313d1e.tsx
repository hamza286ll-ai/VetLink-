import { useState } from "react";
import { Link } from "wouter";
import { ArrowLeft, HeartPulse, Menu, X } from "lucide-react";
import { useAuth } from "@/_core/hooks/useAuth";

type Props = { children: React.ReactNode };

export function Brand() {
  return (
    <Link href="/" className="brand" aria-label="VetLink — الصفحة الرئيسية">
      <span className="brand-mark"><HeartPulse size={23} strokeWidth={2.2} /></span>
      <span className="brand-name">Vet<span>Link</span></span>
    </Link>
  );
}

export function SiteLayout({ children }: Props) {
  const [menuOpen, setMenuOpen] = useState(false);
  const auth = useAuth();
  return (
    <div className="site-shell" dir="rtl">
      <div className="topline"><span className="topline-dot" /> نبدأ من الخرطوم وأم درمان <span className="topline-sep">·</span> ونكبر معكم</div>
      <header className="site-header">
        <div className="header-inner page-wrap">
          <Brand />
          <span className="language-pending" dir="ltr"><b>EN</b><span>قريبًا</span></span>
          <button className="menu-toggle" aria-label={menuOpen ? "إغلاق القائمة" : "فتح القائمة"} aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}>
            {menuOpen ? <X size={22} /> : <Menu size={22} />}
          </button>
          <nav className={`main-nav ${menuOpen ? "is-open" : ""}`} aria-label="القائمة الرئيسية">
            <Link href="/providers" onClick={() => setMenuOpen(false)}>استكشف الخدمات</Link>
            <a href="/#categories" onClick={() => setMenuOpen(false)}>التخصصات</a>
            <a href="/#about" onClick={() => setMenuOpen(false)}>عن VetLink</a>
            <Link href={auth.isAuthenticated ? "/dashboard" : "/login/owner"} onClick={() => setMenuOpen(false)}>{auth.isAuthenticated ? "حسابي" : "تسجيل الدخول"}</Link>
            <Link href="/request" className="nav-cta" onClick={() => setMenuOpen(false)}>اطلب خدمة <ArrowLeft size={15} /></Link>
          </nav>
        </div>
      </header>
      {children}
      <footer className="site-footer" id="about">
        <div className="page-wrap footer-inner">
          <div className="footer-brand-block"><Brand /><p>نقرّب الرعاية البيطرية إليك، ونوصل أصحاب الحيوانات بمقدمي الخدمات.</p></div>
          <div className="footer-note"><span className="footer-location">الخرطوم · أم درمان</span><span>منصة في طور الإعداد — لا توجد إدراجات موثقة بعد.</span></div>
          <div className="footer-bottom"><span>© {new Date().getFullYear()} VetLink</span><span>الرعاية تبدأ بخطوة واضحة.</span></div>
        </div>
      </footer>
    </div>
  );
}
