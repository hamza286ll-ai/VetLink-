import {
  Building2,
  FlaskConical,
  Home,
  Pill,
  Stethoscope,
  Tractor,
  type LucideIcon,
} from "lucide-react";
import type { ServiceCategory } from "@shared/types";

export interface ServiceCategoryItem {
  id: ServiceCategory;
  title: string;
  detail: string;
  icon: LucideIcon;
  tone: "mint" | "navy" | "amber" | "teal";
}

export const serviceCategories: ServiceCategoryItem[] = [
  {
    id: "doctors",
    title: "أطباء بيطريون",
    detail: "استشارات ومتابعة طبية للحيوانات الأليفة والمزارع.",
    icon: Stethoscope,
    tone: "mint",
  },
  {
    id: "clinics",
    title: "عيادات ومراكز بيطرية",
    detail: "فحوصات، تطعيمات، ورعاية يومية قريبة من منطقتك.",
    icon: Building2,
    tone: "navy",
  },
  {
    id: "home-visits",
    title: "زيارات منزلية",
    detail: "رعاية بيطرية مريحة في المنزل دون عناء التنقل.",
    icon: Home,
    tone: "teal",
  },
  {
    id: "pharmacies",
    title: "صيدليات بيطرية",
    detail: "أدوية ومستلزمات رعاية بيطرية من جهات موثّقة.",
    icon: Pill,
    tone: "amber",
  },
  {
    id: "labs",
    title: "معامل وتشخيص",
    detail: "تحاليل وفحوصات مخبرية مساعدة للتشخيص الدقيق.",
    icon: FlaskConical,
    tone: "mint",
  },
  {
    id: "livestock",
    title: "الثروة الحيوانية",
    detail: "خدمات ميدانية للأبقار والأغنام والماعز والمزارع.",
    icon: Tractor,
    tone: "navy",
  },
];
