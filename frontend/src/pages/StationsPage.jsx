import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import api from '../services/api'
import { errorMessage, formatNumber } from '../utils/format'
import './Panel.css'

function StationsPage() {
    const [cities, setCities] = useState([])
    const [connectorTypes, setConnectorTypes] = useState([])
    const [filters, setFilters] = useState({
        city: '',
        district: '',
        q: '',
        connectorTypeId: '',
        onlyReservable: false,
    })
    const [stations, setStations] = useState([])
    const [loading, setLoading] = useState(false)
    const [error, setError] = useState('')

    useEffect(() => {
        api.get('/stations/cities').then((res) => setCities(res.data)).catch(() => setCities([]))
        api.get('/stations/connector-types').then((res) => setConnectorTypes(res.data)).catch(() => setConnectorTypes([]))
    }, [])

    useEffect(() => {
        if (!filters.city) {
            return
        }
        const timer = setTimeout(() => {
            setLoading(true)
            setError('')
            const params = { city: filters.city }
            if (filters.district) params.district = filters.district
            if (filters.q.trim()) params.q = filters.q.trim()
            if (filters.connectorTypeId) params.connectorTypeId = filters.connectorTypeId
            if (filters.onlyReservable) params.onlyReservable = true

            api.get('/stations', { params })
                .then((res) => setStations(res.data))
                .catch((err) => setError(errorMessage(err, 'İstasyonlar yüklenemedi.')))
                .finally(() => setLoading(false))
        }, 300)
        return () => clearTimeout(timer)
    }, [filters])

    const districts = useMemo(
        () => cities.find((c) => c.city === filters.city)?.districts ?? [],
        [cities, filters.city],
    )

    const updateFilter = (name, value) => {
        setFilters((prev) => ({
            ...prev,
            [name]: value,
            ...(name === 'city' ? { district: '' } : {}),
        }))
    }

    return (
        <div>
            <h1 className="page-title">Şarj istasyonları</h1>
            <p className="page-subtitle">Şehir seçerek istasyonları listeleyin, rezervasyon için bir istasyona tıklayın.</p>

            <div className="panel-card">
                <div className="filters">
                    <label className="field">
                        Şehir
                        <select value={filters.city} onChange={(e) => updateFilter('city', e.target.value)}>
                            <option value="">Şehir seçin</option>
                            {cities.map((c) => (
                                <option key={c.city} value={c.city}>{c.city}</option>
                            ))}
                        </select>
                    </label>

                    <label className="field">
                        İlçe
                        <select
                            value={filters.district}
                            onChange={(e) => updateFilter('district', e.target.value)}
                            disabled={!filters.city}
                        >
                            <option value="">Tüm ilçeler</option>
                            {districts.map((d) => (
                                <option key={d} value={d}>{d}</option>
                            ))}
                        </select>
                    </label>

                    <label className="field">
                        İstasyon adı
                        <input
                            type="text"
                            placeholder="Ara…"
                            value={filters.q}
                            onChange={(e) => updateFilter('q', e.target.value)}
                        />
                    </label>

                    <label className="field">
                        Soket tipi
                        <select
                            value={filters.connectorTypeId}
                            onChange={(e) => updateFilter('connectorTypeId', e.target.value)}
                        >
                            <option value="">Tümü</option>
                            {connectorTypes.map((t) => (
                                <option key={t.id} value={t.id}>{t.title} ({t.chargingType})</option>
                            ))}
                        </select>
                    </label>

                    <label className="field checkbox-field">
                        <input
                            type="checkbox"
                            checked={filters.onlyReservable}
                            onChange={(e) => updateFilter('onlyReservable', e.target.checked)}
                        />
                        Sadece rezervasyon yapılabilenler
                    </label>
                </div>
            </div>

            {error && <div className="alert alert-danger">{error}</div>}

            {!filters.city && <p className="empty">Listelemek için bir şehir seçin.</p>}
            {filters.city && loading && <p className="empty">Yükleniyor…</p>}
            {filters.city && !loading && stations.length === 0 && !error && (
                <p className="empty">Bu filtrelere uygun istasyon bulunamadı.</p>
            )}

            {filters.city && !loading && stations.length > 0 && (
                <>
                    <p className="muted">{stations.length} istasyon bulundu</p>
                    <div className="station-grid">
                        {stations.map((s) => (
                            <Link key={s.id} to={`/panel/istasyonlar/${s.id}`} className="station-card">
                                <div className="unit-row">
                                    <h3>{s.name}</h3>
                                    {s.reservable
                                        ? <span className="badge badge-green">Rezervasyon açık</span>
                                        : <span className="badge badge-gray">Rezervasyon kapalı</span>}
                                </div>
                                <span className="muted">{s.address}</span>
                                <span className="muted">{s.district} / {s.city}</span>
                                <div className="tag-list">
                                    {s.connectorTypes.map((t) => (
                                        <span key={t} className="tag">{t}</span>
                                    ))}
                                </div>
                                <span className="muted">
                                    {s.unitCount} ünite
                                    {s.maxPowerKw ? ` · en fazla ${formatNumber(s.maxPowerKw, 1)} kW` : ''}
                                </span>
                            </Link>
                        ))}
                    </div>
                </>
            )}
        </div>
    )
}

export default StationsPage
