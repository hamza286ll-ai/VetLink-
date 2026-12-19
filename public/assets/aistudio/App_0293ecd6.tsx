import { Toaster } from "@/components/ui/sonner";
import { TooltipProvider } from "@/components/ui/tooltip";
import NotFound from "@/pages/NotFound";
import { Route, Switch } from "wouter";
import ErrorBoundary from "./components/ErrorBoundary";
import { ThemeProvider } from "./contexts/ThemeContext";
import Home from "./pages/Home";
import Providers from "./pages/Providers";
import ProviderProfile from "./pages/ProviderProfile";
import RequestService from "./pages/RequestService";
import Access from "./pages/Access";
import OwnerDashboard from "./pages/OwnerDashboard";
import ProviderDashboard from "./pages/ProviderDashboard";
import AdminDashboard from "./pages/AdminDashboard";
import AnimalHealth from "./pages/AnimalHealth";

function Router() {
  return (
    <Switch>
      <Route path="/" component={Home} />
      <Route path="/providers" component={Providers} />
      <Route path="/providers/:providerId" component={ProviderProfile} />
      <Route path="/request" component={RequestService} />
      <Route path="/login/:accountType" component={Access} />
      <Route path="/register/:accountType" component={Access} />
      <Route path="/dashboard/animals/:animalId/health" component={AnimalHealth} />
      <Route path="/provider/dashboard" component={ProviderDashboard} />
      <Route path="/dashboard" component={OwnerDashboard} />
      <Route path="/admin" component={AdminDashboard} />
      <Route path="/404" component={NotFound} />
      <Route component={NotFound} />
    </Switch>
  );
}

export default function App() {
  return (
    <ErrorBoundary>
      <ThemeProvider defaultTheme="light">
        <TooltipProvider>
          <Toaster />
          <Router />
        </TooltipProvider>
      </ThemeProvider>
    </ErrorBoundary>
  );
}
