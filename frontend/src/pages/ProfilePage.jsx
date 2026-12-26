import { useState } from 'react'
import api from '../services/api'
import { useAuth } from '../context/useAuth'
import { errorMessage } from '../utils/format'
import './Panel.css'

function ProfilePage() {
    const { user, refreshUser } = useAuth()

    const [name, setName] = useState(user.name)
    const [surname, setSurname] = useState(user.surname)
    const [infoMsg, setInfoMsg] = useState('')
    const [infoErr, setInfoErr] = useState('')
    const [savingInfo, setSavingInfo] = useState(false)

    const saveInfo = async (e) => {
        e.preventDefault()
        setInfoMsg('')
        setInfoErr('')
        if (!name.trim() || !surname.trim()) {
            setInfoErr('Ad ve soyad boş bırakılamaz.')
            return
        }
        setSavingInfo(true)
        try {
            await api.put('/profile', { name: name.trim(), surname: surname.trim() })
            await refreshUser()
            setInfoMsg('Bilgileriniz güncellendi.')
        } catch (err) {
            setInfoErr(errorMessage(err, 'Bilgiler güncellenemedi.'))
        } finally {
            setSavingInfo(false)
        }
    }

    const [currentPassword, setCurrentPassword] = useState('')
    const [newPassword, setNewPassword] = useState('')
    const [newPasswordRepeat, setNewPasswordRepeat] = useState('')
    const [pwMsg, setPwMsg] = useState('')
    const [pwErr, setPwErr] = useState('')
    const [savingPw, setSavingPw] = useState(false)

    const savePassword = async (e) => {
        e.preventDefault()
        setPwMsg('')
        setPwErr('')
        if (newPassword.length < 6) {
            setPwErr('Yeni şifre en az 6 karakter olmalıdır.')
            return
        }
        if (newPassword !== newPasswordRepeat) {
            setPwErr('Yeni şifreler birbiriyle aynı değil.')
            return
        }
        setSavingPw(true)
        try {
            await api.put('/profile/password', { currentPassword, newPassword })
            setPwMsg('Şifreniz değiştirildi.')
            setCurrentPassword('')
            setNewPassword('')
            setNewPasswordRepeat('')
        } catch (err) {
            setPwErr(errorMessage(err, 'Şifre değiştirilemedi.'))
        } finally {
            setSavingPw(false)
        }
    }

    const roleLabel = user.role === 'OPERATOR' ? 'İşletmeci' : 'Kullanıcı'

    return (
        <div>
            <h1 className="page-title">Profilim</h1>
            <p className="page-subtitle">Hesap bilgilerinizi buradan güncelleyebilirsiniz.</p>

            <div className="panel-card">
                <h3>Hesap bilgileri</h3>
                {infoMsg && <div className="alert alert-success">{infoMsg}</div>}
                {infoErr && <div className="alert alert-danger">{infoErr}</div>}
                <form onSubmit={saveInfo} className="profile-form">
                    <label className="field">
                        Ad
                        <input value={name} onChange={(e) => setName(e.target.value)} />
                    </label>
                    <label className="field">
                        Soyad
                        <input value={surname} onChange={(e) => setSurname(e.target.value)} />
                    </label>
                    <label className="field">
                        E-posta
                        <input value={user.email} disabled />
                        <span className="muted">E-posta adresi değiştirilemez.</span>
                    </label>
                    <label className="field">
                        Rol
                        <input value={roleLabel} disabled />
                    </label>
                    <div>
                        <button type="submit" className="btn" disabled={savingInfo}>
                            {savingInfo ? 'Kaydediliyor…' : 'Kaydet'}
                        </button>
                    </div>
                </form>
            </div>

            <div className="panel-card">
                <h3>Şifre değiştir</h3>
                {pwMsg && <div className="alert alert-success">{pwMsg}</div>}
                {pwErr && <div className="alert alert-danger">{pwErr}</div>}
                <form onSubmit={savePassword} className="profile-form">
                    <label className="field">
                        Mevcut şifre
                        <input
                            type="password"
                            value={currentPassword}
                            onChange={(e) => setCurrentPassword(e.target.value)}
                            autoComplete="current-password"
                        />
                    </label>
                    <label className="field">
                        Yeni şifre
                        <input
                            type="password"
                            value={newPassword}
                            onChange={(e) => setNewPassword(e.target.value)}
                            autoComplete="new-password"
                        />
                    </label>
                    <label className="field">
                        Yeni şifre (tekrar)
                        <input
                            type="password"
                            value={newPasswordRepeat}
                            onChange={(e) => setNewPasswordRepeat(e.target.value)}
                            autoComplete="new-password"
                        />
                    </label>
                    <div>
                        <button type="submit" className="btn" disabled={savingPw}>
                            {savingPw ? 'Değiştiriliyor…' : 'Şifreyi değiştir'}
                        </button>
                    </div>
                </form>
            </div>
        </div>
    )
}

export default ProfilePage
