import { Link, Route, Routes } from 'react-router-dom'
import './App.css'
import { AppLayout } from './components/AppLayout'
import { AuthGuard } from './components/AuthGuard'
import { Button } from './components/ui/button'
import { EmptyState } from './components/Feedback'
import CompaniesPage from './pages/CompaniesPage'
import CompanyDetailsPage from './pages/CompanyDetailsPage'
import DashboardPage from './pages/DashboardPage'
import JobDetailsPage from './pages/JobDetailsPage'
import JobFormPage from './pages/JobFormPage'
import JobsPage from './pages/JobsPage'
import CalendarPage from './pages/CalendarPage'
import InterviewsPage from './pages/InterviewsPage'
import NotesPage from './pages/NotesPage'
import CoverLettersPage from './pages/CoverLettersPage'
import { PlannedPage, ReportsPage, SettingsPage } from './pages/UtilityPages'

function NotFound() {
  return <div className="content-page not-found-page"><EmptyState title="Page not found" message="That page isn’t part of this workspace." action={<Link to="/"><Button>Back to dashboard</Button></Link>} /></div>
}

function App() {
  return <AuthGuard><Routes>
    <Route element={<AppLayout />}>
      <Route index element={<DashboardPage />} />
      <Route path="jobs" element={<JobsPage />} />
      <Route path="jobs/new" element={<JobFormPage />} />
      <Route path="jobs/:id" element={<JobDetailsPage />} />
      <Route path="jobs/:id/edit" element={<JobFormPage />} />
      <Route path="companies" element={<CompaniesPage />} />
      <Route path="companies/:id" element={<CompanyDetailsPage />} />
      <Route path="interviews" element={<InterviewsPage />} />
      <Route path="notes" element={<NotesPage />} />
      <Route path="calendar" element={<CalendarPage />} />
      <Route path="cover-letters" element={<CoverLettersPage />} />
      <Route path="profile" element={<PlannedPage kind="profile" />} />
      <Route path="reports" element={<ReportsPage />} />
      <Route path="settings" element={<SettingsPage />} />
      <Route path="*" element={<NotFound />} />
    </Route>
  </Routes></AuthGuard>
}

export default App
