import { useEffect, useState } from 'react'
import {
  ArrowUpRight,
  Award,
  BookOpenCheck,
  Building2,
  CalendarDays,
  Check,
  Clock3,
  ExternalLink,
  GraduationCap,
  Pencil,
  Plus,
  Sparkles,
  Target,
  Trash2,
  X,
} from 'lucide-react'
import { apiRequest } from './api'

const levels = ['BEGINNER', 'INTERMEDIATE', 'ADVANCED']
const todayIso = new Date().toISOString().slice(0, 10)

function titleCase(value = '') {
  return value.toLowerCase().replace(/\b\w/g, (letter) => letter.toUpperCase())
}

function dateLabel(value) {
  if (!value) return 'No date set'
  const date = new Date(`${value}T00:00:00`)
  return Number.isNaN(date.getTime()) ? value : date.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' })
}

function rank(value) {
  return levels.indexOf((value || '').toUpperCase()) + 1
}

function statusOfGoal(goal) {
  if (goal.completed) return 'completed'
  if (goal.deadline && goal.deadline < todayIso) return 'overdue'
  return 'active'
}

const forms = {
  skill: {
    title: 'skill',
    fields: [
      { name: 'name', label: 'Skill name', required: true, placeholder: 'e.g. SQL' },
      { name: 'category', label: 'Category', placeholder: 'e.g. Data' },
      { name: 'currentLevel', label: 'Current level', type: 'select', options: levels.map((item) => [item, titleCase(item)]) },
      { name: 'targetLevel', label: 'Target level', type: 'select', options: levels.map((item) => [item, titleCase(item)]) },
      { name: 'hours', label: 'Practice hours', type: 'number', min: 0, step: 0.5 },
    ],
  },
  practice: {
    title: 'practice session',
    fields: [
      { name: 'proficiencyLevel', label: 'Current proficiency', type: 'select', options: levels.map((item) => [item, titleCase(item)]) },
      { name: 'hoursLogged', label: 'Hours practiced', type: 'number', required: true, min: 0, step: 0.25 },
    ],
  },
  goal: {
    title: 'learning goal',
    fields: [
      { name: 'title', label: 'Goal', required: true, placeholder: 'e.g. Build a data dashboard' },
      { name: 'targetSkill', label: 'Target skill', required: true, placeholder: 'e.g. Data Visualization' },
      { name: 'deadline', label: 'Deadline', type: 'date' },
      { name: 'completed', label: 'Completion', type: 'select', options: [['false', 'In progress'], ['true', 'Completed']] },
      { name: 'description', label: 'Description', type: 'textarea', full: true, placeholder: 'What will you accomplish?' },
    ],
  },
  milestone: {
    title: 'milestone',
    fields: [
      { name: 'title', label: 'Milestone', required: true, placeholder: 'e.g. Complete first project' },
      { name: 'hoursLogged', label: 'Practice hours', type: 'number', min: 0, step: 0.25 },
      { name: 'completed', label: 'Status', type: 'select', options: [['false', 'In progress'], ['true', 'Completed']] },
    ],
  },
  project: {
    title: 'project',
    fields: [
      { name: 'name', label: 'Project name', required: true, placeholder: 'e.g. Campus Data Explorer' },
      { name: 'completedDate', label: 'Completed date', type: 'date' },
      { name: 'technologies', label: 'Technologies', full: true, placeholder: 'React, SQL, Python' },
      { name: 'projectUrl', label: 'Project link', type: 'url', full: true, placeholder: 'https://...' },
      { name: 'description', label: 'Description', type: 'textarea', full: true, placeholder: 'What did you build?' },
    ],
  },
  achievement: {
    title: 'certificate or achievement',
    fields: [
      { name: 'title', label: 'Title', required: true, placeholder: 'e.g. SQL Foundations' },
      { name: 'kind', label: 'Type', type: 'select', options: [['CERTIFICATE', 'Certificate'], ['ACHIEVEMENT', 'Achievement']] },
      { name: 'issuer', label: 'Issuer', placeholder: 'Organization or course' },
      { name: 'issuedDate', label: 'Date earned', type: 'date' },
      { name: 'credentialUrl', label: 'Credential link', type: 'url', full: true, placeholder: 'https://...' },
    ],
  },
}

export default function StudentFeatures({ page, token, skills, goals, projects, achievements, loading, onRefresh, onNotice }) {
  const [dialog, setDialog] = useState(null)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [featureError, setFeatureError] = useState('')
  const [roleOptions, setRoleOptions] = useState([])
  const [selectedRole, setSelectedRole] = useState('Data Analyst')
  const [analysis, setAnalysis] = useState(null)
  const [expandedGoal, setExpandedGoal] = useState(null)
  const [milestones, setMilestones] = useState({})
  const [history, setHistory] = useState({})
  const [expandedSkill, setExpandedSkill] = useState(null)

  useEffect(() => {
    if (page !== 'skill-gaps') return undefined
    let active = true
    apiRequest('/api/skill-gaps/roles', { token })
      .then((roles) => {
        if (!active) return
        setRoleOptions(roles)
      })
      .catch((requestError) => {
        if (active) setFeatureError(requestError.message)
      })
    return () => { active = false }
  }, [page, token])

  useEffect(() => {
    if (page !== 'skill-gaps' || !selectedRole) return undefined
    let active = true
    apiRequest(`/api/skill-gaps?role=${encodeURIComponent(selectedRole)}`, { token })
      .then((result) => { if (active) setAnalysis(result) })
      .catch((requestError) => { if (active) setFeatureError(requestError.message) })
    return () => { active = false }
  }, [page, selectedRole, token])

  async function openRecord(type, record = null, parent = null) {
    setError('')
    setDialog({ type, record, parent })
  }

  function closeDialog() {
    if (saving) return
    setDialog(null)
    setError('')
  }

  async function saveRecord(event) {
    event.preventDefault()
    const values = Object.fromEntries(new FormData(event.currentTarget).entries())
    for (const key of ['hours', 'hoursLogged']) {
      if (key in values) values[key] = Number(values[key] || 0)
    }
    for (const key of ['completed']) {
      if (key in values) values[key] = values[key] === 'true'
    }
    const { type, record, parent } = dialog
    let path = ''
    let method = record ? 'PUT' : 'POST'
    let body = values
    if (type === 'skill') path = record ? `/api/skills/${record.id}` : '/api/skills'
    if (type === 'practice') {
      path = `/api/skills/${record.id}/progress`
      method = 'POST'
      body = { proficiencyLevel: values.proficiencyLevel, hoursLogged: values.hoursLogged }
    }
    if (type === 'goal') path = record ? `/api/goals/${record.id}` : '/api/goals'
    if (type === 'milestone') path = record ? `/api/goals/${parent.id}/milestones/${record.id}` : `/api/goals/${parent.id}/milestones`
    if (type === 'project') path = record ? `/api/projects/${record.id}` : '/api/projects'
    if (type === 'achievement') path = record ? `/api/achievements/${record.id}` : '/api/achievements'

    setSaving(true)
    setError('')
    try {
      await apiRequest(path, { token, method, body })
      await onRefresh()
      if (type === 'milestone' && parent?.id) await loadMilestones(parent.id)
      setDialog(null)
      onNotice(`${titleCase(forms[type].title)} ${record ? 'updated' : 'saved'}.`)
    } catch (requestError) {
      setError(requestError.message)
    } finally {
      setSaving(false)
    }
  }

  async function removeRecord(type, record, parent = null) {
    if (!window.confirm(`Delete this ${forms[type].title}?`)) return
    setFeatureError('')
    try {
      const path = type === 'skill'
        ? `/api/skills/${record.id}`
        : type === 'goal'
          ? `/api/goals/${record.id}`
          : type === 'milestone'
            ? `/api/goals/${parent.id}/milestones/${record.id}`
            : type === 'project'
              ? `/api/projects/${record.id}`
              : `/api/achievements/${record.id}`
      await apiRequest(path, { token, method: 'DELETE' })
      await onRefresh()
      if (type === 'milestone') await loadMilestones(parent.id)
      onNotice(`${titleCase(forms[type].title)} deleted.`)
    } catch (requestError) {
      setFeatureError(requestError.message)
    }
  }

  async function loadMilestones(goalId) {
    setFeatureError('')
    try {
      const rows = await apiRequest(`/api/goals/${goalId}/milestones`, { token })
      setMilestones((current) => ({ ...current, [goalId]: rows }))
    } catch (requestError) {
      setFeatureError(requestError.message)
    }
  }

  async function loadHistory(skillId) {
    if (expandedSkill === skillId) {
      setExpandedSkill(null)
      return
    }
    setExpandedSkill(skillId)
    if (history[skillId]) return
    try {
      const rows = await apiRequest(`/api/skills/${skillId}/progress`, { token })
      setHistory((current) => ({ ...current, [skillId]: rows }))
    } catch (requestError) {
      setFeatureError(requestError.message)
    }
  }

  const pageContent = page === 'skills'
    ? <SkillsView skills={skills} onOpen={openRecord} onDelete={removeRecord} history={history} expandedSkill={expandedSkill} onHistory={loadHistory} />
    : page === 'skill-gaps'
      ? <GapView roles={roleOptions} role={selectedRole} onRoleChange={(role) => { setAnalysis(null); setFeatureError(''); setSelectedRole(role) }} analysis={analysis} loading={!analysis || analysis.role !== selectedRole} />
      : page === 'goals'
        ? <GoalsView goals={goals} milestones={milestones} expandedGoal={expandedGoal} onExpand={(goal) => { const next = expandedGoal === goal.id ? null : goal.id; setExpandedGoal(next); if (next && !milestones[goal.id]) loadMilestones(goal.id) }} onOpen={openRecord} onDelete={removeRecord} />
        : <PortfolioView projects={projects} achievements={achievements} onOpen={openRecord} onDelete={removeRecord} />

  return (
    <div className="feature-page">
      {featureError && <div className="notice notice-error" role="alert"><span>{featureError}</span><button className="notice-close" onClick={() => setFeatureError('')} aria-label="Dismiss"><X size={16} /></button></div>}
      {loading ? <div className="loading-state feature-loading"><span className="spinner" /> Loading your saved data...</div> : pageContent}
      {dialog && <FeatureDialog config={forms[dialog.type]} record={dialog.record} saving={saving} error={error} onClose={closeDialog} onSubmit={saveRecord} />}
    </div>
  )
}

function SkillsView({ skills, onOpen, onDelete, history, expandedSkill, onHistory }) {
  const totalHours = skills.reduce((total, skill) => total + Number(skill.hours || 0), 0)
  const needingWork = [...skills].sort((a, b) => {
    const aProgress = rank(a.currentLevel) / Math.max(rank(a.targetLevel), 1)
    const bProgress = rank(b.currentLevel) / Math.max(rank(b.targetLevel), 1)
    return aProgress - bProgress
  }).slice(0, 3)
  return (
    <>
      <div className="feature-toolbar"><div><span className="feature-kicker">YOUR SKILL INVENTORY</span><h2>Skills in progress <span className="inline-count">{skills.length}</span></h2><p>Track what you know, where you want to go, and the practice that gets you there.</p></div><button className="button button-primary" onClick={() => onOpen('skill')}><Plus size={16} /> Add skill</button></div>
      {!!skills.length && <div className="skill-summary-strip"><div><strong>{totalHours.toFixed(1)}</strong><span>practice hours</span></div><div><strong>{needingWork.length ? needingWork[0].name : 'All set'}</strong><span>highest priority gap</span></div><div><strong>{skills.filter((skill) => rank(skill.currentLevel) >= rank(skill.targetLevel)).length}</strong><span>at target level</span></div></div>}
      {!skills.length ? <EmptyFeature icon={<BookOpenCheck size={21} />} title="Build your skill map" detail="Add real skills and track progress from beginner through advanced." action="Add your first skill" onAction={() => onOpen('skill')} /> : (
        <div className="skill-card-grid">{skills.map((skill) => {
          const current = rank(skill.currentLevel)
          const target = Math.max(rank(skill.targetLevel), 1)
          const percent = Math.min(100, Math.round(current / target * 100))
          return (
            <article className="feature-card skill-card" key={skill.id}>
              <div className="feature-card-top"><span className="feature-card-icon skill-icon"><Sparkles size={17} /></span><div className="feature-card-actions"><button className="icon-button" onClick={() => onOpen('skill', skill)} title="Edit skill" aria-label={`Edit ${skill.name}`}><Pencil size={15} /></button><button className="icon-button delete-action" onClick={() => onDelete('skill', skill)} title="Delete skill" aria-label={`Delete ${skill.name}`}><Trash2 size={15} /></button></div></div>
              <span className="feature-category">{skill.category || 'General'}</span><h3>{skill.name}</h3>
              <div className="level-line"><span>{titleCase(skill.currentLevel)}</span><span>Target: {titleCase(skill.targetLevel)}</span></div>
              <div className="progress-track"><span style={{ width: `${percent}%` }} /></div>
              <div className="skill-meta"><span><Clock3 size={13} /> {Number(skill.hours || 0).toFixed(1)} hours</span><span>{percent}% to target</span></div>
              <div className="skill-card-footer"><button className="feature-text-button" onClick={() => onHistory(skill.id)}>{expandedSkill === skill.id ? 'Hide history' : 'Progress history'}</button><button className="feature-text-button" onClick={() => onOpen('practice', skill)}>Log practice <ArrowUpRight size={14} /></button></div>
              {expandedSkill === skill.id && <div className="history-list">{(history[skill.id] || []).length ? history[skill.id].map((entry) => <div className="history-entry" key={entry.id}><span>{titleCase(entry.proficiencyLevel)}</span><span>+{Number(entry.hoursLogged).toFixed(1)} hr · {Number(entry.totalHours).toFixed(1)} total</span><time>{new Date(entry.recordedAt).toLocaleDateString()}</time></div>) : <span className="subtle-copy">No progress entries yet.</span>}</div>}
            </article>
          )
        })}</div>
      )}
    </>
  )
}

function GapView({ roles, role, onRoleChange, analysis, loading }) {
  return (
    <>
      <div className="feature-toolbar"><div><span className="feature-kicker">ROLE READINESS</span><h2>Skill-gap analysis</h2><p>Compare your saved skills with transparent role requirements.</p></div><label className="role-select"><span>Target role</span><select value={role} onChange={(event) => onRoleChange(event.target.value)}>{roles.map((option) => <option key={option.id} value={option.id}>{option.name}</option>)}</select></label></div>
      {loading || !analysis ? <div className="loading-state"><span className="spinner" /> Calculating role readiness...</div> : (
        <>
          <section className="readiness-panel"><div className="readiness-score"><span>{analysis.readinessScore}%</span><small>readiness</small></div><div className="readiness-copy"><span className="feature-kicker">TARGET ROLE</span><h3>{analysis.role}</h3><p>{analysis.matchedSkills.length} of {analysis.matchedSkills.length + analysis.missingSkills.length + analysis.proficiencyGaps.length} required skills currently meet the suggested level.</p><div className="progress-track readiness-track"><span style={{ width: `${analysis.readinessScore}%` }} /></div><small>{analysis.scoringExplanation}</small></div><div className="readiness-decoration"><Target size={28} /></div></section>
          <div className="gap-grid"><GapList title="Matched" tone="matched" skills={analysis.matchedSkills} /><GapList title="Needs development" tone="gap" skills={analysis.proficiencyGaps} /><GapList title="Not yet tracked" tone="missing" skills={analysis.missingSkills} /></div>
          <section className="recommendation-panel"><div className="panel-heading"><Sparkles size={17} /><div><h3>Suggested next steps</h3><p>Rule-based ideas from your current skill records.</p></div></div>{analysis.recommendations.length ? <ol>{analysis.recommendations.map((recommendation) => <li key={recommendation}>{recommendation}</li>)}</ol> : <div className="subtle-copy">Your recorded skills meet the listed role requirements.</div>}</section>
        </>
      )}
    </>
  )
}

function GapList({ title, tone, skills }) {
  return <section className={`gap-card gap-${tone}`}><div className="gap-title"><h3>{title}</h3><span>{skills.length}</span></div>{skills.length ? skills.map((skill) => <div className="gap-skill" key={skill.name}><div><strong>{skill.name}</strong><span>{skill.currentLevel ? `${titleCase(skill.currentLevel)} → ${titleCase(skill.requiredLevel)}` : `Target: ${titleCase(skill.requiredLevel)}`}</span></div><div className="progress-track"><span style={{ width: `${skill.progressPercent}%` }} /></div></div>) : <span className="subtle-copy">None right now.</span>}</section>
}

function GoalsView({ goals, milestones, expandedGoal, onExpand, onOpen, onDelete }) {
  const completed = goals.filter((goal) => goal.completed).length
  const overdue = goals.filter((goal) => !goal.completed && goal.deadline && goal.deadline < todayIso).length
  const active = goals.length - completed - overdue
  return (
    <>
      <div className="feature-toolbar"><div><span className="feature-kicker">SMALL STEPS, REAL MOMENTUM</span><h2>Learning goals <span className="inline-count">{goals.length}</span></h2><p>Turn target skills into milestones, deadlines, and logged practice.</p></div><button className="button button-primary" onClick={() => onOpen('goal')}><Plus size={16} /> Add goal</button></div>
      <div className="goal-stats"><div><span className="goal-stat-dot active-dot" /><strong>{active}</strong><span>Active</span></div><div><span className="goal-stat-dot complete-dot" /><strong>{completed}</strong><span>Completed</span></div><div><span className="goal-stat-dot overdue-dot" /><strong>{overdue}</strong><span>Overdue</span></div></div>
      {!goals.length ? <EmptyFeature icon={<Target size={21} />} title="Set a learning goal" detail="Choose a skill, add a deadline, and break it into practical milestones." action="Create a goal" onAction={() => onOpen('goal')} /> : (
        <div className="goal-list">{goals.map((goal) => {
          const state = statusOfGoal(goal)
          const goalMilestones = milestones[goal.id] || []
          const doneCount = goalMilestones.filter((milestone) => milestone.completed).length
          return <article className="feature-card goal-card" key={goal.id}>
            <div className="goal-card-heading"><span className={`goal-status goal-${state}`}>{titleCase(state)}</span><div className="feature-card-actions"><button className="icon-button" onClick={() => onOpen('goal', goal)} title="Edit goal" aria-label="Edit goal"><Pencil size={15} /></button><button className="icon-button delete-action" onClick={() => onDelete('goal', goal)} title="Delete goal" aria-label="Delete goal"><Trash2 size={15} /></button></div></div>
            <h3>{goal.title}</h3><p>{goal.description || `Build ${goal.targetSkill} through focused practice.`}</p>
            <div className="goal-meta"><span><Sparkles size={14} /> {goal.targetSkill}</span><span><CalendarDays size={14} /> Due {dateLabel(goal.deadline)}</span><span><Clock3 size={14} /> {Number(goal.hoursLogged || 0).toFixed(1)} practice hr</span></div>
            <div className="goal-card-footer"><button className="feature-text-button" onClick={() => onExpand(goal)}>{expandedGoal === goal.id ? 'Hide milestones' : `Milestones${milestones[goal.id] ? ` (${doneCount}/${goalMilestones.length})` : ''}`}</button><button className="feature-text-button" onClick={() => onOpen('milestone', null, goal)}><Plus size={14} /> Add milestone</button></div>
            {expandedGoal === goal.id && <div className="milestone-list">{goalMilestones.length ? goalMilestones.map((milestone) => <div className="milestone-row" key={milestone.id}><span className={milestone.completed ? 'milestone-check done' : 'milestone-check'}>{milestone.completed && <Check size={12} />}</span><div className="milestone-copy"><strong>{milestone.title}</strong><span>{Number(milestone.hoursLogged).toFixed(1)} practice hr</span></div><button className="icon-button" onClick={() => onOpen('milestone', milestone, goal)} title="Edit milestone" aria-label="Edit milestone"><Pencil size={14} /></button><button className="icon-button delete-action" onClick={() => onDelete('milestone', milestone, goal)} title="Delete milestone" aria-label="Delete milestone"><Trash2 size={14} /></button></div>) : <span className="subtle-copy">No milestones yet. Add one to break this goal down.</span>}</div>}
          </article>
        })}</div>
      )}
    </>
  )
}

function PortfolioView({ projects, achievements, onOpen, onDelete }) {
  const technologyCount = new Set(projects.flatMap((project) => (project.technologies || '').split(',').map((item) => item.trim().toLowerCase()).filter(Boolean))).size
  return (
    <>
      <div className="feature-toolbar"><div><span className="feature-kicker">WORK THAT SPEAKS FOR YOU</span><h2>Projects & certificates</h2><p>Collect completed work, technologies, credentials, and achievements.</p></div><div className="portfolio-actions"><button className="button button-outline" onClick={() => onOpen('achievement')}><Award size={16} /> Add credential</button><button className="button button-primary" onClick={() => onOpen('project')}><Plus size={16} /> Add project</button></div></div>
      <div className="portfolio-summary"><div><strong>{projects.length}</strong><span>Projects</span></div><div><strong>{technologyCount}</strong><span>Technologies used</span></div><div><strong>{achievements.length}</strong><span>Certificates & achievements</span></div></div>
      <div className="portfolio-section-heading"><div><h3>Projects</h3><p>Completed work and the skills behind it.</p></div></div>
      {!projects.length ? <EmptyFeature icon={<Building2 size={21} />} title="Show what you can build" detail="Add projects with technologies and links to make your portfolio tangible." action="Add a project" onAction={() => onOpen('project')} /> : <div className="project-grid">{projects.map((project) => <article className="feature-card project-card" key={project.id}><div className="project-card-head"><span className="feature-card-icon project-icon"><Building2 size={17} /></span><div className="feature-card-actions"><button className="icon-button" onClick={() => onOpen('project', project)} title="Edit project" aria-label="Edit project"><Pencil size={15} /></button><button className="icon-button delete-action" onClick={() => onDelete('project', project)} title="Delete project" aria-label="Delete project"><Trash2 size={15} /></button></div></div><h3>{project.name}</h3><p>{project.description || 'A completed project in your portfolio.'}</p><div className="skill-tags">{(project.technologies || '').split(',').map((tag) => tag.trim()).filter(Boolean).map((tag) => <span key={tag}>{tag}</span>)}</div><div className="project-meta"><span><CalendarDays size={13} /> {dateLabel(project.completedDate)}</span>{project.projectUrl && <a href={project.projectUrl} target="_blank" rel="noreferrer"><ExternalLink size={13} /> View project</a>}</div></article>)}</div>}
      <div className="portfolio-section-heading achievement-heading"><div><h3>Certificates & achievements</h3><p>Credentials and milestones worth keeping.</p></div></div>
      {!achievements.length ? <EmptyFeature icon={<GraduationCap size={21} />} title="Keep your credentials together" detail="Record certificates, course completions, and achievements." action="Add a certificate" onAction={() => onOpen('achievement')} /> : <div className="achievement-list">{achievements.map((achievement) => <article className="achievement-row" key={achievement.id}><span className="feature-card-icon award-icon"><Award size={17} /></span><div className="achievement-copy"><span>{titleCase(achievement.kind)}{achievement.issuer ? ` · ${achievement.issuer}` : ''}</span><strong>{achievement.title}</strong><small>{dateLabel(achievement.issuedDate)}</small></div><div className="feature-card-actions"><button className="icon-button" onClick={() => onOpen('achievement', achievement)} title="Edit credential" aria-label="Edit credential"><Pencil size={15} /></button><button className="icon-button delete-action" onClick={() => onDelete('achievement', achievement)} title="Delete credential" aria-label="Delete credential"><Trash2 size={15} /></button>{achievement.credentialUrl && <a className="icon-button" href={achievement.credentialUrl} target="_blank" rel="noreferrer" title="View credential" aria-label="View credential"><ExternalLink size={15} /></a>}</div></article>)}</div>}
    </>
  )
}

function EmptyFeature({ icon, title, detail, action, onAction }) {
  return <div className="empty-state feature-empty"><span className="empty-icon">{icon}</span><strong>{title}</strong><span>{detail}</span><button className="button button-outline" onClick={onAction}><Plus size={15} /> {action}</button></div>
}

function FeatureDialog({ config, record, saving, error, onClose, onSubmit }) {
  return (
    <div className="dialog-backdrop" onMouseDown={(event) => { if (event.target === event.currentTarget) onClose() }}>
      <section className="internship-dialog" role="dialog" aria-modal="true" aria-labelledby="feature-dialog-title" tabIndex={-1}>
        <div className="dialog-header"><div><span className="dialog-kicker">SKILLBRIDGE WORKSPACE</span><h2 id="feature-dialog-title">{record ? 'Update' : 'Add'} {config.title}</h2></div><button className="icon-button dialog-close" onClick={onClose} title="Close" aria-label="Close dialog"><X size={19} /></button></div>
        <p className="dialog-description">Changes are saved to your account in the database.</p>
        {error && <div className="form-alert" role="alert">{error}</div>}
        <form className="internship-form" onSubmit={onSubmit}>
          <div className="form-grid">{config.fields.map((field) => <label className={`form-field ${field.full ? 'full-field' : ''}`} key={field.name}><span>{field.label}{field.required && <i> *</i>}</span>{field.type === 'textarea' ? <textarea name={field.name} defaultValue={record?.[field.name] || ''} placeholder={field.placeholder} required={field.required} rows={3} /> : field.type === 'select' ? <select name={field.name} defaultValue={record?.[field.name] ?? field.options[0][0]}>{field.options.map(([value, label]) => <option key={value} value={value}>{label}</option>)}</select> : <input name={field.name} type={field.type || 'text'} defaultValue={record?.[field.name] ?? (field.type === 'number' ? 0 : '')} placeholder={field.placeholder} required={field.required} min={field.min} step={field.step} />}</label>)}</div>
          <div className="dialog-footer"><button className="button button-quiet" type="button" onClick={onClose} disabled={saving}>Cancel</button><button className="button button-primary" type="submit" disabled={saving}>{saving ? 'Saving...' : 'Save'} <ArrowUpRight size={16} /></button></div>
        </form>
      </section>
    </div>
  )
}
