import { useCallback, useEffect, useMemo, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import api from '../services/api'
import StationReviews from '../components/StationReviews'
import {
    UNIT_STATUS_LABELS,
    errorMessage,
    formatDay,
    formatMoney,
    formatNumber,
    toDateValue,
} from '../utils/format'
import './Panel.css'

const SLOT_MINUTES = 15
const MAX_DAYS_AHEAD = 7

function toDate(dateValue, timeValue) {
    return new Date(`${dateValue}T${timeValue}:00`)
}

function buildDaySlots() {
    const slots = []
    for (let minutes = 0; minutes < 24 * 60; minutes += SLOT_MINUTES) {
        const h = String(Math.floor(minutes / 60)).padStart(2, '0')
        const m = String(minutes % 60).padStart(2, '0')
        slots.push(`${h}:${m}`)
    }
    return slots
}

const DAY_SLOTS = buildDaySlots()

function ReservationForm({ unit, onCreated }) {
    const days = useMemo(() => {
        const list = []
        const today = new Date()
        for (let i = 0; i <= MAX_DAYS_AHEAD; i++) {
            const d = new Date(today)
            d.setDate(today.getDate() + i)
            list.push(toDateValue(d))
        }
        return list
    }, [])

    const [date, setDate] = useState(days[0])
    const [duration, setDuration] = useState(unit.durationOptions[0])
    const [time, setTime] = useState('')
    const [error, setError] = useState('')
    const [saving, setSaving] = useState(false)

    const busy = useMemo(
        () => unit.busySlots.map((b) => ({ start: new Date(b.start), end: new Date(b.end) })),
        [unit.busySlots],
    )

    const slots = useMemo(() => {
        const now = new Date()
        const limit = new Date(now.getTime() + MAX_DAYS_AHEAD * 24 * 60 * 60 * 1000)
        return DAY_SLOTS
            .map((value) => {
                const start = toDate(date, value)
                const end = new Date(start.getTime() + duration * 60 * 1000)
                const overlaps = busy.some((b) => b.start < end && b.end > start)
                return { value, start, disabled: overlaps || start > limit }
            })
            .filter((slot) => slot.start > now)
    }, [date, duration, busy])

    const selectedTime = slots.some((s) => s.value === time && !s.disabled) ? time : ''

    const energy = (Number(unit.powerKw) * duration) / 60
    const cost = energy * Number(unit.pricePerKwh)

    const handleSubmit = async () => {
        if (!selectedTime) {
            setError('Lütfen bir başlangıç saati seçin.')
            return
        }
        setSaving(true)
        setError('')
        try {
            await api.post('/reservations', {
                unitId: unit.id,
                startTime: `${date}T${selectedTime}:00`,
                durationMinutes: duration,
            })
            setTime('')
            onCreated()
        } catch (err) {
            setError(errorMessage(err, 'Rezervasyon oluşturulamadı.'))
        } finally {
            setSaving(false)
        }
    }

    return (
        <div className="reservation-form">
            {error && <div className="alert alert-danger">{error}</div>}

            <div className="field">
                Gün
                <div className="chip-group">
                    {days.map((d) => (
                        <button
                            key={d}
                            type="button"
                            className={`chip ${d === date ? 'selected' : ''}`}
                            onClick={() => setDate(d)}
                        >
                            {formatDay(`${d}T00:00:00`)}
                        </button>
                    ))}
                </div>
            </div>

            <div className="field">
                Süre
                <div className="chip-group">
                    {unit.durationOptions.map((option) => (
                        <button
                            key={option}
                            type="button"
                            className={`chip ${option === duration ? 'selected' : ''}`}
                            onClick={() => setDuration(option)}
                        >
                            {option} dk
                        </button>
                    ))}
                </div>
            </div>

            <div className="field">
                Başlangıç saati
                {slots.length === 0
                    ? <span className="muted">Bu gün için uygun saat kalmadı.</span>
                    : (
                        <div className="chip-group">
                            {slots.map((slot) => (
                                <button
                                    key={slot.value}
                                    type="button"
                                    className={`chip ${slot.value === selectedTime ? 'selected' : ''}`}
                                    disabled={slot.disabled}
                                    onClick={() => setTime(slot.value)}
                                >
                                    {slot.value}
                                </button>
                            ))}
                        </div>
                    )}
            </div>

            <div className="summary-box">
                <span>Tahmini enerji: <strong>{formatNumber(energy)} kWh</strong></span>
                <span>Tahmini ücret: <strong>{formatMoney(cost)}</strong></span>
                <span className="muted">Kesin ücret, şarjı bitirdiğiniz andaki süreye göre hesaplanır.</span>
            </div>

            <div>
                <button type="button" className="btn" onClick={handleSubmit} disabled={saving || !selectedTime}>
                    {saving ? 'Gönderiliyor…' : 'Rezervasyon talebi gönder'}
                </button>
            </div>
        </div>
    )
}

function StationDetailPage() {
    const { id } = useParams()
    const [station, setStation] = useState(null)
    const [error, setError] = useState('')
    const [openUnitId, setOpenUnitId] = useState(null)
    const [success, setSuccess] = useState('')

    const loadStation = useCallback(() => {
        api.get(`/stations/${id}`)
            .then((res) => setStation(res.data))
            .catch((err) => setError(errorMessage(err, 'İstasyon bulunamadı.')))
    }, [id])

    useEffect(() => {
        loadStation()
    }, [loadStation])

    const handleCreated = () => {
        setOpenUnitId(null)
        setSuccess('Rezervasyon talebiniz işletmeciye gönderildi. Durumunu Rezervasyonlarım sayfasından takip edebilirsiniz.')
        loadStation()
    }

    if (error) {
        return (
            <div>
                <Link to="/panel/istasyonlar" className="back-to">← İstasyonlara dön</Link>
                <div className="alert alert-danger">{error}</div>
            </div>
        )
    }
    if (!station) {
        return <p className="empty">Yükleniyor…</p>
    }

    return (
        <div>
            <Link to="/panel/istasyonlar" className="back-to">← İstasyonlara dön</Link>
            <h1 className="page-title">{station.name}</h1>
            <p className="page-subtitle">
                {station.address} · {station.district} / {station.city}
                {station.latitude && station.longitude && (
                    <>
                        {' · '}
                        <a
                            href={`https://www.google.com/maps?q=${station.latitude},${station.longitude}`}
                            target="_blank"
                            rel="noreferrer"
                        >
                            Haritada aç
                        </a>
                    </>
                )}
            </p>

            {!station.hasOperator && (
                <div className="alert alert-danger">
                    Bu istasyonun henüz bir işletmecisi yok, bu yüzden rezervasyon yapılamıyor.
                </div>
            )}
            {success && (
                <div className="alert alert-success">
                    {success} <Link to="/panel/rezervasyonlarim">Rezervasyonlarım →</Link>
                </div>
            )}

            <h2 className="page-title" style={{ fontSize: 18, marginTop: 8 }}>Şarj üniteleri</h2>
            {station.units.length === 0 && <p className="empty">Bu istasyonda kayıtlı ünite yok.</p>}

            {station.units.map((unit) => (
                <div key={unit.id} className="panel-card">
                    <div className="unit-row">
                        <div className="unit-info">
                            <h3>{unit.connectorType}</h3>
                            <span className="muted">
                                {unit.chargingType} · {unit.powerKw ? `${formatNumber(unit.powerKw, 1)} kW` : 'Güç bilgisi yok'}
                                {' · '}
                                {unit.pricePerKwh ? `${formatMoney(unit.pricePerKwh)} / kWh` : 'Fiyat girilmemiş'}
                            </span>
                        </div>

                        <div className="reservation-actions">
                            <span className={`badge ${unit.status === 'AVAILABLE' ? 'badge-green' : 'badge-red'}`}>
                                {UNIT_STATUS_LABELS[unit.status]}
                            </span>
                            {unit.reservable ? (
                                <button
                                    type="button"
                                    className={`btn btn-small ${openUnitId === unit.id ? 'btn-outline' : ''}`}
                                    onClick={() => {
                                        setSuccess('')
                                        setOpenUnitId(openUnitId === unit.id ? null : unit.id)
                                    }}
                                >
                                    {openUnitId === unit.id ? 'Kapat' : 'Rezervasyon yap'}
                                </button>
                            ) : (
                                <span className="muted">Rezervasyona kapalı</span>
                            )}
                        </div>
                    </div>

                    {openUnitId === unit.id && <ReservationForm unit={unit} onCreated={handleCreated} />}
                </div>
            ))}

            <StationReviews stationId={station.id} />
        </div>
    )
}

export default StationDetailPage
