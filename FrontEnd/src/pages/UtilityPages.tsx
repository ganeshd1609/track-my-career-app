import { useEffect, useState } from 'react'
import { Link, useOutletContext } from 'react-router-dom'
import { BarChart3, CalendarDays, Settings2, UserRound, Video } from 'lucide-react'
import { listAllJobs, type Job } from '../lib/api'
import { statusLabels, statuses } from '../lib/utils'
import { BackendUnavailable, ErrorState, Loading } from '../components/Feedback'
import { Button } from '../components/ui/button'

const sections = {
  interviews: { title: 'Interviews', eyebrow: 'PREPARE WITH CONFIDENCE', text: 'Your interview schedule and round details will live here.', icon: Video, area: 'Interview scheduling' },
  calendar: { title: 'Calendar', eyebrow: 'PLAN WHAT’S NEXT', text: 'See deadlines and scheduled interview rounds on one calendar.', icon: CalendarDays, area: 'Interview calendar' },
  profile: { title: 'Candidate profile', eyebrow: 'YOUR CAREER PROFILE', text: 'Keep your background ready for tailored application materials.', icon: UserRound, area: 'Candidate profile' },
}

export function PlannedPage({ kind }: { kind: keyof typeof sections }) {
  const page = sections[kind]
  const Icon = page.icon
  return <div className="content-page"><section className="page-heading-row"><div><div className="eyebrow">{page.eyebrow}</div><h1>{page.title}</h1><p className="page-subtitle">{page.text}</p></div><Button variant="outline" disabled><Icon size={16} /> Coming soon</Button></section><section className="panel unavailable-page-panel"><div className="unavailable-art"><Icon size={27} /></div><h2>{page.title} workspace</h2><p>{page.text}</p><BackendUnavailable area={page.area} /></section></div>
}

export function ReportsPage() {
  const [jobs, setJobs] = useState<Job[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const load = () => { setLoading(true); void listAllJobs().then(setJobs).catch((e: unknown) => setError(e instanceof Error ? e.message : 'Unable to load reports.')).finally(() => setLoading(false)) }
  useEffect(() => {
    let active = true
    const run = async () => {
      try { const result = await listAllJobs(); if (active) setJobs(result) }
      catch (e) { if (active) setError(e instanceof Error ? e.message : 'Unable to load reports.') }
      finally { if (active) setLoading(false) }
    }
    void run()
    return () => { active = false }
  }, [])
  const counts = statuses.map((status) => ({ status, count: jobs.filter((job) => job.appliedStatus === status).length })).filter((item) => item.count)
  const max = Math.max(1, ...counts.map((item) => item.count))
  if (loading) return <Loading label="Building your application report…" />
  if (error) return <ErrorState message={error} onRetry={load} />
  return <div className="content-page"><section className="page-heading-row"><div><div className="eyebrow">YOUR SEARCH AT A GLANCE</div><h1>Reports</h1><p className="page-subtitle">A live summary of the jobs currently saved in your workspace.</p></div></section><div className="report-stat-row"><div className="report-stat panel"><span>Total opportunities</span><strong>{jobs.length}</strong><small>Across all stages</small></div><div className="report-stat panel"><span>Active</span><strong>{jobs.filter((job) => !['OFFER', 'ACCEPTED', 'REJECTED', 'WITHDRAWN'].includes(job.appliedStatus)).length}</strong><small>Applications in progress</small></div><div className="report-stat panel"><span>Offers</span><strong>{jobs.filter((job) => ['OFFER', 'ACCEPTED'].includes(job.appliedStatus)).length}</strong><small>Offers and accepted roles</small></div></div><section className="panel report-chart-panel"><div className="panel-heading"><div><h2>Application stages</h2><p>Distribution by current status</p></div><BarChart3 size={18} className="panel-heading-icon" /></div>{counts.length ? <div className="report-bars">{counts.map(({ status, count }) => <div className="report-bar-row" key={status}><span>{statusLabels[status]}</span><div className="report-bar-track"><i style={{ width: `${Math.max(4, count / max * 100)}%` }} /></div><strong>{count}</strong></div>)}</div> : <div className="muted-paragraph">Add jobs to see your application-stage breakdown.</div>}</section></div>
}

export function SettingsPage() {
  const { darkMode, setDarkMode } = useOutletContext<{ darkMode: boolean; setDarkMode: (dark: boolean) => void }>()
  return <div className="content-page"><section className="page-heading-row"><div><div className="eyebrow">MAKE IT YOURS</div><h1>Settings</h1><p className="page-subtitle">Personal preferences for your workspace.</p></div><Settings2 size={22} className="panel-heading-icon" /></section><section className="panel settings-panel"><div><strong>Appearance</strong><span>Choose a theme for Track My Career.</span></div><div className="settings-theme-row"><span>{darkMode ? 'Dark theme' : 'Light theme'}</span><Button variant="outline" size="sm" onClick={() => setDarkMode(!darkMode)}>{darkMode ? 'Switch to light' : 'Switch to dark'}</Button></div><div className="settings-theme-row"><span>Workspace account</span><Link className="button button-outline" to="/signout" replace>Sign out</Link></div></section></div>
}
