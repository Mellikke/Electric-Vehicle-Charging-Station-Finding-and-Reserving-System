import { useState } from 'react'
import { useNavigate, Link } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import './LoginPage.css'

const TEXTS = {
    USER: {
        title: 'Kullanıcı girişi',
        redirect: '/panel/istasyonlar',
    },
    OPERATOR: {
        title: 'Yetkili girişi',
        redirect: '/panel/isletmeci/talepler',
    },
}

function LoginPage({ role }) {
    const navigate = useNavigate()
    const { login, logout } = useAuth()
    const text = TEXTS[role]

    const [email, setEmail] = useState('')
    const [password, setPassword] = useState('')
    const [showPassword, setShowPassword] = useState(false)
    const [error, setError] = useState('')
    const [loading, setLoading] = useState(false)

    const handleSubmit = async (e) => {
        e.preventDefault()
        setError('')

        if (!email || !password) {
            setError('E-posta ve şifre alanları boş bırakılamaz.')
            return
        }

        setLoading(true)
        try {
            const user = await login(email, password)

            if (user.role !== role) {
                await logout()
                setError(role === 'USER'
                    ? 'Bu hesap bir kullanıcı hesabı değil. Yetkili girişini deneyin.'
                    : 'Bu hesap bir işletmeci hesabı değil. Kullanıcı girişini deneyin.')
                return
            }

            navigate(text.redirect)
        } catch (err) {
            if (err.response?.status === 401) {
                setError('E-posta veya şifre hatalı.')
            } else if (err.response?.status === 403) {
                setError(err.response.data?.message ?? 'Bu hesapla buradan giriş yapılamaz.')
            } else {
                setError('Sunucuya ulaşılamadı. Lütfen daha sonra tekrar deneyin.')
            }
        } finally {
            setLoading(false)
        }
    }

    return (
        <div className="login-page">
            <div className="login-card">
                <Link to="/" className="back-link">← Giriş seçimine dön</Link>

                <div className="brand">
                    <span className="bolt">⚡</span> ŞarjBul
                </div>

                <span className={`role-badge ${role === 'OPERATOR' ? 'role-operator' : ''}`}>
          {text.title}
        </span>
                <p className="subtitle">{text.subtitle}</p>

                {error && <div className="alert-error">{error}</div>}

                <form onSubmit={handleSubmit} noValidate>
                    <div className="form-group">
                        <label htmlFor="email">E-posta</label>
                        <input
                            id="email"
                            type="email"
                            placeholder="ornek@mail.com"
                            value={email}
                            onChange={(e) => setEmail(e.target.value)}
                            autoComplete="email"
                            autoFocus
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="password">Şifre</label>
                        <div className="password-wrapper">
                            <input
                                id="password"
                                type={showPassword ? 'text' : 'password'}
                                placeholder="Şifrenizi girin"
                                value={password}
                                onChange={(e) => setPassword(e.target.value)}
                                autoComplete="current-password"
                            />
                            <button
                                type="button"
                                className="toggle-password"
                                onClick={() => setShowPassword(!showPassword)}
                            >
                                {showPassword ? 'Gizle' : 'Göster'}
                            </button>
                        </div>
                    </div>

                    <button type="submit" className="btn-submit" disabled={loading}>
                        {loading ? 'Giriş yapılıyor…' : 'Giriş yap'}
                    </button>
                </form>

                <p className="register">
                    Hesabın yok mu? <Link to="/kayit">Kayıt ol</Link>
                </p>
            </div>
        </div>
    )
}

export default LoginPage