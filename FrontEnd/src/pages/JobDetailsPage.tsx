import { useCallback, useEffect, useState } from 'react'
import type { ReactNode } from 'react'
import { ArrowLeft, ArrowUpRight, BriefcaseBusiness, Building2, CalendarDays, Clock3, ExternalLink, FileText, Link2, MapPin, Pencil, Trash2 } from 'lucide-react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { changeJobStatus, deleteJob, getJob, type ApplicationStatus, type Job } from '../lib/api'
import { deadlineLabel, formatDate, formatINR, statusLabels, statuses, terminalStatuses } from '../lib/utils'
import { BackendUnavailable, ErrorState, Loading } from '../components/Feedback'
import { Button } from '../components/ui/button'
import { Dialog } from '../components/ui/dialog'

function JobDetailsPage() {
  const { id: rawId } = useParams()
  const id = Number(rawId)
  const navigate = useNavigate()
  const [job, setJob] = useState<Job | null>(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [deleteOpen, setDeleteOpen] = useState(false)
  const [busy, setBusy] = useState(false)

  const load = useCallback(async () => {
    if (!Number.isInteger(id) || id <= 0) { setError('This job ID is invalid.'); setLoading(false); return }
    setLoading(true); setError('')
    try { setJob(await getJob(id)) } catch (e) { setError(e instanceof Error ? e.message : 'Unable to load job details.') } finally { setLoading(false) }
  }, [id])
  useEffect(() => {
    let active = true
    const run = async () => {
      if (!Number.isInteger(id) || id <= 0) { setError('This job ID is invalid.'); setLoading(false); return }
      try { const result = await getJob(id); if (active) setJob(result) }
      catch (e) { if (active) setError(e instanceof Error ? e.message : 'Unable to load job details.') }
      finally { if (active) setLoading(false) }
    }
    void run()
    return () => { active = false }
  }, [id])

  const setStatus = async (status: ApplicationStatus) => {
    if (!job || status === job.appliedStatus) return
    try { setJob(await changeJobStatus(job.id, status)) } catch (e) { setError(e instanceof Error ? e.message : 'Unable to update application status.') }
  }
  const remove = async () => {
    if (!job) return
    setBusy(true)
    try { await deleteJob(job.id); navigate('/jobs', { replace: true }) }
    catch (e) { setError(e instanceof Error ? e.message : 'Unable to delete job.') }
    finally { setBusy(false) }
  }

  if (loading) return <Loading label="Loading job details…" />
  if (error && !job) return <ErrorState message={error} onRetry={() => void load()} />
  if (!job) return <ErrorState message="Job not found." />

  const salary = job.salaryMin == null && job.salaryMax == null ? 'Not specified' : `${job.salaryMin == null ? '—' : formatINR(job.salaryMin)} – ${job.salaryMax == null ? '—' : formatINR(job.salaryMax)} / year`

  return <div className="content-page detail-page">
    <Link to="/jobs" className="back-link"><ArrowLeft size={15} /> All Jobs</Link>
    {error && <div className="inline-error"><span>{error}</span><button onClick={() => setError('')}>Dismiss</button></div>}
    <section className="job-detail-hero panel"><div className="job-detail-brand"><span className="company-avatar company-avatar-xl">{job.companyName.slice(0, 1).toUpperCase()}</span><div><div className="eyebrow">APPLICATION #{job.id}</div><h1>{job.jobTitle}</h1><p className="page-subtitle"><Link to={`/companies/${job.companyId}`}>{job.companyName}</Link><span className="dot-separator">·</span>{job.location || 'Location not specified'}<span className="dot-separator">·</span>{job.workMode.replace('_', ' ').toLowerCase()}<span className="dot-separator">·</span>{job.jobType.replaceAll('_', ' ').toLowerCase()}</p></div></div><div className="detail-actions"><label className={`status-select status-${job.appliedStatus.toLowerCase()} detail-status-select`}><select aria-label="Update application status" value={job.appliedStatus} onChange={(event) => void setStatus(event.target.value as ApplicationStatus)}>{statuses.map((status) => <option value={status} key={status}>{statusLabels[status]}</option>)}</select></label><Link to={`/jobs/${job.id}/edit`}><Button variant="outline"><Pencil size={15} /> Edit job</Button></Link><Button variant="outline" className="delete-action" onClick={() => setDeleteOpen(true)}><Trash2 size={15} /> Delete</Button></div></section>

    <div className="job-detail-grid"><div className="job-detail-main">
      <section className="panel description-panel"><div className="panel-heading"><div><h2>Job description</h2><p>Original role details</p></div><FileText size={18} className="panel-heading-icon" /></div>{job.jobDescription ? <p className="description-text">{job.jobDescription}</p> : <p className="muted-paragraph">No job description has been saved yet.</p>}
        {job.requiredSkills && <div className="detail-block"><h3>Required skills</h3><div className="skill-chips">{job.requiredSkills.split(/[,\n]/).map((skill) => skill.trim()).filter(Boolean).map((skill) => <span key={skill}>{skill}</span>)}</div></div>}
        {job.eligibilityCriteria && <div className="detail-block"><h3>Eligibility</h3><p>{job.eligibilityCriteria}</p></div>}
      </section>
      <section className="panel interview-panel"><div className="panel-heading"><div><h2>Interview rounds</h2><p>Scheduled time, duration and progress</p></div><Link to="/interviews" className="panel-link">Open interviews <ArrowUpRight size={14} /></Link></div>{job.interviewRounds.length ? <div className="company-job-list">{job.interviewRounds.map((round) => <div className="company-job-row" key={round.id}><div className="company-job-icon"><CalendarDays size={17} /></div><div className="company-job-copy"><strong>{round.roundName}</strong><span>{new Date(round.scheduledAt).toLocaleString()} · {round.durationMinutes} minutes</span></div><span className={`status-dot status-dot-${round.status.toLowerCase()}`}>{round.status.toLowerCase().replace('_', ' ')}</span>{round.meetingUrl && <a href={round.meetingUrl} target="_blank" rel="noreferrer" aria-label={`Open ${round.roundName} meeting link`}><ExternalLink size={14} /></a>}</div>)}</div> : <p className="muted-paragraph">No interview rounds yet. Add rounds when creating a job.</p>}</section>
      <section className="panel interview-panel"><div className="panel-heading"><div><h2>Application timeline</h2><p>System activity for this job</p></div><Link to="/notes" className="panel-link">Open company notes <ArrowUpRight size={14} /></Link></div><BackendUnavailable area="Application timeline" /></section>
    </div><aside className="job-detail-side">
      <section className="panel detail-overview"><div className="panel-heading"><div><h2>Overview</h2></div><BriefcaseBusiness size={17} className="panel-heading-icon" /></div><Info label="Applied date" value={formatDate(job.appliedDate, { day: 'numeric', month: 'long', year: 'numeric' })} icon={<CalendarDays size={15} />} /><Info label="Deadline" value={job.deadline ? deadlineLabel(job) : 'Not set'} sub={job.deadline ? formatDate(job.deadline, { day: 'numeric', month: 'long', year: 'numeric' }) : undefined} icon={<Clock3 size={15} />} tone={job.deadline && !terminalStatuses.includes(job.appliedStatus) ? 'deadline' : ''} /><Info label="Work mode" value={job.workMode.replaceAll('_', ' ').toLowerCase()} icon={<MapPin size={15} />} /><Info label="Salary range" value={salary} icon={<span className="rupee-icon">₹</span>} /><Info label="Priority" value={job.priority.charAt(0) + job.priority.slice(1).toLowerCase()} icon={<span className={`priority-dot priority-${job.priority.toLowerCase()}`} />} /><Info label="Source" value={job.source || 'Not specified'} icon={<Building2 size={15} />} /></section>
      <section className="panel links-panel"><div className="panel-heading"><div><h2>Links</h2><p>Saved job resources</p></div><Link2 size={17} className="panel-heading-icon" /></div>{job.jobUrl ? <a href={job.jobUrl} target="_blank" rel="noreferrer" className="resource-link"><span><ExternalLink size={15} /> Job listing</span><ArrowUpRight size={14} /></a> : <div className="resource-disabled">Job listing not added</div>}{job.applicationUrl ? <a href={job.applicationUrl} target="_blank" rel="noreferrer" className="resource-link"><span><ExternalLink size={15} /> Application page</span><ArrowUpRight size={14} /></a> : <div className="resource-disabled">Application page not added</div>}</section>
      <section className="company-summary-card"><span className="eyebrow">COMPANY</span><Link to={`/companies/${job.companyId}`} className="company-summary-title"><span className="company-avatar">{job.companyName.slice(0, 1).toUpperCase()}</span><strong>{job.companyName}</strong><ArrowUpRight size={15} /></Link><p>View company details and all related job opportunities.</p></section>
    </aside></div>

    <Dialog open={deleteOpen} onOpenChange={setDeleteOpen} title="Delete this job?" description="This permanently removes the job and its related records."><div className="dialog-actions"><Button variant="outline" onClick={() => setDeleteOpen(false)} disabled={busy}>Cancel</Button><Button variant="danger" onClick={() => void remove()} disabled={busy}><Trash2 size={15} />{busy ? 'Deleting…' : 'Delete job'}</Button></div></Dialog>
  </div>
}

function Info({ label, value, sub, icon, tone = '' }: { label: string; value: string; sub?: string; icon: ReactNode; tone?: string }) {
  return <div className={`overview-info ${tone}`}><span className="overview-icon">{icon}</span><div><small>{label}</small><strong>{value}</strong>{sub && <span>{sub}</span>}</div></div>
}
export default JobDetailsPage
