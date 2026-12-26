import { NavLink, Outlet, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/useAuth'
import './AppLayout.css'

const ROLE_LABELS = {
    USER: 'Kullanıcı',
    OPERATOR: 'İşletmeci',
}

function AppLayout() {
    const { user, logout } = useAuth()
    const navigate = useNavigate()
    const isOperator = user.role === 'OPERATOR'

    const handleLogout = async () => {
        await logout()
        navigate('/')
    }

    const linkClass = ({ isActive }) => (isActive ? 'nav-link active' : 'nav-link')

    return (
        <div className="app-shell">
            <aside className="app-sidebar">
                <div className="app-brand">
                    <span className="bolt">⚡</span> ŞarjBul
                </div>

                <nav className="app-nav">
                    <span className="nav-section">Menü</span>
                    <NavLink to="/panel/istasyonlar" className={linkClass}>İstasyonlar</NavLink>
                    <NavLink to="/panel/rezervasyonlarim" className={linkClass}>Rezervasyonlarım</NavLink>
                    <NavLink to="/panel/sarj-gecmisim" className={linkClass}>Şarj geçmişim</NavLink>
                    <NavLink to="/panel/profil" className={linkClass}>Profilim</NavLink>

                    {isOperator && (
                        <>
                            <span className="nav-section">İşletmeci</span>
                            <NavLink to="/panel/isletmeci/talepler" className={linkClass}>Gelen talepler</NavLink>
                            <NavLink to="/panel/isletmeci/istasyonlarim" className={linkClass}>İstasyonlarım</NavLink>
                        </>
                    )}
                </nav>

                <div className="app-user">
                    <span className="app-user-name">{user.name} {user.surname}</span>
                    <span className={`app-role ${isOperator ? 'app-role-operator' : ''}`}>
                        {ROLE_LABELS[user.role]}
                    </span>
                    <button type="button" className="btn-logout" onClick={handleLogout}>Çıkış</button>
                </div>
            </aside>

            <main className="app-main">
                <Outlet />
            </main>
        </div>
    )
}

export default AppLayout
