import { useCallback, useEffect, useMemo, useState, type FormEvent } from 'react'
import { ArrowUpRight, BriefcaseBusiness, Building2, Clock3, Eye, Pencil, Plus, Search, Trash2 } from 'lucide-react'
import { Link } from 'react-router-dom'
import { Button } from '../components/ui/button'
import { Dialog } from '../components/ui/dialog'
import { EmptyState, ErrorState, Loading } from '../components/Feedback'
import { createJobNote, deleteJobNote, listAllJobs, listCompanies, listNotes, updateJobNote, type Company, type Job, type JobNote } from '../lib/api'

const noteDateFormat = new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short' })

function fetchNotesWorkspace() {
  return Promise.all([listCompanies(), listAllJobs(), listNotes()])
}

function NotesPage() {
  const [companies, setCompanies] = useState<Company[]>([])
  const [jobs, setJobs] = useState<Job[]>([])
  const [notes, setNotes] = useState<JobNote[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [search, setSearch] = useState('')
  const [companyFilter, setCompanyFilter] = useState('all')
  const [editorOpen, setEditorOpen] = useState(false)
  const [previewingDraft, setPreviewingDraft] = useState(false)
  const [editingNote, setEditingNote] = useState<JobNote | null>(null)
  const [deletingNote, setDeletingNote] = useState<JobNote | null>(null)
  const [draftCompanyId, setDraftCompanyId] = useState('')
  const [draftJobId, setDraftJobId] = useState('')
  const [draftText, setDraftText] = useState('')
  const [formError, setFormError] = useState('')
  const [deleteError, setDeleteError] = useState('')
  const [saving, setSaving] = useState(false)
  const [deleting, setDeleting] = useState(false)

  const load = useCallback(async () => {
    setLoading(true)
    setError('')
    try {
      const [companyRows, jobRows, noteRows] = await fetchNotesWorkspace()
      setCompanies(companyRows)
      setJobs(jobRows)
      setNotes(noteRows)
    } catch (cause) {
      setError(cause instanceof Error ? cause.message : 'Unable to load notes.')
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    let active = true
    void fetchNotesWorkspace().then(([companyRows, jobRows, noteRows]) => {
      if (!active) return
      setCompanies(companyRows)
      setJobs(jobRows)
      setNotes(noteRows)
    }).catch((cause: unknown) => {
      if (active) setError(cause instanceof Error ? cause.message : 'Unable to load notes.')
    }).finally(() => {
      if (active) setLoading(false)
    })
    return () => { active = false }
  }, [])

  const companiesWithJobs = useMemo(() => companies
    .map((company) => ({ company, jobs: jobs.filter((job) => job.companyId === company.id) }))
    .filter((group) => group.jobs.length > 0), [companies, jobs])

  const visibleGroups = useMemo(() => {
    const query = search.trim().toLowerCase()
    return companiesWithJobs
      .filter(({ company }) => companyFilter === 'all' || String(company.id) === companyFilter)
      .map(({ company, jobs: companyJobs }) => ({
        company,
        jobs: companyJobs.map((job) => ({
          job,
          notes: notes.filter((note) => note.jobId === job.id && (!query
            || `${note.note} ${note.jobTitle} ${note.companyName}`.toLowerCase().includes(query))),
        })).filter((group) => group.notes.length > 0),
      }))
      .filter((group) => group.jobs.length > 0)
  }, [companiesWithJobs, companyFilter, notes, search])

  const visibleNoteCount = visibleGroups.reduce((total, group) => total + group.jobs.reduce((subtotal, job) => subtotal + job.notes.length, 0), 0)
  const jobsForDraftCompany = jobs.filter((job) => String(job.companyId) === draftCompanyId)

  const startNewNote = () => {
    const initialGroup = companiesWithJobs.find(({ company }) => String(company.id) === companyFilter)
      || companiesWithJobs[0]
    const initialJob = initialGroup?.jobs[0]
    setEditingNote(null)
    setPreviewingDraft(false)
    setDraftCompanyId(initialGroup ? String(initialGroup.company.id) : '')
    setDraftJobId(initialJob ? String(initialJob.id) : '')
    setDraftText('')
    setFormError('')
    setEditorOpen(true)
  }

  const startEditingNote = (note: JobNote) => {
    setEditingNote(note)
    setPreviewingDraft(false)
    setDraftCompanyId(String(note.companyId))
    setDraftJobId(String(note.jobId))
    setDraftText(note.note)
    setFormError('')
    setEditorOpen(true)
  }

  const closeEditor = (open: boolean) => {
    setEditorOpen(open)
    if (!open) {
      setEditingNote(null)
      setPreviewingDraft(false)
    }
  }

  const saveNote = async (event: FormEvent) => {
    event.preventDefault()
    const content = draftText.trim()
    if (!content || (!editingNote && !draftJobId)) {
      setFormError(!content ? 'Enter note content before saving.' : 'Choose a job for this note.')
      return
    }

    setSaving(true)
    setFormError('')
    try {
      const saved = editingNote
        ? await updateJobNote(editingNote.id, { note: content })
        : await createJobNote(Number(draftJobId), { note: content })
      setNotes((current) => [saved, ...current.filter((note) => note.id !== saved.id)]
        .sort((left, right) => right.updatedAt.localeCompare(left.updatedAt)))
      setEditorOpen(false)
      setEditingNote(null)
      setPreviewingDraft(false)
    } catch (cause) {
      setFormError(cause instanceof Error ? cause.message : 'Unable to save note.')
    } finally {
      setSaving(false)
    }
  }

  const removeNote = async () => {
    if (!deletingNote) return
    setDeleting(true)
    setDeleteError('')
    try {
      await deleteJobNote(deletingNote.id)
      setNotes((current) => current.filter((note) => note.id !== deletingNote.id))
      setDeletingNote(null)
    } catch (cause) {
      setDeleteError(cause instanceof Error ? cause.message : 'Unable to delete note.')
    } finally {
      setDeleting(false)
    }
  }

  if (loading) return <Loading label="Loading company notes…" />
  if (error) return <ErrorState message={error} onRetry={() => void load()} />

  return <div className="content-page notes-page">
    <section className="page-heading-row">
      <div><div className="eyebrow">KEEP CONTEXT CLOSE</div><h1>Notes</h1><p className="page-subtitle">Keep research and follow-ups with the job, organized by company.</p></div>
      <Button onClick={startNewNote} disabled={jobs.length === 0}><Plus size={17} /> New note</Button>
    </section>

    {jobs.length === 0 ? <section className="panel notes-empty-panel">
      <EmptyState title="Add a job before taking notes" message="Notes belong to a specific job and will be grouped under its company here." action={<Link to="/jobs/new"><Button><BriefcaseBusiness size={15} /> Add a job</Button></Link>} />
    </section> : <>
      <section className="panel notes-toolbar">
        <label className="table-search notes-search"><Search size={16} /><input value={search} onChange={(event) => setSearch(event.target.value)} placeholder="Search notes, jobs or companies" aria-label="Search notes, jobs or companies" /></label>
        <label className="notes-company-filter"><Building2 size={15} /><span className="sr-only">Filter by company</span><select value={companyFilter} onChange={(event) => setCompanyFilter(event.target.value)} aria-label="Filter notes by company"><option value="all">All companies</option>{companiesWithJobs.map(({ company }) => <option key={company.id} value={company.id}>{company.companyName}</option>)}</select></label>
        <span className="notes-count">{visibleNoteCount} {visibleNoteCount === 1 ? 'note' : 'notes'}</span>
      </section>

      {visibleGroups.length ? <div className="notes-company-groups">
        {visibleGroups.map(({ company, jobs: companyJobs }) => <section className="panel notes-company-group" key={company.id}>
          <header className="notes-company-heading">
            <span className="company-avatar"><Building2 size={17} /></span>
            <div><h2>{company.companyName}</h2><span>{companyJobs.reduce((count, job) => count + job.notes.length, 0)} notes across {companyJobs.length} {companyJobs.length === 1 ? 'job' : 'jobs'}</span></div>
            <Link to={`/companies/${company.id}`} aria-label={`View ${company.companyName}`}><ArrowUpRight size={16} /></Link>
          </header>
          <div className="notes-company-jobs">
            {companyJobs.map(({ job, notes: jobNotes }) => <section className="notes-job-group" key={job.id}>
              <header className="notes-job-heading"><Link to={`/jobs/${job.id}`}><BriefcaseBusiness size={14} /><strong>{job.jobTitle}</strong><ArrowUpRight size={13} /></Link><span>{jobNotes.length} {jobNotes.length === 1 ? 'note' : 'notes'}</span></header>
              <div className="notes-card-list">
                {jobNotes.map((note) => <article className="notes-card" key={note.id}>
                  <p>{note.note}</p>
                  <footer><span><Clock3 size={13} /> Updated {noteDateFormat.format(new Date(note.updatedAt))}</span><div>
                    <button className="icon-button" type="button" aria-label={`Edit note for ${job.jobTitle}`} onClick={() => startEditingNote(note)}><Pencil size={14} /></button>
                    <button className="icon-button icon-danger" type="button" aria-label={`Delete note for ${job.jobTitle}`} onClick={() => { setDeleteError(''); setDeletingNote(note) }}><Trash2 size={14} /></button>
                  </div></footer>
                </article>)}
              </div>
            </section>)}
          </div>
        </section>)}
      </div> : <section className="panel notes-empty-panel"><EmptyState title={search ? 'No matching notes' : 'No notes for this company yet'} message={search ? 'Try another search or change the company filter.' : 'Create a note for one of this company’s jobs to start keeping context here.'} action={<Button variant="outline" onClick={startNewNote}><Plus size={15} /> New note</Button>} /></section>}
    </>}

    <Dialog open={editorOpen} onOpenChange={closeEditor} title={editingNote ? 'Edit note' : 'Add a company note'} description="Notes stay attached to a job and are grouped under its company.">
      <form className="form-stack" onSubmit={(event) => void saveNote(event)}>
        <label className="form-field"><span>Company <em> *</em></span><select value={draftCompanyId} disabled={!!editingNote} required onChange={(event) => {
          const companyId = event.target.value
          const firstJob = jobs.find((job) => String(job.companyId) === companyId)
          setDraftCompanyId(companyId)
          setDraftJobId(firstJob ? String(firstJob.id) : '')
        }}><option value="">Choose a company</option>{companiesWithJobs.map(({ company }) => <option key={company.id} value={company.id}>{company.companyName}</option>)}</select></label>
        <label className="form-field"><span>Job <em> *</em></span><select value={draftJobId} disabled={!!editingNote || !draftCompanyId} required onChange={(event) => setDraftJobId(event.target.value)}><option value="">Choose a job</option>{jobsForDraftCompany.map((job) => <option key={job.id} value={job.id}>{job.jobTitle}</option>)}</select></label>
        <label className="form-field"><span>Note <em> *</em></span>{previewingDraft
          ? <div className="note-draft-preview" aria-label="Note preview"><div><Eye size={14} /> Preview</div><p>{draftText}</p></div>
          : <textarea autoFocus={!editingNote} rows={6} value={draftText} onChange={(event) => setDraftText(event.target.value)} maxLength={16000} required placeholder="Recruiter follow-up, company research, interview prep…" />}</label>
        <div className="note-preview-toggle-row"><Button variant="outline" size="sm" type="button" onClick={() => setPreviewingDraft((current) => !current)} disabled={!draftText.trim() || saving}><Eye size={14} />{previewingDraft ? 'Edit note' : 'Preview note'}</Button><span>Preview your note before saving it to the database.</span></div>
        {formError && <div className="form-error" role="alert">{formError}</div>}
        <div className="dialog-actions"><Button variant="outline" type="button" onClick={() => closeEditor(false)} disabled={saving}>Cancel</Button><Button type="submit" disabled={saving || jobs.length === 0}>{saving ? 'Saving…' : editingNote ? 'Save changes' : 'Save note'}</Button></div>
      </form>
    </Dialog>

    <Dialog open={!!deletingNote} onOpenChange={(open) => !open && setDeletingNote(null)} title="Delete this note?" description="This note will be permanently removed.">
      {deleteError && <div className="form-error" role="alert">{deleteError}</div>}
      <div className="dialog-actions"><Button variant="outline" onClick={() => setDeletingNote(null)} disabled={deleting}>Cancel</Button><Button variant="danger" onClick={() => void removeNote()} disabled={deleting}><Trash2 size={15} />{deleting ? 'Deleting…' : 'Delete note'}</Button></div>
    </Dialog>
  </div>
}

export default NotesPage
