import { useEffect, useState } from 'react'
import api from '../../services/api'
import { UNIT_STATUS_LABELS, errorMessage, formatNumber } from '../../utils/format'
import '../Panel.css'

function UnitEditorRow({ unit, onSaved }) {
    const [price, setPrice] = useState(unit.pricePerKwh ?? '')
    const [status, setStatus] = useState(unit.status)
    const [saving, setSaving] = useState(false)
    const [error, setError] = useState('')
    const [saved, setSaved] = useState(false)

    const handleSave = async () => {
        const value = Number(String(price).replace(',', '.'))
        if (!value || value <= 0) {
            setError('Geçerli bir fiyat girin.')
            return
        }
        setSaving(true)
        setError('')
        setSaved(false)
        try {
            const res = await api.put(`/operator/units/${unit.id}`, { pricePerKwh: value, status })
            setPrice(res.data.pricePerKwh)
            setSaved(true)
            onSaved(res.data)
        } catch (err) {
            setError(errorMessage(err, 'Kaydedilemedi.'))
        } finally {
            setSaving(false)
        }
    }

    return (
        <tr>
            <td>
                {unit.connectorType}
                <div className="muted">{unit.chargingType}</div>
            </td>
            <td>{unit.powerKw ? `${formatNumber(unit.powerKw, 1)} kW` : '-'}</td>
            <td>
                <input
                    className="inline-input"
                    type="number"
                    min="0.01"
                    max="100"
                    step="0.01"
                    placeholder="0,00"
                    value={price}
                    onChange={(e) => {
                        setPrice(e.target.value)
                        setSaved(false)
                    }}
                /> ₺
            </td>
            <td>
                <select
                    className="inline-select"
                    value={status}
                    onChange={(e) => {
                        setStatus(e.target.value)
                        setSaved(false)
                    }}
                >
                    {Object.entries(UNIT_STATUS_LABELS).map(([key, label]) => (
                        <option key={key} value={key}>{label}</option>
                    ))}
                </select>
            </td>
            <td>
                {unit.reservable
                    ? <span className="badge badge-green">Açık</span>
                    : <span className="badge badge-gray">Kapalı</span>}
            </td>
            <td>
                <div className="reservation-actions">
                    <button type="button" className="btn btn-small" disabled={saving} onClick={handleSave}>
                        {saving ? 'Kaydediliyor…' : 'Kaydet'}
                    </button>
                    {saved && <span className="muted">Kaydedildi</span>}
                    {error && <span className="muted" style={{ color: '#b91c1c' }}>{error}</span>}
                </div>
            </td>
        </tr>
    )
}

function OperatorStationsPage() {
    const [stations, setStations] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        api.get('/operator/stations')
            .then((res) => setStations(res.data))
            .catch((err) => setError(errorMessage(err, 'İstasyonlar yüklenemedi.')))
            .finally(() => setLoading(false))
    }, [])

    const handleUnitSaved = (stationId, updatedUnit) => {
        setStations((prev) => prev.map((s) => (
            s.id !== stationId
                ? s
                : { ...s, units: s.units.map((u) => (u.id === updatedUnit.id ? updatedUnit : u)) }
        )))
    }

    return (
        <div>
            <h1 className="page-title">İstasyonlarım</h1>
            <p className="page-subtitle">
                Bir ünitenin rezervasyona açılması için kWh fiyatı girilmeli ve durumu "Kullanılabilir" olmalıdır.
            </p>

            {error && <div className="alert alert-danger">{error}</div>}
            {loading && <p className="empty">Yükleniyor…</p>}
            {!loading && stations.length === 0 && !error && (
                <p className="empty">Size atanmış bir istasyon yok. Sistem yöneticisiyle iletişime geçin.</p>
            )}

            {stations.map((station) => (
                <div key={station.id} className="panel-card">
                    <h3>{station.name}</h3>
                    <p className="muted" style={{ marginTop: 0 }}>
                        {station.address} · {station.district} / {station.city}
                    </p>

                    {station.units.length === 0
                        ? <p className="muted">Bu istasyonda ünite yok.</p>
                        : (
                            <div className="table-wrapper">
                                <table className="data-table">
                                    <thead>
                                        <tr>
                                            <th>Soket</th>
                                            <th>Güç</th>
                                            <th>kWh fiyatı</th>
                                            <th>Durum</th>
                                            <th>Rezervasyon</th>
                                            <th></th>
                                        </tr>
                                    </thead>
                                    <tbody>
                                        {station.units.map((unit) => (
                                            <UnitEditorRow
                                                key={unit.id}
                                                unit={unit}
                                                onSaved={(updated) => handleUnitSaved(station.id, updated)}
                                            />
                                        ))}
                                    </tbody>
                                </table>
                            </div>
                        )}
                </div>
            ))}
        </div>
    )
}

export default OperatorStationsPage
