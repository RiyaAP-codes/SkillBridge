import { useEffect, useState } from 'react'
import {
  ArrowDownRight,
  ArrowUpRight,
  Award,
  BookOpenCheck,
  BriefcaseBusiness,
  Building2,
  Check,
  ChevronDown,
  CircleHelp,
  Clock3,
  ExternalLink,
  FilePlus2,
  Filter,
  LayoutDashboard,
  LogOut,
  Pencil,
  Plus,
  Search,
  ShieldCheck,
  Sparkles,
  Target,
  Trash2,
  X,
} from 'lucide-react'
import { apiRequest } from './api'
import StudentFeatures from './StudentFeatures'
import './skillbridge.css'

const TOKEN_KEY = 'skillbridge.token'
const USER_KEY = 'skillbridge.username'
const statusOptions = ['SAVED', 'APPLIED', 'INTERVIEW', 'OFFER', 'REJECTED']
const dataRoutes = {
  internships: '/api/internships',
  skills: '/api/skills',
  goals: '/api/goals',
  projects: '/api/projects',
  achievements: '/api/achievements',
}
const pageLabels = {
  overview: 'Overview',
  internships: 'Internships',
  skills: 'My Skills',
  'skill-gaps': 'Skill-Gap Analysis',
  goals: 'Learning Goals',
  portfolio: 'Projects & Certificates',
}

async function fetchDashboardData(token) {
  const entries = Object.entries(dataRoutes)
  const results = await Promise.allSettled(entries.map(([, path]) => apiRequest(path, { token })))
  const data = {}
  const failures = []
  results.forEach((result, index) => {
    const [key] = entries[index]
    if (result.status === 'fulfilled') data[key] = Array.isArray(result.value) ? result.value : []
    else failures.push(`${pageLabels[key] || key}: ${result.reason.message}`)
  })
  return { data, failures }
}

function readUsername(token) {
  try {
    const encoded = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    return JSON.parse(window.atob(encoded)).sub || 'Student'
  } catch {
    return 'Student'
  }
}

function formatDeadline(value) {
  if (!value) return 'No deadline'
  const parsed = new Date(`${value}T00:00:00`)
  return Number.isNaN(parsed.getTime())
    ? value
    : parsed.toLocaleDateString('en-US', { month: 'short', day: 'numeric' })
}

function initials(name) {
  return name
    .split(/[\s._-]+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((part) => part[0].toUpperCase())
    .join('') || 'SB'
}

function statusLabel(status) {
  return status.charAt(0) + status.slice(1).toLowerCase()
}

export default function SkillBridgeApp() {
  const [token, setToken] = useState(() => sessionStorage.getItem(TOKEN_KEY))
  const [username, setUsername] = useState(
    () => sessionStorage.getItem(USER_KEY) || readUsername(sessionStorage.getItem(TOKEN_KEY) || ''),
  )
  const [authMode, setAuthMode] = useState('login')
  const [authError, setAuthError] = useState('')
  const [page, setPage] = useState('overview')
  const [internships, setInternships] = useState([])
  const [skills, setSkills] = useState([])
  const [goals, setGoals] = useState([])
  const [projects, setProjects] = useState([])
  const [achievements, setAchievements] = useState([])
  const [loading, setLoading] = useState(() => Boolean(sessionStorage.getItem(TOKEN_KEY)))
  const [loadError, setLoadError] = useState('')
  const [notice, setNotice] = useState('')
  const [query, setQuery] = useState('')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [dialogOpen, setDialogOpen] = useState(false)
  const [editing, setEditing] = useState(null)
  const [saving, setSaving] = useState(false)
  const [formError, setFormError] = useState('')

  useEffect(() => {
    const handleUnauthorized = () => {
      sessionStorage.removeItem(TOKEN_KEY)
      sessionStorage.removeItem(USER_KEY)
      setToken(null)
      setUsername('')
      setLoading(false)
      setInternships([])
      setSkills([])
      setGoals([])
      setProjects([])
      setAchievements([])
      setAuthError('Your session expired. Sign in again to continue.')
    }
    window.addEventListener('skillbridge:unauthorized', handleUnauthorized)
    return () => window.removeEventListener('skillbridge:unauthorized', handleUnauthorized)
  }, [])

  useEffect(() => {
    if (!token) return undefined
    let active = true
    fetchDashboardData(token)
      .then(({ data, failures }) => {
        if (!active) return
        setInternships(data.internships || [])
        setSkills(data.skills || [])
        setGoals(data.goals || [])
        setProjects(data.projects || [])
        setAchievements(data.achievements || [])
        setLoadError(failures.join(' '))
      })
      .catch((error) => {
        if (active) setLoadError(error.message)
      })
      .finally(() => {
        if (active) setLoading(false)
      })
    return () => {
      active = false
    }
  }, [token])

  useEffect(() => {
    if (!dialogOpen) return undefined
    const closeOnEscape = (event) => {
      if (event.key === 'Escape' && !saving) {
        setDialogOpen(false)
        setEditing(null)
        setFormError('')
      }
    }
    window.addEventListener('keydown', closeOnEscape)
    return () => window.removeEventListener('keydown', closeOnEscape)
  }, [dialogOpen, saving])

  async function handleAuth(event) {
    event.preventDefault()
    const formData = new FormData(event.currentTarget)
    const values = {
      username: String(formData.get('username')).trim(),
      password: String(formData.get('password')),
    }
    setAuthError('')
    setSaving(true)
    try {
      if (authMode === 'register') {
        await apiRequest('/register', { method: 'POST', body: values })
      }
      const response = await apiRequest('/login', { method: 'POST', body: values })
      sessionStorage.setItem(TOKEN_KEY, response.token)
      sessionStorage.setItem(USER_KEY, values.username)
      setUsername(values.username)
      setLoadError('')
      setLoading(true)
      setToken(response.token)
    } catch (error) {
      setAuthError(error.message)
    } finally {
      setSaving(false)
    }
  }

  function signOut() {
    sessionStorage.removeItem(TOKEN_KEY)
    sessionStorage.removeItem(USER_KEY)
    setToken(null)
    setUsername('')
    setLoading(false)
    setInternships([])
    setSkills([])
    setGoals([])
    setProjects([])
    setAchievements([])
    setLoadError('')
    setPage('overview')
  }

  function openCreate() {
    setEditing(null)
    setFormError('')
    setDialogOpen(true)
  }

  function openEdit(internship) {
    setEditing(internship)
    setFormError('')
    setDialogOpen(true)
  }

  function closeDialog() {
    if (saving) return
    setDialogOpen(false)
    setEditing(null)
    setFormError('')
  }

  async function refreshInternships() {
    const { data, failures } = await fetchDashboardData(token)
    setInternships(data.internships || [])
    setSkills(data.skills || [])
    setGoals(data.goals || [])
    setProjects(data.projects || [])
    setAchievements(data.achievements || [])
    setLoadError(failures.join(' '))
  }

  async function saveInternship(event) {
    event.preventDefault()
    const formData = new FormData(event.currentTarget)
    const internship = Object.fromEntries(formData.entries())
    internship.company = internship.company.trim()
    internship.role = internship.role.trim()
    internship.requiredSkills = internship.requiredSkills.trim()
    internship.jobUrl = internship.jobUrl.trim()
    setSaving(true)
    setFormError('')
    setNotice('')
    try {
      await apiRequest(
        editing ? `/api/internships/${editing.id}` : '/api/internships',
        { token, method: editing ? 'PUT' : 'POST', body: internship },
      )
      await refreshInternships()
      setDialogOpen(false)
      setEditing(null)
      setNotice(editing ? 'Internship updated.' : 'Internship added to your tracker.')
    } catch (error) {
      setFormError(error.message)
    } finally {
      setSaving(false)
    }
  }

  async function deleteInternship(internship) {
    const confirmed = window.confirm(`Delete ${internship.role} at ${internship.company}?`)
    if (!confirmed) return
    setNotice('')
    setLoadError('')
    try {
      await apiRequest(`/api/internships/${internship.id}`, { token, method: 'DELETE' })
      setInternships((items) => items.filter((item) => item.id !== internship.id))
      setNotice('Internship removed from your tracker.')
    } catch (error) {
      setLoadError(error.message)
    }
  }

  if (!token) {
    return (
      <AuthScreen
        mode={authMode}
        error={authError}
        loading={saving}
        onModeChange={(mode) => {
          setAuthMode(mode)
          setAuthError('')
        }}
        onSubmit={handleAuth}
      />
    )
  }

  const counts = internships.reduce(
    (total, internship) => {
      const status = (internship.status || 'APPLIED').toUpperCase()
      total.all += 1
      if (status === 'APPLIED' || status === 'SAVED') total.active += 1
      if (status === 'INTERVIEW') total.interviews += 1
      if (status === 'OFFER') total.offers += 1
      return total
    },
    { all: 0, active: 0, interviews: 0, offers: 0 },
  )

  const filteredInternships = internships.filter((internship) => {
    const matchesStatus =
      statusFilter === 'ALL' || (internship.status || 'APPLIED').toUpperCase() === statusFilter
    const searchText = `${internship.company} ${internship.role} ${internship.requiredSkills}`.toLowerCase()
    return matchesStatus && searchText.includes(query.toLowerCase().trim())
  })
  const visibleInternships = page === 'overview' ? filteredInternships.slice(0, 5) : filteredInternships
  const practiceHours = skills.reduce((total, skill) => total + Number(skill.hours || 0), 0)
  const activeGoals = goals.filter((goal) => !goal.completed).length
  const portfolioItems = projects.length + achievements.length
  const pageTitle = {
    overview: 'A little progress adds up.',
    internships: 'Internship tracker',
    skills: 'Skills you are building',
    'skill-gaps': 'Find your next skill to build',
    goals: 'Turn practice into progress',
    portfolio: 'Show what you can do',
  }[page]

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#overview" onClick={() => setPage('overview')}>
          <span className="brand-mark"><Sparkles size={18} strokeWidth={2.4} /></span>
          <span>skillbridge</span>
        </a>

        <div className="workspace-label">WORKSPACE</div>
        <nav className="primary-nav" aria-label="Main navigation">
          <button className={page === 'overview' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('overview')}>
            <LayoutDashboard size={18} /> <span>Overview</span>
          </button>
          <button className={page === 'internships' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('internships')}>
            <BriefcaseBusiness size={18} /> <span>Internships</span><span className="nav-count">{counts.all}</span>
          </button>
          <button className={page === 'skills' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('skills')}>
            <BookOpenCheck size={18} /> <span>My Skills</span><span className="nav-count">{skills.length}</span>
          </button>
          <button className={page === 'skill-gaps' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('skill-gaps')}>
            <Target size={18} /> <span>Skill-Gap Analysis</span>
          </button>
          <button className={page === 'goals' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('goals')}>
            <Clock3 size={18} /> <span>Learning Goals</span><span className="nav-count">{goals.filter((goal) => !goal.completed).length}</span>
          </button>
          <button className={page === 'portfolio' ? 'nav-item active' : 'nav-item'} onClick={() => setPage('portfolio')}>
            <Award size={18} /> <span>Projects & Certificates</span><span className="nav-count">{projects.length + achievements.length}</span>
          </button>
        </nav>

        <div className="sidebar-bottom">
          <div className="sidebar-note">
            <span className="note-icon"><ShieldCheck size={17} /></span>
            <div><strong>Opportunities, organized</strong><span>Synced from the internship database</span></div>
          </div>
          <button className="profile-menu" onClick={signOut} title="Sign out">
            <span className="avatar">{initials(username)}</span>
            <span className="profile-copy"><strong>{username}</strong><small>Student account</small></span>
            <LogOut size={16} />
          </button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="breadcrumb"><span>Workspace</span><span className="crumb-slash">/</span><strong>{pageLabels[page]}</strong></div>
          <div className="topbar-actions">
            <span className="sync-state"><span className="sync-dot" /> Connected to your account</span>
            <button className="icon-button help-button" title="Help" aria-label="Help"><CircleHelp size={18} /></button>
            <button className="mobile-signout" onClick={signOut} aria-label="Sign out"><LogOut size={17} /></button>
          </div>
        </header>

        <div className="page-content">
          <div className="page-heading">
            <div>
              <div className="eyebrow"><span className="eyebrow-line" /> YOUR CAREER, IN MOTION</div>
              <h1>{pageTitle}</h1>
              <p className="heading-subtitle">{page === 'overview' ? 'Keep opportunities moving and make your next step count.' : pageLabels[page]}</p>
            </div>
            {(page === 'overview' || page === 'internships') && <button className="button button-primary add-button" onClick={openCreate}><Plus size={17} strokeWidth={2.5} /><span>New internship</span></button>}
          </div>

          {(loadError || notice) && (
            <div className={loadError ? 'notice notice-error' : 'notice notice-success'} role="status">
              <span>{loadError || notice}</span>
              {loadError && <button className="text-button" onClick={async () => { setLoading(true); setLoadError(''); try { await refreshInternships() } catch (error) { setLoadError(error.message) } finally { setLoading(false) } }}>Try again</button>}
              {!loadError && <button className="notice-close" onClick={() => setNotice('')} aria-label="Dismiss"><X size={16} /></button>}
            </div>
          )}

          <section className="metric-grid" aria-label="Internship summary">
            <MetricCard label="Skills tracked" value={skills.length} icon={<BookOpenCheck size={19} />} tone="mint" detail="Saved to your skill map" />
            <MetricCard label="Practice hours" value={practiceHours.toFixed(1)} icon={<Clock3 size={19} />} tone="lemon" detail="Logged across skills" />
            <MetricCard label="Active goals" value={activeGoals} icon={<Target size={19} />} tone="peach" detail="Still in progress" />
            <MetricCard label="Portfolio items" value={portfolioItems} icon={<Award size={19} />} tone="blue" detail="Projects and credentials" />
          </section>

          {page === 'overview' && (
            <section className="focus-banner">
              <div className="focus-icon"><Sparkles size={19} /></div>
              <div className="focus-copy">
                <span className="focus-kicker">A GOOD NEXT STEP</span>
                <strong>{counts.all ? 'Keep your momentum going.' : 'Start with one opportunity.'}</strong>
                <span>{counts.all ? 'Add a role you are exploring or update where things stand.' : 'Add your first internship and build a pipeline that is yours.'}</span>
              </div>
              <button className="button button-light" onClick={openCreate}><FilePlus2 size={16} /> Add opportunity</button>
              <div className="focus-sun" aria-hidden="true" />
            </section>
          )}

          {page === 'overview' || page === 'internships' ? <section className="list-section">
            <div className="section-heading">
              <div>
                <div className="section-title-row"><h2>{page === 'overview' ? 'Recent opportunities' : 'All opportunities'}</h2><span className="section-count">{filteredInternships.length}</span></div>
                <p>{page === 'overview' ? 'A live view of what you are working toward.' : 'Search and update your application pipeline.'}</p>
              </div>
              <button className="quiet-link" onClick={() => setPage(page === 'overview' ? 'internships' : 'overview')}>
                {page === 'overview' ? 'View all' : 'Back to overview'} <ArrowUpRight size={15} />
              </button>
            </div>

            <div className="list-toolbar">
              <label className="search-box"><Search size={17} /><input value={query} onChange={(event) => setQuery(event.target.value)} placeholder="Search roles, companies, skills" aria-label="Search internships" />{query && <button type="button" className="search-clear" onClick={() => setQuery('')} aria-label="Clear search"><X size={14} /></button>}</label>
              <label className="filter-select"><Filter size={15} /><select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} aria-label="Filter by status"><option value="ALL">All statuses</option>{statusOptions.map((status) => <option key={status} value={status}>{statusLabel(status)}</option>)}</select><ChevronDown size={14} /></label>
            </div>

            <div className="opportunity-list">
              {loading ? (
                <div className="loading-state" aria-live="polite"><span className="spinner" /> Loading your internships...</div>
              ) : visibleInternships.length ? (
                visibleInternships.map((internship) => <InternshipRow key={internship.id} internship={internship} onEdit={openEdit} onDelete={deleteInternship} />)
              ) : (
                <div className="empty-state">
                  <span className="empty-icon">{internships.length ? <Search size={22} /> : <Building2 size={22} />}</span>
                  <strong>{internships.length ? 'No matches found' : 'Your next opportunity starts here'}</strong>
                  <span>{internships.length ? 'Try another search or status filter.' : 'Your list is connected to your account and ready for its first entry.'}</span>
                  {internships.length === 0 && <button className="button button-outline" onClick={openCreate}><Plus size={16} /> Add your first internship</button>}
                </div>
              )}
            </div>
            {!loading && visibleInternships.length > 0 && page === 'overview' && filteredInternships.length > 5 && (
              <button className="list-footer-link" onClick={() => setPage('internships')}>See all {filteredInternships.length} opportunities <ArrowUpRight size={15} /></button>
            )}
          </section> : <StudentFeatures page={page} token={token} skills={skills} goals={goals} projects={projects} achievements={achievements} loading={loading} onRefresh={refreshInternships} onNotice={setNotice} />}

          <footer className="page-footer"><span>SkillBridge</span><span>Built for the next step.</span></footer>
        </div>
      </main>

      {dialogOpen && <InternshipDialog internship={editing} saving={saving} error={formError} onClose={closeDialog} onSubmit={saveInternship} />}
    </div>
  )
}

function AuthScreen({ mode, error, loading, onModeChange, onSubmit }) {
  const registering = mode === 'register'
  return (
    <main className="auth-page">
      <section className="auth-aside">
        <a className="brand auth-brand" href="#login"><span className="brand-mark"><Sparkles size={18} strokeWidth={2.4} /></span><span>skillbridge</span></a>
        <div className="auth-aside-content">
          <span className="auth-kicker"><span /> YOUR NEXT CHAPTER, CONNECTED</span>
          <h1>Make room for<br />what comes next.</h1>
          <p>A clear place to track the work, skills, and opportunities that move your career forward.</p>
          <div className="auth-illustration" aria-hidden="true">
            <div className="orbit orbit-one" /><div className="orbit orbit-two" /><div className="orbit-core"><Sparkles size={26} /></div>
            <span className="orbit-node node-one"><BriefcaseBusiness size={17} /></span><span className="orbit-node node-two"><Check size={18} /></span><span className="orbit-node node-three"><ArrowUpRight size={17} /></span>
          </div>
        </div>
        <div className="auth-aside-footer"><span>01 / CAREER TRACKING</span><span>SKILLBRIDGE 2026</span></div>
      </section>

      <section className="auth-main">
        <div className="auth-topline"><span>Already have an account?</span><button className="text-button" onClick={() => onModeChange(registering ? 'login' : 'register')}>{registering ? 'Sign in' : 'Create one'}</button></div>
        <div className="auth-form-wrap">
          <span className="auth-step">{registering ? 'GET STARTED' : 'WELCOME BACK'}</span>
          <h2>{registering ? 'Create your account' : 'Sign in to SkillBridge'}</h2>
          <p className="auth-description">{registering ? 'Start building your internship pipeline.' : 'Your opportunities are right where you left them.'}</p>
          {error && <div className="form-alert" role="alert">{error}</div>}

          <form className="auth-form" onSubmit={onSubmit}>
            <label className="field-label" htmlFor="username">Username</label>
            <input id="username" name="username" autoComplete="username" placeholder="e.g. alex.morgan" required maxLength={80} />
            <div className="password-label-row"><label className="field-label" htmlFor="password">Password</label>{!registering && <span>Secure sign in</span>}</div>
            <input id="password" name="password" type="password" autoComplete={registering ? 'new-password' : 'current-password'} placeholder="Enter your password" required minLength={registering ? 8 : undefined} />
            {registering && <span className="field-hint">Use at least 8 characters.</span>}
            <button className="button button-primary auth-submit" type="submit" disabled={loading}>{loading ? <><span className="button-spinner" /> {registering ? 'Creating account...' : 'Signing in...'}</> : <>{registering ? 'Create account' : 'Sign in'} <ArrowUpRight size={17} /></>}</button>
          </form>

          <p className="auth-switch">{registering ? 'Already registered?' : 'New to SkillBridge?'} <button className="text-button" onClick={() => onModeChange(registering ? 'login' : 'register')}>{registering ? 'Sign in' : 'Create an account'}</button></p>
          <div className="auth-security"><ShieldCheck size={16} /><span>Your account is protected by token-based authentication.</span></div>
        </div>
        <div className="auth-main-footer"><span>© 2026 SkillBridge</span><span>Internship & skill tracking</span></div>
      </section>
    </main>
  )
}

function MetricCard({ label, value, icon, tone, detail }) {
  return (
    <article className="metric-card">
      <div className={`metric-icon ${tone}`}>{icon}</div>
      <div className="metric-value">{value}</div><div className="metric-label">{label}</div><div className="metric-detail">{detail}</div>
      <span className="metric-trend" aria-hidden="true">{value > 0 ? <ArrowUpRight size={15} /> : <ArrowDownRight size={15} />}</span>
    </article>
  )
}

function InternshipRow({ internship, onEdit, onDelete }) {
  const status = (internship.status || 'APPLIED').toUpperCase()
  const tags = (internship.requiredSkills || '').split(',').map((skill) => skill.trim()).filter(Boolean).slice(0, 3)
  return (
    <article className="opportunity-row">
      <div className="company-mark" aria-hidden="true">{initials(internship.company || '?')}</div>
      <div className="opportunity-main">
        <div className="opportunity-title-line"><strong>{internship.role}</strong><span className={`status-pill status-${status.toLowerCase()}`}><span />{statusLabel(status)}</span></div>
        <div className="opportunity-company"><Building2 size={14} /> {internship.company}</div>
        {tags.length > 0 && <div className="skill-tags">{tags.map((skill) => <span key={skill}>{skill}</span>)}</div>}
      </div>
      <div className="opportunity-deadline"><span>DEADLINE</span><strong>{formatDeadline(internship.deadline)}</strong></div>
      <div className="opportunity-actions">
        {internship.jobUrl && <a className="icon-button row-action" href={internship.jobUrl} target="_blank" rel="noreferrer" title="Open listing" aria-label="Open listing"><ExternalLink size={16} /></a>}
        <button className="icon-button row-action" onClick={() => onEdit(internship)} title="Edit internship" aria-label="Edit internship"><Pencil size={16} /></button>
        <button className="icon-button row-action delete-action" onClick={() => onDelete(internship)} title="Delete internship" aria-label="Delete internship"><Trash2 size={16} /></button>
      </div>
    </article>
  )
}

function InternshipDialog({ internship, saving, error, onClose, onSubmit }) {
  return (
    <div className="dialog-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <section className="internship-dialog" role="dialog" aria-modal="true" aria-labelledby="dialog-title" tabIndex={-1}>
        <div className="dialog-header"><div><span className="dialog-kicker">OPPORTUNITY DETAILS</span><h2 id="dialog-title">{internship ? 'Update internship' : 'Add an internship'}</h2></div><button className="icon-button dialog-close" onClick={onClose} title="Close" aria-label="Close dialog"><X size={19} /></button></div>
        <p className="dialog-description">Keep the details that help you move this opportunity forward.</p>
        {error && <div className="form-alert" role="alert">{error}</div>}
        <form className="internship-form" onSubmit={onSubmit}>
          <div className="form-grid">
            <label className="form-field"><span>Company <i>*</i></span><input name="company" defaultValue={internship?.company || ''} placeholder="Company name" required maxLength={160} /></label>
            <label className="form-field"><span>Role <i>*</i></span><input name="role" defaultValue={internship?.role || ''} placeholder="e.g. Product Intern" required maxLength={160} /></label>
            <label className="form-field"><span>Status</span><select name="status" defaultValue={(internship?.status || 'APPLIED').toUpperCase()}>{statusOptions.map((status) => <option key={status} value={status}>{statusLabel(status)}</option>)}</select></label>
            <label className="form-field"><span>Deadline</span><input name="deadline" type="date" defaultValue={internship?.deadline || ''} /></label>
            <label className="form-field full-field"><span>Skills <small>Comma separated</small></span><input name="requiredSkills" defaultValue={internship?.requiredSkills || ''} placeholder="Research, Figma, SQL" maxLength={500} /></label>
            <label className="form-field full-field"><span>Listing URL</span><input name="jobUrl" type="url" defaultValue={internship?.jobUrl || ''} placeholder="https://company.com/careers/..." maxLength={1000} /></label>
          </div>
          <div className="dialog-footer"><button className="button button-quiet" type="button" onClick={onClose} disabled={saving}>Cancel</button><button className="button button-primary" type="submit" disabled={saving}>{saving ? <><span className="button-spinner" /> Saving...</> : <>{internship ? 'Save changes' : 'Add internship'} <ArrowUpRight size={16} /></>}</button></div>
        </form>
      </section>
    </div>
  )
}
