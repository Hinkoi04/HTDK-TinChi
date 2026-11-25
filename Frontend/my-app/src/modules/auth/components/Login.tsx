import { useState, type FormEvent } from 'react'
import './Login.css'

export default function Login({ onLogin }: { onLogin: () => void }) {
  const [studentId, setStudentId] = useState('')
  const [password, setPassword] = useState('')
  const [showPassword, setShowPassword] = useState(false)
  const [error, setError] = useState('')
  const [help, setHelp] = useState(false)

  function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    if (studentId.trim() !== '22110042' || password !== 'demo123') {
      setError('Thông tin chưa đúng. Vui lòng dùng tài khoản mẫu bên dưới.')
      return
    }
    setPassword('')
    onLogin()
  }

  return <div className="login-page">
    <div className="login-brand">
      <span className="brand-logo"><svg width="30" height="30" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="m2 9 10-5 10 5-10 5L2 9Zm4 2v6c4 3 8 3 12 0v-6m4-2v7" /></svg></span>
      <span>UniPortal<small>CỔNG THÔNG TIN SINH VIÊN</small></span>
    </div>
    <main className="login-card">
      <div className="login-heading"><span className="login-eyebrow">CHÀO MỪNG BẠN TRỞ LẠI</span><h1>Đăng nhập sinh viên</h1></div>
      <form onSubmit={submit}>
        <label htmlFor="student-id">Mã sinh viên</label>
        <input id="student-id" type="text" name="username" autoComplete="username" placeholder="Nhập mã sinh viên" value={studentId} onChange={e => { setStudentId(e.target.value); setError('') }} required aria-describedby={error ? 'login-error' : undefined} />
        <div className="password-label"><label htmlFor="password">Mật khẩu</label><button type="button" onClick={() => setHelp(!help)}>Quên mật khẩu?</button></div>
        <div className="password-field"><input id="password" name="password" autoComplete="current-password" type={showPassword ? 'text' : 'password'} placeholder="Nhập mật khẩu" value={password} onChange={e => { setPassword(e.target.value); setError('') }} required aria-describedby={error ? 'login-error' : undefined} /><button type="button" aria-label={showPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'} aria-pressed={showPassword} onClick={() => setShowPassword(!showPassword)}>{showPassword ? 'Ẩn' : 'Hiện'}</button></div>
        {help && <p className="login-help" role="status">Vui lòng liên hệ Phòng Đào tạo để được hỗ trợ đặt lại mật khẩu. Bản minh họa chưa hỗ trợ khôi phục tài khoản.</p>}
        {error && <p id="login-error" className="login-error" role="alert">{error}</p>}
        <button className="primary-button login-submit" type="submit">Đăng nhập <span aria-hidden="true">→</span></button>
      </form>
      <div className="demo-account"><div><strong>Tài khoản trải nghiệm</strong><span>22110042 <i>/</i> demo123</span></div><button type="button" onClick={() => { setStudentId('22110042'); setPassword('demo123'); setError('') }}>Điền mẫu</button></div>
    </main>
    <div className="login-footer">© 2026 UniPortal · Cổng thông tin sinh viên</div>
  </div>
}
