import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../services/api'
import {
    STATUS_LABELS,
    errorMessage,
    formatDateTime,
    formatMoney,
    formatNumber,
    formatTime,
} from '../utils/format'
import { ACTIVE_STATUSES, statusBadgeClass } from '../utils/statusBadge'
import { useConfirm } from '../components/useConfirm'
import ReviewPromptDialog from '../components/ReviewPromptDialog'
import './Panel.css'

function MyReservationsPage() {
    const [reservations, setReservations] = useState([])
    const [tab, setTab] = useState('active')
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')
    const [message, setMessage] = useState('')
    const [busyId, setBusyId] = useState(null)
    const { confirm, dialog } = useConfirm()
    const [reviewTarget, setReviewTarget] = useState(null)
    const closeReview = useCallback(() => setReviewTarget(null), [])
    const [now, setNow] = useState(() => Date.now())

    const load = useCallback(() => {
        return api.get('/reservations/my')
            .then((res) => {
                setReservations(res.data)
                setNow(Date.now())
                setError('')
            })
            .catch((err) => setError(errorMessage(err, 'Rezervasyonlar yüklenemedi.')))
            .finally(() => setLoading(false))
    }, [])

    useEffect(() => {
        load()
        const timer = setInterval(load, 30000)
        return () => clearInterval(timer)
    }, [load])

    useEffect(() => {
        const upcoming = reservations
            .filter((r) => r.status === 'APPROVED')
            .map((r) => new Date(r.startTime).getTime())
            .filter((time) => time > now)
        if (upcoming.length === 0) return undefined
        const timer = setTimeout(load, Math.min(...upcoming) - now + 1000)
        return () => clearTimeout(timer)
    }, [reservations, now, load])

    const runAction = async (reservation, action, successText, confirmOptions) => {
        if (confirmOptions && !(await confirm(confirmOptions))) {
            return
        }
        setBusyId(reservation.id)
        setMessage('')
        setError('')
        try {
            const res = await api.post(`/reservations/${reservation.id}/${action}`)
            setMessage(successText)
            await load()
            if (action === 'finish' && res.data.canReview) {
                setReviewTarget(res.data)
            }
        } catch (err) {
            setError(errorMessage(err))
        } finally {
            setBusyId(null)
        }
    }

    const active = reservations.filter((r) => ACTIVE_STATUSES.includes(r.status))
    const past = reservations.filter((r) => !ACTIVE_STATUSES.includes(r.status))
    const list = tab === 'active' ? active : past

    return (
        <div>
            <h1 className="page-title">Rezervasyonlarım</h1>
            <p className="page-subtitle">
                Onaylanan rezervasyonda başlangıç saati gelince "Şarja başla" butonu açılır. Şarjı başlangıçtan
                en geç 15 dakika sonrasına kadar başlatmazsanız rezervasyon düşer.
            </p>

            <div className="tabs">
                <button type="button" className={`tab ${tab === 'active' ? 'active' : ''}`} onClick={() => setTab('active')}>
                    Aktif ({active.length})
                </button>
                <button type="button" className={`tab ${tab === 'past' ? 'active' : ''}`} onClick={() => setTab('past')}>
                    Geçmiş ({past.length})
                </button>
            </div>

            {message && <div className="alert alert-success">{message}</div>}
            {error && <div className="alert alert-danger">{error}</div>}

            {loading && <p className="empty">Yükleniyor…</p>}
            {!loading && list.length === 0 && (
                <p className="empty">
                    {tab === 'active'
                        ? <>Aktif rezervasyonunuz yok. <Link to="/panel/istasyonlar">İstasyon ara →</Link></>
                        : 'Geçmiş rezervasyonunuz yok.'}
                </p>
            )}

            {list.map((r) => {
                const fullMinutes = (new Date(r.endTime) - new Date(r.startTime)) / 60000
                const maxCost = ((Number(r.powerKw) * fullMinutes) / 60) * Number(r.pricePerKwh)

                let elapsedMinutes = 0
                if (r.status === 'IN_PROGRESS' && r.checkedInAt) {
                    const until = Math.min(now, new Date(r.endTime).getTime())
                    elapsedMinutes = Math.max(1, Math.floor((until - new Date(r.checkedInAt).getTime()) / 60000))
                }
                const elapsedCost = ((Number(r.powerKw) * elapsedMinutes) / 60) * Number(r.pricePerKwh)

                return (
                    <div key={r.id} className="panel-card reservation-card">
                        <div className="unit-info">
                            <div className="reservation-actions">
                                <h3>
                                    <Link to={`/panel/istasyonlar/${r.stationId}`}>{r.stationName}</Link>
                                </h3>
                                <span className={`badge ${statusBadgeClass(r.status)}`}>{STATUS_LABELS[r.status]}</span>
                            </div>
                            <span className="muted">{r.district} / {r.city}</span>
                            <span>
                                {formatDateTime(r.startTime)} – {formatTime(r.endTime)}
                            </span>
                            <span className="muted">
                                {r.connectorType} · {r.chargingType} · {formatNumber(r.powerKw, 1)} kW · {formatMoney(r.pricePerKwh)} / kWh
                            </span>
                            {(r.status === 'PENDING' || r.status === 'APPROVED') && (
                                <span className="muted">
                                    Tüm süreyi kullanırsanız en fazla {formatMoney(maxCost)}. Ücret, gerçekten şarj ettiğiniz süreye göre hesaplanır.
                                </span>
                            )}
                            {r.status === 'APPROVED' && !r.canCheckIn && new Date(r.startTime).getTime() > now && (
                                <span className="muted">
                                    Şarjı {formatTime(r.startTime)} itibarıyla başlatabilirsiniz.
                                </span>
                            )}
                            {r.status === 'IN_PROGRESS' && r.checkedInAt && (
                                <span className="muted">
                                    Şarj başlangıcı: {formatTime(r.checkedInAt)} · Şu ana kadar {elapsedMinutes} dk, yaklaşık {formatMoney(elapsedCost)}.
                                    {' '}Bitirmeyi unutursanız şarj {formatTime(r.endTime)}'da otomatik biter.
                                </span>
                            )}
                            {r.status === 'COMPLETED' && r.chargedCost != null && (
                                <span>
                                    Şarj süresi: <strong>{r.chargedMinutes} dk</strong> · {formatNumber(r.chargedEnergyKwh)} kWh ·
                                    {' '}Ödenen: <strong>{formatMoney(r.chargedCost)}</strong>
                                </span>
                            )}
                        </div>

                        <div className="reservation-actions">
                            {r.canCheckIn && (
                                <button
                                    type="button"
                                    className="btn btn-small"
                                    disabled={busyId === r.id}
                                    onClick={() => runAction(r, 'check-in', 'Şarj başladı.')}
                                >
                                    Şarja başla
                                </button>
                            )}
                            {r.canFinish && (
                                <button
                                    type="button"
                                    className="btn btn-small"
                                    disabled={busyId === r.id}
                                    onClick={() => runAction(
                                        r,
                                        'finish',
                                        'Şarj tamamlandı. Ücret bilgisi Şarj geçmişim sayfasında.',
                                        {
                                            title: 'Şarjı bitir',
                                            message: `${r.stationName} istasyonundaki şarjı şimdi bitirmek istiyor musunuz? Ücret, şarj ettiğiniz süreye göre hesaplanacak.`,
                                            confirmText: 'Şarjı bitir',
                                        },
                                    )}
                                >
                                    Şarjı bitir
                                </button>
                            )}
                            {r.canCancel && (
                                <button
                                    type="button"
                                    className="btn btn-danger btn-small"
                                    disabled={busyId === r.id}
                                    onClick={() => runAction(
                                        r,
                                        'cancel',
                                        'Rezervasyon iptal edildi.',
                                        {
                                            title: 'Rezervasyonu iptal et',
                                            message: `${r.stationName} için ${formatDateTime(r.startTime)} tarihli rezervasyonunuz iptal edilecek. Bu işlem geri alınamaz.`,
                                            confirmText: 'İptal et',
                                            cancelText: 'Vazgeç',
                                            danger: true,
                                        },
                                    )}
                                >
                                    İptal et
                                </button>
                            )}
                            {r.canReview && (
                                <Link to={`/panel/istasyonlar/${r.stationId}#degerlendirme`} className="btn btn-small">
                                    Değerlendir
                                </Link>
                            )}
                            {r.reviewed && (
                                <Link to={`/panel/istasyonlar/${r.stationId}#degerlendirme`} className="muted">
                                    Değerlendirildi ✓
                                </Link>
                            )}
                        </div>
                    </div>
                )
            })}

            {dialog}
            <ReviewPromptDialog
                reservation={reviewTarget}
                onClose={closeReview}
                onSaved={() => {
                    setReviewTarget(null)
                    setMessage('Değerlendirmeniz kaydedildi, teşekkürler.')
                    load()
                }}
            />
        </div>
    )
}

export default MyReservationsPage
