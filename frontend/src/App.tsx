import { useEffect, useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import {
  Activity, Bell, BadgeCheck, ChevronDown, ClipboardCheck, FileText, Hospital,
  LayoutDashboard, LockKeyhole, LogOut, Search, Settings, ShieldCheck, Siren,
  Stethoscope, Upload, UserRound, Users, Clock3, QrCode
} from 'lucide-react'

type Role = 'PATIENT' | 'HOSPITAL_ADMIN' | 'DOCTOR' | 'EMERGENCY_RESPONDER' | 'PLATFORM_ADMIN'

const roleLabels: Record<Role, string> = {
  PATIENT: 'Patient',
  HOSPITAL_ADMIN: 'Hospital Admin',
  DOCTOR: 'Doctor',
  EMERGENCY_RESPONDER: 'Emergency Responder',
  PLATFORM_ADMIN: 'Platform Admin',
}

type AccountProfile = {
  id: string
  email: string
  fullName: string
  role: Role
  createdAt: string
}

type PatientProfile = {
  healthLockerId: string
  bloodGroup: string | null
  emergencyContactName: string | null
  emergencyContactPhone: string | null
  emergencyProfileActive: boolean
}

async function apiRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers)
  headers.set('Authorization', `Bearer ${localStorage.getItem('hl_token') || ''}`)
  if (init.body) headers.set('Content-Type', 'application/json')
  const response = await fetch(path, { ...init, headers })
  if (!response.ok) {
    const message = await response.text()
    throw new Error(message || `Request failed (${response.status})`)
  }
  return await response.json() as T
}

function Brand() {
  return <Link className="brand" to="/" aria-label="HealthLocker home">
    <span className="brand-mark" aria-hidden="true">
      <svg viewBox="0 0 32 32" fill="none">
        <path d="M16 3.5 26 7.3v7c0 6.4-3.8 10.8-10 14.2C9.8 25.1 6 20.7 6 14.3v-7L16 3.5Z" stroke="currentColor" strokeWidth="2" strokeLinejoin="round" />
        <path d="M16 10v12M10 16h12" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" />
      </svg>
    </span>
    <span>HealthLocker</span>
  </Link>
}

function PublicNav() {
  return (
    <nav className="public-nav">
      <Brand />
      <div className="nav-links"><Link to="/about">About</Link><Link to="/how-it-works">How it works</Link><Link to="/features">Features</Link><Link to="/security">Security</Link></div>
      <div className="nav-actions"><Link className="btn btn-secondary" to="/login">Sign in</Link><Link className="btn btn-primary" to="/register">Get started</Link></div>
    </nav>
  )
}

function Home() {
  return (
    <div>
      <PublicNav />
      <main className="hero">
        <section>
          <div className="eyebrow">Digital health identity</div>
          <h1>One identity.<br /><span>Every medical record.</span></h1>
          <p className="hero-copy">HealthLocker gives you a secure, portable medical identity and puts you in control of when hospitals and doctors can access your health information.</p>
          <div className="hero-actions"><Link className="btn btn-primary" to="/register">Create my health ID</Link><Link className="btn btn-secondary" to="/how-it-works">See how it works</Link></div>
        </section>
        <aside className="health-card">
          <div className="card-top"><Brand /><ShieldCheck /></div>
          <h3>Aarav Sharma</h3><div className="id">HL-IND-8F21-7A04</div>
          <div className="mini-grid">
            <div className="mini-card"><small>Blood group</small><strong>O+</strong></div>
            <div className="mini-card"><small>Emergency profile</small><strong>Active</strong></div>
            <div className="mini-card"><small>Medical records</small><strong>12</strong></div>
            <div className="mini-card"><small>Consent</small><strong>Protected</strong></div>
          </div>
        </aside>
      </main>
    </div>
  )
}

function SimplePublicPage({ title, body }: { title: string; body: string }) {
  return <><PublicNav /><main className="content" style={{ maxWidth: 900, margin: '40px auto' }}><div className="card panel"><div className="eyebrow">HealthLocker</div><h1>{title}</h1><p className="hero-copy">{body}</p></div></main></>
}

function AuthPage({ register = false }: { register?: boolean }) {
  const navigate = useNavigate()
  const [role, setRole] = useState<Role>('PATIENT')
  const [error, setError] = useState('')
  const [submitting, setSubmitting] = useState(false)

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setError('')
    setSubmitting(true)
    const form = new FormData(event.currentTarget)
    const endpoint = register ? '/api/v1/auth/register' : '/api/v1/auth/login'
    try {
      const response = await fetch(endpoint, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          email: String(form.get('email')),
          password: String(form.get('password')),
          fullName: String(form.get('name') || ''),
          role,
        }),
      })
      const responseBody = await response.text()
      if (!response.ok) {
        let serverMessage = ''
        try {
          const errorBody = JSON.parse(responseBody) as { message?: string; detail?: string }
          serverMessage = errorBody.message || errorBody.detail || ''
        } catch {
          serverMessage = ''
        }
        if (serverMessage) throw new Error(serverMessage)
        if (response.status === 401) throw new Error('Email or password is incorrect.')
        if (response.status === 409) throw new Error('An account already exists for this email. Sign in instead.')
        throw new Error(`${register ? 'Registration' : 'Sign in'} failed (HTTP ${response.status}).`)
      }
      const data = JSON.parse(responseBody) as { accessToken?: string; role?: Role; fullName?: string; email?: string }
      if (!data.accessToken || !data.role || !(data.role in roleLabels)) {
        throw new Error('The server returned an invalid sign-in response. Please try again.')
      }
      localStorage.setItem('hl_token', data.accessToken)
      localStorage.setItem('hl_role', data.role)
      localStorage.setItem('hl_name', data.fullName || String(form.get('name') || 'HealthLocker User'))
      localStorage.setItem('hl_email', data.email || String(form.get('email') || ''))
      navigate(rolePath(data.role))
    } catch (err) {
      if (err instanceof TypeError && /fetch|network/i.test(err.message)) {
        setError('Cannot reach the HealthLocker API. Start the backend and try again.')
      } else {
        setError(err instanceof Error ? err.message : 'Unable to continue.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-brand-panel">
        <Brand />
        <div className="auth-brand-copy">
          <div className="eyebrow auth-eyebrow">Digital health identity</div>
          <h1>One identity.<br />Every medical record.</h1>
          <p>Securely manage health information and controlled access across participating healthcare providers.</p>
        </div>
      </section>
      <section className="auth-form-panel">
        <form className="auth-form" onSubmit={submit}>
          <div className="eyebrow">{register ? 'Create account' : 'Secure sign in'}</div>
          <h1>{register ? 'Join HealthLocker' : 'Welcome back'}</h1>
          {error && <div className="alert" style={{ color: '#a83b45', background: '#fdebec' }}>{error}</div>}
          {register && <div className="field"><label>Full name</label><input name="name" placeholder="Enter your full name" required /></div>}
          <div className="field"><label>Email address</label><input name="email" type="email" placeholder="name@organization.com" required /></div>
          <div className="field"><label>Password</label><input name="password" type="password" minLength={8} placeholder="Minimum 8 characters" required /></div>
          {register && <div className="field"><label>Account type</label><select value={role} onChange={(event) => setRole(event.target.value as Role)}><option value="PATIENT">Patient</option><option value="HOSPITAL_ADMIN">Hospital administrator</option><option value="DOCTOR">Doctor</option><option value="EMERGENCY_RESPONDER">Emergency responder</option></select></div>}
          <button className="btn btn-primary" style={{ width: '100%' }} disabled={submitting}>{submitting ? 'Please wait…' : register ? 'Create account' : 'Sign in securely'}</button>
          <div className="auth-switch">
            {register ? 'Already have an account?' : 'New to HealthLocker?'}
            <Link to={register ? '/login' : '/register'}>{register ? 'Sign in' : 'Create an account'}</Link>
          </div>
        </form>
      </section>
    </main>
  )
}

function rolePath(role: string) {
  if (role === 'HOSPITAL_ADMIN') return '/hospital'
  if (role === 'DOCTOR') return '/doctor'
  if (role === 'EMERGENCY_RESPONDER') return '/emergency'
  if (role === 'PLATFORM_ADMIN') return '/admin'
  return '/patient'
}

const sideItems: Record<Role, { label: string; icon: typeof LayoutDashboard }[]> = {
  PATIENT: [{ label: 'Overview', icon: LayoutDashboard }, { label: 'My Health ID', icon: UserRound }, { label: 'Medical Records', icon: FileText }, { label: 'Prescriptions', icon: ClipboardCheck }, { label: 'Sharing & Consent', icon: LockKeyhole }, { label: 'Emergency Profile', icon: Siren }, { label: 'Access History', icon: Clock3 }, { label: 'Settings', icon: Settings }],
  HOSPITAL_ADMIN: [{ label: 'Overview', icon: LayoutDashboard }, { label: 'Patient Search', icon: Search }, { label: 'Doctors', icon: Stethoscope }, { label: 'Staff', icon: Users }, { label: 'Record Uploads', icon: Upload }, { label: 'Access Requests', icon: ClipboardCheck }, { label: 'Emergency Activity', icon: Siren }, { label: 'Settings', icon: Settings }],
  DOCTOR: [{ label: 'Overview', icon: LayoutDashboard }, { label: 'Patient Search', icon: Search }, { label: 'Medical Timeline', icon: Activity }, { label: 'Prescriptions', icon: ClipboardCheck }, { label: 'Record Upload', icon: Upload }, { label: 'Access Requests', icon: LockKeyhole }, { label: 'Settings', icon: Settings }],
  EMERGENCY_RESPONDER: [{ label: 'Emergency ID', icon: QrCode }, { label: 'Access Requests', icon: ClipboardCheck }, { label: 'Access History', icon: Clock3 }],
  PLATFORM_ADMIN: [{ label: 'Overview', icon: LayoutDashboard }, { label: 'Users', icon: Users }, { label: 'Hospitals', icon: Hospital }, { label: 'Doctors', icon: Stethoscope }, { label: 'Audit Events', icon: ShieldCheck }, { label: 'System Health', icon: Activity }],
}

function Portal({ role, title }: { role: Role; title: string }) {
  const navigate = useNavigate()
  const [active, setActive] = useState('Overview')
  const [accountMenuOpen, setAccountMenuOpen] = useState(false)
  const [notificationOpen, setNotificationOpen] = useState(false)
  const [name, setName] = useState(localStorage.getItem('hl_name') || roleLabels[role])
  const items = sideItems[role]

  function logout() {
    ;['hl_token', 'hl_role', 'hl_name', 'hl_email'].forEach((key) => localStorage.removeItem(key))
    navigate('/login')
  }

  function openSection(section: string) {
    setActive(section)
    setAccountMenuOpen(false)
    setNotificationOpen(false)
  }

  return (
    <div className="portal">
      <aside className="sidebar">
        <Brand />
        <nav className="side-nav">
          {items.map(({ label, icon: Icon }) => <button key={label} className={'side-link ' + (active === label ? 'active' : '')} onClick={() => setActive(label)}><Icon size={18} /><span>{label}</span></button>)}
        </nav>
        <button className="side-link side-footer" onClick={logout}><LogOut size={18} /><span>Sign out</span></button>
      </aside>
      <main className="portal-main">
        <header className="topbar">
          <h2>{title}</h2>
          <div className="header-actions">
            <div className="popover-anchor">
              <button
                className="icon-button"
                type="button"
                aria-label="Notifications"
                aria-expanded={notificationOpen}
                onClick={() => { setNotificationOpen(!notificationOpen); setAccountMenuOpen(false) }}
              ><Bell size={20} /></button>
              {notificationOpen && <div className="header-popover notification-popover">
                <strong>Notifications</strong>
                <p className="muted">You’re all caught up. New account alerts will appear here.</p>
                <button className="popover-link" onClick={() => openSection('Notification Settings')}><Settings size={16} /> Notification settings</button>
              </div>}
            </div>
            <div className="popover-anchor">
              <button
                className="account-trigger"
                type="button"
                aria-label="Open account menu"
                aria-expanded={accountMenuOpen}
                onClick={() => { setAccountMenuOpen(!accountMenuOpen); setNotificationOpen(false) }}
              >
                <span className="avatar">{name[0]?.toUpperCase() || 'H'}</span>
                <ChevronDown size={16} />
              </button>
              {accountMenuOpen && <div className="header-popover account-popover">
                <div className="account-popover-heading">
                  <span className="avatar">{name[0]?.toUpperCase() || 'H'}</span>
                  <span><strong>{name}</strong><small>{roleLabels[role]}</small></span>
                </div>
                <button className="popover-link" onClick={() => openSection('My Profile')}><UserRound size={16} /> My profile</button>
                <button className="popover-link" onClick={() => openSection('Account Settings')}><Settings size={16} /> Account settings</button>
                <button className="popover-link" onClick={() => openSection('Security')}><ShieldCheck size={16} /> Security</button>
                <div className="popover-divider" />
                <button className="popover-link logout-link" onClick={logout}><LogOut size={16} /> Sign out</button>
              </div>}
            </div>
          </div>
        </header>
        <Dashboard role={role} name={name} active={active} onNameChange={setName} onLogout={logout} />
      </main>
    </div>
  )
}

function Dashboard({ role, name, active, onNameChange, onLogout }: {
  role: Role
  name: string
  active: string
  onNameChange: (name: string) => void
  onLogout: () => void
}) {
  if (active === 'My Profile') return <ProfilePage role={role} onNameChange={onNameChange} />
  if (active === 'Account Settings' || active === 'Notification Settings') return <SettingsPage active={active} />
  if (active === 'Security') return <SecurityPage role={role} onLogout={onLogout} />
  if (active === 'Notifications') return <NotificationsPage />
  if (role === 'PATIENT') return <PatientDashboard name={name} active={active} />
  if (role === 'HOSPITAL_ADMIN') return <GenericDashboard name={name} role="hospital" active={active} />
  if (role === 'DOCTOR') return <GenericDashboard name={name} role="doctor" active={active} />
  if (role === 'EMERGENCY_RESPONDER') return <EmergencyDashboard />
  return <GenericDashboard name={name} role="administrator" active={active} />
}

function ProfilePage({ role, onNameChange }: { role: Role; onNameChange: (name: string) => void }) {
  const [account, setAccount] = useState<AccountProfile | null>(null)
  const [patient, setPatient] = useState<PatientProfile | null>(null)
  const [fullName, setFullName] = useState(localStorage.getItem('hl_name') || '')
  const [bloodGroup, setBloodGroup] = useState('')
  const [contactName, setContactName] = useState('')
  const [contactPhone, setContactPhone] = useState('')
  const [loading, setLoading] = useState(true)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  useEffect(() => {
    let active = true
    async function loadProfile() {
      try {
        const accountData = await apiRequest<AccountProfile>('/api/v1/account/me')
        const patientData = role === 'PATIENT'
          ? await apiRequest<PatientProfile>('/api/v1/patients/me')
          : null
        if (!active) return
        setAccount(accountData)
        setFullName(accountData.fullName)
        localStorage.setItem('hl_email', accountData.email)
        if (patientData) {
          setPatient(patientData)
          setBloodGroup(patientData.bloodGroup || '')
          setContactName(patientData.emergencyContactName || '')
          setContactPhone(patientData.emergencyContactPhone || '')
        }
      } catch (loadError) {
        if (active) setError(loadError instanceof Error ? loadError.message : 'Unable to load your profile.')
      } finally {
        if (active) setLoading(false)
      }
    }
    void loadProfile()
    return () => { active = false }
  }, [role])

  async function saveProfile(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSaving(true)
    setError('')
    setSuccess('')
    try {
      const updated = await apiRequest<AccountProfile>('/api/v1/account/me', {
        method: 'PUT',
        body: JSON.stringify({ fullName }),
      })
      setAccount(updated)
      setFullName(updated.fullName)
      localStorage.setItem('hl_name', updated.fullName)
      onNameChange(updated.fullName)
      if (role === 'PATIENT') {
        const updatedPatient = await apiRequest<PatientProfile>('/api/v1/patients/me', {
          method: 'PUT',
          body: JSON.stringify({
            bloodGroup: bloodGroup || null,
            emergencyContactName: contactName || null,
            emergencyContactPhone: contactPhone || null,
          }),
        })
        setPatient(updatedPatient)
      }
      setSuccess('Your profile has been saved.')
    } catch (saveError) {
      setError(saveError instanceof Error ? saveError.message : 'Unable to save your profile.')
    } finally {
      setSaving(false)
    }
  }

  return <div className="content">
    <PageHeader title="My profile" subtitle="Review and update your HealthLocker account information." />
    {error && <div className="alert profile-alert-error" role="alert">{error}</div>}
    {success && <div className="alert profile-alert-success" role="status">{success}</div>}
    {loading ? <div className="card panel profile-loading">Loading your profile…</div> : <form className="profile-layout" onSubmit={saveProfile}>
      <section className="card profile-summary">
        <div className="profile-avatar">{(fullName[0] || 'H').toUpperCase()}</div>
        <h2>{fullName || 'Your profile'}</h2>
        <p>{account?.email}</p>
        <span className="badge">{roleLabels[role]}</span>
        {patient && <div className="profile-id"><small>HealthLocker ID</small><strong>{patient.healthLockerId}</strong></div>}
        <div className="profile-summary-note"><ShieldCheck size={17} /> Your identity details are only available to your authorised account.</div>
      </section>
      <section className="card panel profile-form-panel">
        <h3>Personal information</h3>
        <div className="field"><label htmlFor="profile-name">Full name</label><input id="profile-name" value={fullName} onChange={(event) => setFullName(event.target.value)} maxLength={255} required /></div>
        <div className="field"><label htmlFor="profile-email">Email address</label><input id="profile-email" type="email" value={account?.email || localStorage.getItem('hl_email') || ''} readOnly /><small className="field-help">Your sign-in email cannot be changed here.</small></div>
        {patient && <>
          <h3 className="profile-section-title">Health and emergency details</h3>
          <div className="field"><label htmlFor="profile-blood-group">Blood group</label><select id="profile-blood-group" value={bloodGroup} onChange={(event) => setBloodGroup(event.target.value)}><option value="">Not provided</option>{['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'].map((group) => <option value={group} key={group}>{group}</option>)}</select></div>
          <div className="field"><label htmlFor="profile-contact-name">Emergency contact name</label><input id="profile-contact-name" value={contactName} onChange={(event) => setContactName(event.target.value)} maxLength={255} /></div>
          <div className="field"><label htmlFor="profile-contact-phone">Emergency contact phone</label><input id="profile-contact-phone" type="tel" value={contactPhone} onChange={(event) => setContactPhone(event.target.value)} maxLength={30} /></div>
          <p className="field-help">Emergency details are kept in your profile and are not exposed by your public QR credential.</p>
        </>}
        <div className="profile-form-actions"><button className="btn btn-primary" type="submit" disabled={saving}>{saving ? 'Saving…' : 'Save changes'}</button></div>
      </section>
    </form>}
  </div>
}

function SettingsPage({ active }: { active: string }) {
  const [emailAlerts, setEmailAlerts] = useState(() => localStorage.getItem('hl_email_alerts') !== 'false')
  const [accessAlerts, setAccessAlerts] = useState(() => localStorage.getItem('hl_access_alerts') !== 'false')
  const isNotifications = active === 'Notification Settings'
  function updatePreference(key: string, value: boolean, update: (value: boolean) => void) {
    update(value)
    localStorage.setItem(key, String(value))
  }

  return <div className="content">
    <PageHeader title={isNotifications ? 'Notification settings' : 'Account settings'} subtitle={isNotifications ? 'Choose which account alerts this browser should remember.' : 'Manage your preferences and account information.'} />
    <section className="card panel settings-panel">
      <h3>{isNotifications ? 'Account alerts' : 'Notification preferences'}</h3>
      <p className="muted">These preferences are saved in this browser. Email delivery is not enabled yet.</p>
      <label className="preference-row"><span><strong>Security alerts</strong><small>Sign-in and account security notices</small></span><input type="checkbox" checked={emailAlerts} onChange={(event) => updatePreference('hl_email_alerts', event.target.checked, setEmailAlerts)} /></label>
      <label className="preference-row"><span><strong>Health information access</strong><small>Consent and medical record access updates</small></span><input type="checkbox" checked={accessAlerts} onChange={(event) => updatePreference('hl_access_alerts', event.target.checked, setAccessAlerts)} /></label>
    </section>
    {!isNotifications && <section className="card panel settings-panel">
      <h3>Account information</h3>
      <p className="muted">Update your name and personal details from My Profile. Your email address is currently read-only.</p>
    </section>}
  </div>
}

function SecurityPage({ role, onLogout }: { role: Role; onLogout: () => void }) {
  return <div className="content">
    <PageHeader title="Security" subtitle="Review your current account session." />
    <section className="card panel settings-panel">
      <div className="security-status"><span className="security-indicator" /><div><strong>Signed in</strong><p className="muted">You are signed in as {localStorage.getItem('hl_email') || 'your HealthLocker account'}.</p></div></div>
      <div className="security-detail"><span>Account type</span><strong>{roleLabels[role]}</strong></div>
      <div className="security-detail"><span>Authentication</span><strong>Password and signed access token</strong></div>
      <p className="field-help">For security, sign out when using a shared device. Multi-factor authentication is not yet configured.</p>
      <button className="btn btn-secondary" onClick={onLogout}><LogOut size={16} /> Sign out of this device</button>
    </section>
  </div>
}

function NotificationsPage() {
  return <div className="content">
    <PageHeader title="Notifications" subtitle="Account and health information access updates." />
    <section className="card panel empty-notifications">
      <div className="notification-empty-icon"><Bell size={22} /></div>
      <h3>You’re all caught up</h3>
      <p className="muted">New notifications will appear here when notification services are connected.</p>
    </section>
  </div>
}

function PageHeader({ title, subtitle }: { title: string; subtitle: string }) {
  return <div className="page-heading"><div><h1>{title}</h1><p>{subtitle}</p></div></div>
}

function PatientDashboard({ name, active }: { name: string; active: string }) {
  const isRecords = active === 'Medical Records'
  const isConsent = active === 'Sharing & Consent'
  const isEmergency = active === 'Emergency Profile'
  return <div className="content">
    <PageHeader title={isRecords ? 'Medical records' : isConsent ? 'Sharing & consent' : isEmergency ? 'Emergency profile' : `Good morning, ${name}`} subtitle={isRecords ? 'Your verified and personal medical documents' : isConsent ? 'Manage who can access your medical information' : 'Your health identity and secure medical information'} />
    {isEmergency ? <EmergencyProfile /> : isConsent ? <ConsentTable /> : <>
      <div className="stats">
        <Stat label="Medical records" value="12" icon={FileText} />
        <Stat label="Pending requests" value="2" icon={LockKeyhole} />
        <Stat label="Active consents" value="3" icon={ShieldCheck} />
        <Stat label="Health ID" value="Verified" icon={BadgeCheck} />
      </div>
      <div className="grid-2">
        <div className="card panel"><h3>{isRecords ? 'All medical records' : 'Recent medical records'}</h3>
          {['Complete blood count', 'Chest X-ray', 'Prescription - Dr. Mehta', 'Discharge summary'].map((record, index) => <div className="record-row" key={record}><div className="file-icon"><FileText size={19} /></div><div><strong>{record}</strong><div className="muted" style={{ fontSize: 12 }}>CityCare Hospital · {index + 2} Dec 2026</div></div><span className={'badge ' + (index === 2 ? 'pending' : '')}>{index === 2 ? 'Pending' : 'Verified'}</span></div>)}
        </div>
        <div className="card panel"><h3>Health profile</h3><div className="mini-grid" style={{ marginTop: 0 }}><div className="mini-card profile-mini-card"><small>Blood group</small><strong>O+</strong></div><div className="mini-card profile-mini-card"><small>Allergies</small><strong>Penicillin</strong></div></div><button className="btn btn-secondary" style={{ width: '100%', marginTop: 16 }}><QrCode size={17} /> Show emergency QR</button></div>
      </div>
    </>}
  </div>
}

function Stat({ label, value, icon: Icon }: { label: string; value: string; icon: typeof FileText }) {
  return <div className="card stat"><div className="stat-head"><span>{label}</span><div className="stat-icon"><Icon size={17} /></div></div><strong>{value}</strong></div>
}

function ConsentTable() {
  return <div className="card panel"><table className="table"><thead><tr><th>Requester</th><th>Purpose</th><th>Categories</th><th>Expiry</th><th>Status</th></tr></thead><tbody><tr><td><strong>Apollo City Hospital</strong></td><td>Clinical care</td><td>Prescriptions, allergies</td><td>30 Dec 2026</td><td><span className="badge">Approved</span></td></tr><tr><td><strong>Green Cross Clinic</strong></td><td>Second opinion</td><td>Lab reports</td><td>—</td><td><span className="badge pending">Pending</span></td></tr></tbody></table></div>
}

function EmergencyProfile() {
  return <div className="grid-2"><div className="card panel"><h3>Emergency information</h3><table className="table"><tbody><tr><td>Name</td><td><strong>Patient name</strong></td></tr><tr><td>Blood group</td><td><strong>O+</strong></td></tr><tr><td>Critical allergy</td><td><strong>Penicillin</strong></td></tr><tr><td>Emergency contact</td><td><strong>Priya Sharma · +91 98765 43210</strong></td></tr></tbody></table></div><div className="card panel" style={{ textAlign: 'center' }}><h3>Emergency QR credential</h3><div style={{ width: 180, height: 180, background: 'repeating-linear-gradient(90deg,#172d35 0 8px,#fff 8px 16px)', margin: '20px auto', borderRadius: 8 }} /><span className="badge">Active until 30 Dec 2026</span><br /><button className="btn btn-secondary" style={{ marginTop: 16 }}>Renew credential</button></div></div>
}

function GenericDashboard({ name, role, active }: { name: string; role: 'hospital' | 'doctor' | 'administrator'; active: string }) {
  const labels = role === 'hospital' ? ['Registered patients', 'Active doctors', 'Pending requests', 'Record uploads'] : role === 'doctor' ? ['Patients in care', 'Today’s appointments', 'Pending consents', 'Prescriptions'] : ['Active users', 'Hospitals', 'Doctors', 'Security events']
  return <div className="content"><PageHeader title={active === 'Overview' ? `${name}'s workspace` : active} subtitle={role === 'hospital' ? 'Hospital operations and authorised patient workflows' : role === 'doctor' ? 'Clinical workspace with consent-controlled access' : 'Platform governance and monitoring'} /><div className="stats">{labels.map((label, index) => <Stat key={label} label={label} value={['1,284', '46', '8', '132'][index]} icon={[Users, Stethoscope, LockKeyhole, FileText][index]} />)}</div><div className="card panel"><h3>{active === 'Overview' ? 'Recent activity' : active}</h3><table className="table"><thead><tr><th>Activity</th><th>Organisation</th><th>Time</th><th>Status</th></tr></thead><tbody><tr><td>Medical record uploaded</td><td>CityCare Hospital</td><td>10:32 AM</td><td><span className="badge">Completed</span></td></tr><tr><td>Patient access request</td><td>Dr. R. Mehta</td><td>9:18 AM</td><td><span className="badge pending">Pending</span></td></tr></tbody></table></div></div>
}

function EmergencyDashboard() {
  const [resolved, setResolved] = useState(false)
  return <div className="content"><PageHeader title="Emergency identification" subtitle="Authorised break-glass workflow" />{!resolved ? <div className="card form-card" style={{ margin: '20px 0', maxWidth: 680 }}><div className="field"><label>Emergency QR or fallback identifier</label><input placeholder="HL-EMR-SECURE-TOKEN" /></div><div className="field"><label>Emergency reason</label><textarea rows={3} placeholder="Describe the emergency situation" /></div><button className="btn btn-primary" onClick={() => setResolved(true)}><QrCode size={18} /> Resolve emergency identity</button></div> : <div className="grid-2"><div className="card panel"><h3>Permitted emergency identity</h3><p><strong>Name:</strong> Aarav Sharma</p><p><strong>Blood group:</strong> O+</p><p><strong>Critical allergies:</strong> Penicillin</p><p><strong>Emergency contact:</strong> Priya Sharma</p></div><div className="card panel"><h3>Emergency access</h3><p className="muted">Access expires after 30 minutes.</p><span className="badge">Audit event recorded</span></div></div>}</div>
}

function ProtectedRoute({ role, children }: { role: Role; children: React.ReactNode }) {
  const savedRole = localStorage.getItem('hl_role') as Role | null
  if (!savedRole) return <Navigate to="/login" replace />
  if (savedRole !== role) return <Navigate to={rolePath(savedRole)} replace />
  return <>{children}</>
}

export default function App() {
  return (
    <Routes>
      <Route path="/" element={<Navigate to="/login" replace />} />
      <Route path="/welcome" element={<Home />} />
      <Route path="/about" element={<SimplePublicPage title="About HealthLocker" body="HealthLocker creates a unified, consent-controlled health identity for patients across hospitals and care settings." />} />
      <Route path="/how-it-works" element={<SimplePublicPage title="How HealthLocker works" body="Create a HealthLocker ID, keep medical documents privately in your locker, grant time-bound access to providers, and use controlled emergency identification when needed." />} />
      <Route path="/features" element={<SimplePublicPage title="Connected care, protected by consent" body="Health identity, medical records, prescriptions, allergies, consent management, emergency QR credentials and complete access audit trails." />} />
      <Route path="/security" element={<SimplePublicPage title="Security and privacy" body="Sensitive access is authenticated and authorised on the server. Emergency workflows are separate, time-limited and fully audited." />} />
      <Route path="/login" element={<AuthPage />} />
      <Route path="/register" element={<AuthPage register />} />
      <Route path="/patient" element={<ProtectedRoute role="PATIENT"><Portal role="PATIENT" title="Patient portal" /></ProtectedRoute>} />
      <Route path="/hospital" element={<ProtectedRoute role="HOSPITAL_ADMIN"><Portal role="HOSPITAL_ADMIN" title="Hospital workspace" /></ProtectedRoute>} />
      <Route path="/doctor" element={<ProtectedRoute role="DOCTOR"><Portal role="DOCTOR" title="Doctor workspace" /></ProtectedRoute>} />
      <Route path="/emergency" element={<ProtectedRoute role="EMERGENCY_RESPONDER"><Portal role="EMERGENCY_RESPONDER" title="Emergency services" /></ProtectedRoute>} />
      <Route path="/admin" element={<ProtectedRoute role="PLATFORM_ADMIN"><Portal role="PLATFORM_ADMIN" title="Administration" /></ProtectedRoute>} />
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}
