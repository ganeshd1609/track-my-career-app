import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { Clipboard, LoaderCircle, Mail, Plus, Send, Sparkles } from 'lucide-react'
import { Link } from 'react-router-dom'
import { EmptyState, ErrorState, Loading } from '../components/Feedback'
import { Button } from '../components/ui/button'
import { generateColdEmail, listAllJobs, type CoverLetterChatMessage, type CoverLetterTone, type Job } from '../lib/api'

type ChatEntry =
  | { id: string; role: 'user'; content: string }
  | { id: string; role: 'assistant'; subject: string; body: string }

const tones: { value: CoverLetterTone; label: string }[] = [
  { value: 'PROFESSIONAL', label: 'Professional' },
  { value: 'CONFIDENT', label: 'Confident' },
  { value: 'FRIENDLY', label: 'Friendly' },
  { value: 'CONCISE', label: 'Concise' },
]

function CoverLettersPage() {
  const [jobs, setJobs] = useState<Job[]>([])
  const [selectedJobId, setSelectedJobId] = useState('')
  const [tone, setTone] = useState<CoverLetterTone>('PROFESSIONAL')
  const [messages, setMessages] = useState<ChatEntry[]>([])
  const [prompt, setPrompt] = useState('')
  const [loadingJobs, setLoadingJobs] = useState(true)
  const [jobsError, setJobsError] = useState('')
  const [chatError, setChatError] = useState('')
  const [copyError, setCopyError] = useState('')
  const [sending, setSending] = useState(false)
  const [copiedId, setCopiedId] = useState('')

  useEffect(() => {
    let active = true
    void listAllJobs().then((result) => {
      if (active) setJobs(result)
    }).catch((cause: unknown) => {
      if (active) setJobsError(cause instanceof Error ? cause.message : 'Unable to load jobs.')
    }).finally(() => {
      if (active) setLoadingJobs(false)
    })
    return () => { active = false }
  }, [])

  const selectedJob = useMemo(() => jobs.find((job) => String(job.id) === selectedJobId), [jobs, selectedJobId])

  const startNewChat = () => {
    if (sending) return
    if (messages.length > 0 && !window.confirm('Start a new temporary chat? The current chat and draft will be cleared.')) return
    setMessages([])
    setPrompt('')
    setChatError('')
    setCopyError('')
    setCopiedId('')
  }

  const sendMessage = async (event: FormEvent) => {
    event.preventDefault()
    const content = prompt.trim()
    if (!selectedJob || !content || sending) return
    if (messages.length >= 16) {
      setChatError('This chat has reached its turn limit. Start a new chat to continue.')
      return
    }

    const userEntry: ChatEntry = { id: crypto.randomUUID(), role: 'user', content }
    const nextMessages = [...messages, userEntry]
    const requestMessages: CoverLetterChatMessage[] = nextMessages.map((message) => ({
      role: message.role === 'user' ? 'USER' : 'ASSISTANT',
      content: message.role === 'user' ? message.content : `Subject: ${message.subject}\n\n${message.body}`,
    }))

    setMessages(nextMessages)
    setPrompt('')
    setChatError('')
    setCopyError('')
    setSending(true)
    try {
      const draft = await generateColdEmail({ jobId: selectedJob.id, tone, messages: requestMessages })
      setMessages((current) => [...current, {
        id: crypto.randomUUID(),
        role: 'assistant',
        subject: draft.subject,
        body: draft.body,
      }])
    } catch (cause) {
      setMessages(messages)
      setPrompt(content)
      setChatError(cause instanceof Error ? cause.message : 'Unable to generate the cold email.')
    } finally {
      setSending(false)
    }
  }

  const updateDraft = (id: string, field: 'subject' | 'body', value: string) => {
    setMessages((current) => current.map((message) => {
      if (message.id !== id || message.role !== 'assistant') return message
      return field === 'subject' ? { ...message, subject: value } : { ...message, body: value }
    }))
    setCopiedId('')
  }

  const copyDraft = async (message: Extract<ChatEntry, { role: 'assistant' }>) => {
    setCopyError('')
    try {
      await navigator.clipboard.writeText(`Subject: ${message.subject}\n\n${message.body}`)
      setCopiedId(message.id)
    } catch {
      setCopyError('Clipboard access was denied. Select the subject and email text to copy it manually.')
    }
  }

  if (loadingJobs) return <Loading label="Loading jobs for recruiter outreach…" />
  if (jobsError) return <ErrorState message={jobsError} onRetry={() => window.location.reload()} />

  return <div className="content-page cover-letter-page">
    <section className="page-heading-row">
      <div><div className="eyebrow">RECRUITER OUTREACH</div><h1>Cover Letters</h1><p className="page-subtitle">Chat with AI to draft a tailored cold email for a job.</p></div>
      {messages.length > 0 && <Button variant="outline" onClick={startNewChat} disabled={sending}><Plus size={16} /> New chat</Button>}
    </section>

    {jobs.length === 0 ? <section className="panel cover-letter-empty">
      <EmptyState title="Add a job to get started" message="Choose a tracked job and use its details to draft recruiter outreach." action={<Link to="/jobs/new"><Button><Plus size={15} /> Add a job</Button></Link>} />
    </section> : <>
      <section className="panel cover-letter-controls">
        <label className="form-field"><span>Select a job <em>*</em></span><select value={selectedJobId} disabled={messages.length > 0 || sending} onChange={(event) => setSelectedJobId(event.target.value)}><option value="">Choose a job</option>{jobs.map((job) => <option key={job.id} value={job.id}>{job.jobTitle} — {job.companyName}</option>)}</select></label>
        <label className="form-field"><span>Email tone</span><select value={tone} onChange={(event) => setTone(event.target.value as CoverLetterTone)}>{tones.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}</select></label>
        {selectedJob && <div className="cover-letter-selected-job"><span className="eyebrow">WRITING TO</span><strong>{selectedJob.companyName}</strong><span>{selectedJob.jobTitle}</span></div>}
      </section>

      <section className="panel cover-letter-chat" aria-label="Cold email chat">
        <div className="cover-letter-chat-history" aria-live="polite">
          {messages.length === 0 ? <div className="cover-letter-welcome">
            <span className="cover-letter-welcome-icon"><Mail size={22} /></span>
            <h2>Start your recruiter email</h2>
            <p>Select a job above, then tell the assistant what to include. Share your relevant experience or ask for a concise introduction. The assistant will use the role details and your information without inventing qualifications.</p>
          </div> : messages.map((message) => message.role === 'user'
            ? <article className="cover-letter-chat-message user-message" key={message.id}><span className="chat-message-label">You</span><p>{message.content}</p></article>
            : <article className="cover-letter-chat-message assistant-message" key={message.id}>
              <div className="assistant-message-heading"><span className="assistant-avatar"><Sparkles size={15} /></span><div><strong>Cold email draft</strong><span>Review and edit before sending</span></div></div>
              <label className="form-field"><span>Subject</span><input value={message.subject} maxLength={255} onChange={(event) => updateDraft(message.id, 'subject', event.target.value)} /></label>
              <label className="form-field"><span>Email</span><textarea rows={7} value={message.body} maxLength={6000} onChange={(event) => updateDraft(message.id, 'body', event.target.value)} /></label>
              <div className="cover-letter-draft-actions"><span>Editable draft</span><Button size="sm" variant="outline" onClick={() => void copyDraft(message)} disabled={!message.subject.trim() && !message.body.trim()}><Clipboard size={14} />{copiedId === message.id ? 'Copied' : 'Copy email'}</Button></div>
            </article>)}
          {sending && <div className="cover-letter-thinking"><LoaderCircle className="spin" size={17} /><span>Preparing a draft for {selectedJob?.companyName}…</span></div>}
        </div>

        {chatError && <div className="cover-letter-chat-error" role="alert">{chatError}</div>}
        {copyError && <div className="cover-letter-chat-error" role="alert">{copyError}</div>}

        <form className="cover-letter-composer" onSubmit={(event) => void sendMessage(event)}>
          <label className="sr-only" htmlFor="cover-letter-prompt">What should the email say?</label>
          <textarea id="cover-letter-prompt" rows={3} value={prompt} onChange={(event) => setPrompt(event.target.value)} maxLength={4000} disabled={!selectedJob || sending || messages.length >= 16} placeholder={selectedJob ? 'Tell the assistant what to include or how to revise the email…' : 'Choose a job above to start a chat…'} />
          <div className="cover-letter-composer-footer"><span>{messages.length >= 16 ? 'Start a new chat to continue.' : 'Include only details you want in your recruiter email.'}</span><Button type="submit" disabled={!selectedJob || !prompt.trim() || sending || messages.length >= 16}><Send size={15} />{sending ? 'Generating…' : messages.length ? 'Send' : 'Generate email'}</Button></div>
        </form>
      </section>
      <p className="cover-letter-privacy-note"><Sparkles size={14} /> Chat and drafts are temporary and aren’t saved. Copy your final email to keep it.</p>
    </>}
  </div>
}

export default CoverLettersPage
