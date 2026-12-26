import { useNavigate } from 'react-router-dom'
import './LoginChoice.css'

function LoginChoice() {
const navigate = useNavigate()

return (
<div className="choice-page">
  <div className="choice-card">
    <div className="brand">
      <span className="bolt">⚡</span> ŞarjBul
    </div>

    <h1>Nasıl giriş yapmak istersiniz?</h1>

    <button className="btn btn-primary" onClick={() => navigate('/giris/kullanici')}>
    Kullanıcı girişi
    </button>

    <button className="btn btn-outline" onClick={() => navigate('/giris/yetkili')}>
    Yetkili girişi
    </button>

    <p className="register">
      Hesabın yok mu? <a onClick={() => navigate('/kayit')}>Kayıt ol</a>
    </p>

    <a className="admin-link" href="/admin">
      Sistem yöneticisi girişi
    </a>
  </div>
</div>
)
}

export default LoginChoice