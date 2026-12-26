import { useCallback, useEffect, useState } from 'react'
import api from '../../services/api'
import { STATUS_LABELS, errorMessage, formatDateTime, formatTime } from '../../utils/format'
import { statusBadgeClass } from '../../utils/statusBadge'
import '../Panel.css'

const TABS = [
    { key: 'pending', label: 'Onay bekleyen', statuses: ['PENDING'] },
    { key: 'upcoming', label: 'Onaylı / şarjda', statuses: ['APPROVED', 'IN_PROGRESS'] },
    { key: 'all', label: 'Tümü', statuses: null },
]

function OperatorRequestsPage() {
    const [reservations, setReservations] = useState([])
    const [tab, setTab] = useState('pending')
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [message, setMessage] = useState('')
    const [busyId, setBusyId] = useState(null)

    const load = useCallback(() => {
        return api.get('/operator/reservations')
            .then((res) => {
                setReservations(res.data)
                setError('')
            })
            .catch((err) => setError(errorMessage(err, 'Talepler yüklenemedi.')))
            .finally(() => setLoading(false))
    }, [])

    useEffect(() => {
        load()
        const timer = setInterval(load, 30000)
        return () => clearInterval(timer)
    }, [load])

    const decide = async (reservation, action) => {
        setBusyId(reservation.id)
        setMessage('')
        setError('')
        try {
            await api.post(`/operator/reservations/${reservation.id}/${action}`)
            setMessage(action === 'approve' ? 'Rezervasyon onaylandı.' : 'Rezervasyon reddedildi.')
            await load()
        } catch (err) {
            setError(errorMessage(err))
        } finally {
            setBusyId(null)
        }
    }

    const countFor = (t) => (t.statuses ? reservations.filter((r) => t.statuses.includes(r.status)).length : reservations.length)
    const current = TABS.find((t) => t.key === tab)
    const list = current.statuses ? reservations.filter((r) => current.statuses.includes(r.status)) : reservations

    return (
        <div>
            <h1 className="page-title">Gelen talepler</h1>
            <p className="page-subtitle">
                Onay bekleyen talepler başlangıç saatinden 15 dakika sonrasına kadar karara bağlanmazsa otomatik reddedilir.
            </p>

            <div className="tabs">
                {TABS.map((t) => (
                    <button
                        key={t.key}
                        type="button"
                        className={`tab ${tab === t.key ? 'active' : ''}`}
                        onClick={() => setTab(t.key)}
                    >
                        {t.label} ({countFor(t)})
                    </button>
                ))}
            </div>

            {message && <div className="alert alert-success">{message}</div>}
            {error && <div className="alert alert-danger">{error}</div>}
            {loading && <p className="empty">Yükleniyor…</p>}
            {!loading && list.length === 0 && <p className="empty">Bu listede talep yok.</p>}

            {list.length > 0 && (
                <div className="table-wrapper">
                    <table className="data-table">
                        <thead>
                            <tr>
                                <th>Kullanıcı</th>
                                <th>İstasyon / ünite</th>
                                <th>Zaman</th>
                                <th>Durum</th>
                                <th></th>
                            </tr>
                        </thead>
                        <tbody>
                            {list.map((r) => (
                                <tr key={r.id}>
                                    <td>
                                        {r.userFullName}
                                        <div className="muted">{r.userEmail}</div>
                                    </td>
                                    <td>
                                        {r.stationName}
                                        <div className="muted">{r.connectorType} · {r.chargingType}</div>
                                    </td>
                                    <td>
                                        {formatDateTime(r.startTime)} – {formatTime(r.endTime)}
                                        {r.checkedInAt && <div className="muted">Geldi: {formatTime(r.checkedInAt)}</div>}
                                    </td>
                                    <td>
                                        <span className={`badge ${statusBadgeClass(r.status)}`}>{STATUS_LABELS[r.status]}</span>
                                    </td>
                                    <td>
                                        {r.canDecide && (
                                            <div className="reservation-actions">
                                                <button
                                                    type="button"
                                                    className="btn btn-small"
                                                    disabled={busyId === r.id}
                                                    onClick={() => decide(r, 'approve')}
                                                >
                                                    Onayla
                                                </button>
                                                <button
                                                    type="button"
                                                    className="btn btn-danger btn-small"
                                                    disabled={busyId === r.id}
                                                    onClick={() => decide(r, 'reject')}
                                                >
                                                    Reddet
                                                </button>
                                            </div>
                                        )}
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    )
}

export default OperatorRequestsPage
