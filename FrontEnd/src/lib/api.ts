import { supabase } from './auth'

export type ApplicationStatus =
  | 'PLANNED' | 'SAVED' | 'APPLIED' | 'ASSESSMENT' | 'INTERVIEW'
  | 'OFFER' | 'ACCEPTED' | 'REJECTED' | 'WITHDRAWN' | 'ON_HOLD'
export type WorkMode = 'ONSITE' | 'HYBRID' | 'REMOTE' | 'NOT_SPECIFIED'
export type JobType = 'FULL_TIME' | 'INTERNSHIP' | 'CONTRACT' | 'PART_TIME' | 'OTHER'
export type JobPriority = 'LOW' | 'MEDIUM' | 'HIGH'
export type InterviewRoundStatus = 'SCHEDULED' | 'COMPLETED' | 'CANCELLED' | 'RESCHEDULED'

export interface InterviewRound {
  id: string
  jobId: number
  roundName: string
  status: InterviewRoundStatus
  scheduledAt: string
  durationMinutes: number
  meetingUrl: string | null
  jobTitle: string
  companyName: string
}

export type InterviewRoundInput = Omit<InterviewRound, 'id' | 'jobId' | 'jobTitle' | 'companyName'>

export interface Job {
  id: number
  jobTitle: string
  jobDescription: string | null
  appliedStatus: ApplicationStatus
  appliedDate: string | null
  deadline: string | null
  jobUrl: string | null
  applicationUrl: string | null
  companyId: number
  companyName: string
  location: string | null
  workMode: WorkMode
  jobType: JobType
  requiredSkills: string | null
  eligibilityCriteria: string | null
  salaryMin: number | null
  salaryMax: number | null
  source: string | null
  priority: JobPriority
  createdAt: string
  updatedAt: string
  interviewRounds: InterviewRound[]
}

export interface PagedResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface Company {
  id: number
  companyName: string
  about: string | null
  websiteUrl: string | null
  careersUrl: string | null
  location: string | null
  industry: string | null
}

export interface JobNote {
  id: string
  jobId: number
  jobTitle: string
  companyId: number
  companyName: string
  note: string
  createdAt: string
  updatedAt: string
}

export interface JobNoteInput {
  note: string
}

export type CoverLetterTone = 'PROFESSIONAL' | 'CONFIDENT' | 'FRIENDLY' | 'CONCISE'
export type CoverLetterChatRole = 'USER' | 'ASSISTANT'

export interface CoverLetterChatMessage {
  role: CoverLetterChatRole
  content: string
}

export interface ColdEmailChatInput {
  jobId: number
  tone: CoverLetterTone
  messages: CoverLetterChatMessage[]
}

export interface ColdEmailDraft {
  subject: string
  body: string
}

export interface JobListingAutofill {
  found: boolean
  jobTitle: string | null
  companyName: string | null
  location: string | null
  jobDescription: string | null
  requiredSkills: string | null
  eligibilityCriteria: string | null
  salaryMin: number | null
  salaryMax: number | null
  workMode: WorkMode | null
  jobType: JobType | null
  applicationUrl: string | null
  message: string | null
}

export type JobInput = Omit<Job, 'id' | 'companyName' | 'createdAt' | 'updatedAt' | 'interviewRounds'> & {
  interviewRounds?: InterviewRoundInput[]
}
export type JobUpdateInput = Omit<JobInput, 'appliedStatus'>
export type CompanyInput = Omit<Company, 'id'>

export class ApiError extends Error {
  status: number
  errors?: Record<string, string>

  constructor(message: string, status: number, errors?: Record<string, string>) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.errors = errors
  }
}

const API_BASE = (import.meta.env.VITE_API_BASE_URL || '/api/v1').replace(/\/$/, '')

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const session = supabase && (await supabase.auth.getSession()).data.session
  if (!session?.access_token) throw new ApiError('Sign in to access your workspace.', 401)
  const headers = new Headers(init?.headers)
  headers.set('Content-Type', 'application/json')
  headers.set('Authorization', `Bearer ${session.access_token}`)
  let response: Response
  try {
    response = await fetch(`${API_BASE}${path}`, {
      ...init,
      headers,
      cache: 'no-store',
    })
  } catch {
    throw new ApiError('Cannot reach the backend. Make sure Spring Boot is running on port 8081.', 0)
  }

  if (!response.ok) {
    const payload = await response.json().catch(() => null) as {
      detail?: string
      message?: string
      errors?: Record<string, string>
    } | null
    throw new ApiError(payload?.detail || payload?.message || `Request failed (${response.status}).`, response.status, payload?.errors)
  }
  if (response.status === 204) return undefined as T
  return response.json() as Promise<T>
}

export interface JobQuery {
  page?: number
  size?: number
  search?: string
  status?: ApplicationStatus | ''
  companyId?: number
  deadlineFrom?: string
  deadlineTo?: string
  sortBy?: string
  sortDirection?: 'asc' | 'desc'
}

export async function listJobs(query: JobQuery = {}) {
  const params = new URLSearchParams()
  for (const [key, value] of Object.entries({ page: 0, size: 10, sortBy: 'createdAt', sortDirection: 'desc', ...query })) {
    if (value !== undefined && value !== '') params.set(key, String(value))
  }
  return request<PagedResponse<Job>>(`/jobs?${params.toString()}`)
}

export async function listAllJobs() {
  const first = await listJobs({ page: 0, size: 50 })
  if (first.totalPages <= 1) return first.content
  const rest = await Promise.all(Array.from({ length: first.totalPages - 1 }, (_, index) => listJobs({ page: index + 1, size: 50 })))
  return [...first.content, ...rest.flatMap((page) => page.content)]
}

export const getJob = (id: number) => request<Job>(`/jobs/${id}`)
export const createJob = (input: JobInput) => request<Job>('/jobs', { method: 'POST', body: JSON.stringify(input) })
export const updateJob = (id: number, input: JobUpdateInput) => request<Job>(`/jobs/${id}`, { method: 'PUT', body: JSON.stringify(input) })
export const changeJobStatus = (id: number, status: ApplicationStatus) => request<Job>(`/jobs/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) })
export const deleteJob = (id: number) => request<void>(`/jobs/${id}`, { method: 'DELETE' })

export const listNotes = () => request<JobNote[]>('/notes')
export const listJobNotes = (jobId: number) => request<JobNote[]>(`/jobs/${jobId}/notes`)
export const createJobNote = (jobId: number, input: JobNoteInput) => request<JobNote>(`/jobs/${jobId}/notes`, { method: 'POST', body: JSON.stringify(input) })
export const updateJobNote = (id: string, input: JobNoteInput) => request<JobNote>(`/notes/${id}`, { method: 'PUT', body: JSON.stringify(input) })
export const deleteJobNote = (id: string) => request<void>(`/notes/${id}`, { method: 'DELETE' })

export const generateColdEmail = (input: ColdEmailChatInput) => request<ColdEmailDraft>('/cover-letters/generate', {
  method: 'POST', body: JSON.stringify(input),
})

export const listInterviewRounds = (jobId: number) => request<InterviewRound[]>(`/jobs/${jobId}/interviews`)
export const createInterviewRound = (jobId: number, input: InterviewRoundInput) => request<InterviewRound>(`/jobs/${jobId}/interviews`, { method: 'POST', body: JSON.stringify(input) })
export const updateInterviewRound = (jobId: number, interviewId: string, input: InterviewRoundInput) => request<InterviewRound>(`/jobs/${jobId}/interviews/${interviewId}`, { method: 'PUT', body: JSON.stringify(input) })
export const deleteInterviewRound = (jobId: number, interviewId: string) => request<void>(`/jobs/${jobId}/interviews/${interviewId}`, { method: 'DELETE' })
export const listAllInterviews = () => request<InterviewRound[]>('/interviews')

export const autofillJobListing = (url: string) => request<JobListingAutofill>('/job-listings/autofill', {
  method: 'POST', body: JSON.stringify({ url }),
})

export const listCompanies = () => request<Company[]>('/companies')
export const getCompany = (id: number) => request<Company>(`/companies/${id}`)
export const createCompany = (input: CompanyInput) => request<Company>('/companies', { method: 'POST', body: JSON.stringify(input) })
export const updateCompany = (id: number, input: CompanyInput) => request<Company>(`/companies/${id}`, { method: 'PUT', body: JSON.stringify(input) })
export const deleteCompany = (id: number) => request<void>(`/companies/${id}`, { method: 'DELETE' })
