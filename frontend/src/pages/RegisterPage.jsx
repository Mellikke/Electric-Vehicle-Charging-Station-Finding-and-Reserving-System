import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import { errorMessage } from '../utils/format'
import './LoginPage.css'
import './RegisterPage.css'

function RegisterPage() {
    const navigate = useNavigate()
    const { register } = useAuth()

    const [form, setForm] = useState({ name: '', surname: '', email: '', password: '', passwordRepeat: '' })
    const [error, setError] = useState('')
    const [loading, setLoading] = useState(false)

    const handleChange = (e) => {
        setForm({ ...form, [e.target.name]: e.target.value })
    }

    const handleSubmit = async (e) => {
        e.preventDefault()
        setError('')

        if (!form.name.trim() || !form.surname.trim() || !form.email.trim() || !form.password) {
            setError('Bütün alanları doldurun.')
            return
        }
        if (form.password.length < 6) {
            setError('Şifre en az 6 karakter olmalıdır.')
            return
        }
        if (form.password !== form.passwordRepeat) {
            setError('Şifreler birbiriyle aynı değil.')
            return
        }

        setLoading(true)
        try {
            await register({
                name: form.name.trim(),
                surname: form.surname.trim(),
                email: form.email.trim(),
                password: form.password,
            })
            navigate('/panel/istasyonlar')
        } catch (err) {
            setError(errorMessage(err, 'Kayıt sırasında bir hata oluştu.'))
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

                <span className="role-badge">Yeni hesap oluştur</span>

                {error && <div className="alert-error">{error}</div>}

                <form onSubmit={handleSubmit} noValidate>
                    <div className="register-row">
                        <div className="form-group">
                            <label htmlFor="name">Ad</label>
                            <input id="name" name="name" value={form.name} onChange={handleChange} autoFocus />
                        </div>
                        <div className="form-group">
                            <label htmlFor="surname">Soyad</label>
                            <input id="surname" name="surname" value={form.surname} onChange={handleChange} />
                        </div>
                    </div>

                    <div className="form-group">
                        <label htmlFor="email">E-posta</label>
                        <input
                            id="email"
                            name="email"
                            type="email"
                            placeholder="ornek@mail.com"
                            value={form.email}
                            onChange={handleChange}
                            autoComplete="email"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="password">Şifre</label>
                        <input
                            id="password"
                            name="password"
                            type="password"
                            placeholder="En az 6 karakter"
                            value={form.password}
                            onChange={handleChange}
                            autoComplete="new-password"
                        />
                    </div>

                    <div className="form-group">
                        <label htmlFor="passwordRepeat">Şifre (tekrar)</label>
                        <input
                            id="passwordRepeat"
                            name="passwordRepeat"
                            type="password"
                            value={form.passwordRepeat}
                            onChange={handleChange}
                            autoComplete="new-password"
                        />
                    </div>

                    <button type="submit" className="btn-submit" disabled={loading}>
                        {loading ? 'Kayıt yapılıyor…' : 'Kayıt ol'}
                    </button>
                </form>

                <p className="register">
                    Zaten hesabın var mı? <Link to="/giris/kullanici">Giriş yap</Link>
                </p>
            </div>
        </div>
    )
}

export default RegisterPage
