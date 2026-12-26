import { Navigate, Outlet } from 'react-router-dom'
import { useAuth } from '../context/useAuth'

function ProtectedRoute({ roles }) {
    const { user, loading } = useAuth()

    if (loading) {
        return <p className="page-loading">Yükleniyor…</p>
    }
    if (!user) {
        return <Navigate to="/" replace />
    }
    if (roles && !roles.includes(user.role)) {
        return <Navigate to="/panel/istasyonlar" replace />
    }
    return <Outlet />
}

export default ProtectedRoute
