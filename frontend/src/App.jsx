import { Navigate, Route, Routes } from 'react-router-dom'
import LoginChoicePage from './pages/LoginChoice'
import LoginPage from './pages/LoginPage'
import RegisterPage from './pages/RegisterPage'
import ProtectedRoute from './components/ProtectedRoute'
import AppLayout from './components/AppLayout'
import StationsPage from './pages/StationsPage'
import StationDetailPage from './pages/StationDetailPage'
import MyReservationsPage from './pages/MyReservationsPage'
import ChargingHistoryPage from './pages/ChargingHistoryPage'
import ProfilePage from './pages/ProfilePage'
import OperatorRequestsPage from './pages/operator/OperatorRequestsPage'
import OperatorStationsPage from './pages/operator/OperatorStationsPage'

function App() {
    return (
        <Routes>
            <Route path="/" element={<LoginChoicePage />} />
            <Route path="/giris/kullanici" element={<LoginPage role="USER" />} />
            <Route path="/giris/yetkili" element={<LoginPage role="OPERATOR" />} />
            <Route path="/kayit" element={<RegisterPage />} />

            <Route element={<ProtectedRoute roles={['USER', 'OPERATOR']} />}>
                <Route path="/panel" element={<AppLayout />}>
                    <Route index element={<Navigate to="istasyonlar" replace />} />
                    <Route path="istasyonlar" element={<StationsPage />} />
                    <Route path="istasyonlar/:id" element={<StationDetailPage />} />
                    <Route path="rezervasyonlarim" element={<MyReservationsPage />} />
                    <Route path="sarj-gecmisim" element={<ChargingHistoryPage />} />
                    <Route path="profil" element={<ProfilePage />} />

                    <Route element={<ProtectedRoute roles={['OPERATOR']} />}>
                        <Route path="isletmeci/talepler" element={<OperatorRequestsPage />} />
                        <Route path="isletmeci/istasyonlarim" element={<OperatorStationsPage />} />
                    </Route>
                </Route>
            </Route>

            <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
    )
}

export default App
