import { useState } from 'react'
import type { FormEvent } from 'react'
import { Link, Navigate, Route, Routes, useNavigate } from 'react-router-dom'
import {
  Activity, Bell, ClipboardCheck, FileText, HeartPulse, Hospital, LayoutDashboard,
  LockKeyhole, LogOut, ShieldCheck, Stethoscope, Upload, UserRound, Users,
  BadgeCheck, Clock3, QrCode, Search, Settings, Siren
} from 'lucide-react'

type Role = 'PATIENT' | 'HOSPITAL_ADMIN' | 'DOCTOR' | 'EMERGENCY_RESPONDER' | 'PLATFORM_ADMIN'

const roleLabels: Record<Role, string> = {
  PATIENT: 'Patient',
  HOSPITAL_ADMIN: 'Hospital Admin',
  DOCTOR: 'Doctor',
  EMERGENCY_RESPONDER: 'Emergency Responder',
  PLATFORM_ADMIN: 'Platform Admin',
}

function Brand() {
  return <Link className="brand" to="/"><div className="brand-mark"><HeartPulse size={21} /></div><span>HealthLocker</span></Link>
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

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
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
      if (!response.ok) throw new Error(register ? 'Registration failed' : 'Invalid credentials')
      const data = await response.json()
      localStorage.setItem('hl_token', data.accessToken || '')
      localStorage.setItem('hl_role', data.role || role)
      localStorage.setItem('hl_name', data.fullName || String(form.get('name') || 'HealthLocker User'))
      navigate(rolePath(data.role || role))
    } catch (err) {
      setError(err instanceof Error ? err.message : 'Unable to continue')
    }
  }

  return (
    <main className="auth-shell">
      <section className="auth-brand-panel">
        <Brand />
        <div className="auth-brand-copy">
          <div className="eyebrow" style={{ color: '#a9d9ca' }}>Digital health identity</div>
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
          <button className="btn btn-primary" style={{ width: '100%' }}>{register ? 'Create account' : 'Sign in securely'}</button>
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
  const items = sideItems[role]
  const name = localStorage.getItem('hl_name') || roleLabels[role]

  function logout() {
    localStorage.clear()
    navigate('/login')
  }

  return (
    <div className="portal">
      <aside className="sidebar">
        <div className="brand"><div className="brand-mark"><HeartPulse size={20} /></div><span>HealthLocker</span></div>
        <nav className="side-nav">
          {items.map(({ label, icon: Icon }) => <button key={label} className={'side-link ' + (active === label ? 'active' : '')} onClick={() => setActive(label)}><Icon size={18} /><span>{label}</span></button>)}
        </nav>
        <button className="side-link side-footer" onClick={logout}><LogOut size={18} /><span>Sign out</span></button>
      </aside>
      <main className="portal-main">
        <header className="topbar"><h2>{title}</h2><div style={{ display: 'flex', alignItems: 'center', gap: 12 }}><Bell size={19} /><div className="avatar">{name[0]?.toUpperCase() || 'H'}</div></div></header>
        <Dashboard role={role} name={name} active={active} />
      </main>
    </div>
  )
}

function Dashboard({ role, name, active }: { role: Role; name: string; active: string }) {
  if (role === 'PATIENT') return <PatientDashboard name={name} active={active} />
  if (role === 'HOSPITAL_ADMIN') return <GenericDashboard name={name} role="hospital" active={active} />
  if (role === 'DOCTOR') return <GenericDashboard name={name} role="doctor" active={active} />
  if (role === 'EMERGENCY_RESPONDER') return <EmergencyDashboard />
  return <GenericDashboard name={name} role="administrator" active={active} />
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
        <div className="card panel"><h3>Health profile</h3><div className="mini-grid" style={{ marginTop: 0 }}><div className="mini-card" style={{ background: '#edf5f2', color: '#172d35', border: 0 }}><small>Blood group</small><strong>O+</strong></div><div className="mini-card" style={{ background: '#edf5f2', color: '#172d35', border: 0 }}><small>Allergies</small><strong>Penicillin</strong></div></div><button className="btn btn-secondary" style={{ width: '100%', marginTop: 16 }}><QrCode size={17} /> Show emergency QR</button></div>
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
