import { useEffect, useState } from 'react'
import api from '../services/api'
import { errorMessage, formatDateTime, formatMoney, formatNumber, formatTime } from '../utils/format'
import './Panel.css'

function ChargingHistoryPage() {
    const [logs, setLogs] = useState([])
    const [loading, setLoading] = useState(true)
    const [error, setError] = useState('')

    useEffect(() => {
        api.get('/charging-logs/my')
            .then((res) => setLogs(res.data))
            .catch((err) => setError(errorMessage(err, 'Şarj geçmişi yüklenemedi.')))
            .finally(() => setLoading(false))
    }, [])

    const totalEnergy = logs.reduce((sum, log) => sum + Number(log.energyKwh ?? 0), 0)
    const totalCost = logs.reduce((sum, log) => sum + Number(log.totalCost ?? 0), 0)

    return (
        <div>
            <h1 className="page-title">Şarj geçmişim</h1>
            <p className="page-subtitle">Tamamlanan şarj işlemleriniz ve ödediğiniz ücretler.</p>

            <div className="stats">
                <div className="stat">
                    <div className="muted">Şarj sayısı</div>
                    <div className="stat-value">{logs.length}</div>
                </div>
                <div className="stat">
                    <div className="muted">Toplam enerji</div>
                    <div className="stat-value">{formatNumber(totalEnergy)} kWh</div>
                </div>
                <div className="stat">
                    <div className="muted">Toplam harcama</div>
                    <div className="stat-value">{formatMoney(totalCost)}</div>
                </div>
            </div>

            {error && <div className="alert alert-danger">{error}</div>}
            {loading && <p className="empty">Yükleniyor…</p>}
            {!loading && logs.length === 0 && !error && <p className="empty">Henüz tamamlanmış bir şarjınız yok.</p>}

            {logs.length > 0 && (
                <div className="table-wrapper">
                    <table className="data-table">
                        <thead>
                            <tr>
                                <th>İstasyon</th>
                                <th>Soket</th>
                                <th>Başlangıç</th>
                                <th>Bitiş</th>
                                <th>Enerji</th>
                                <th>Birim fiyat</th>
                                <th>Tutar</th>
                            </tr>
                        </thead>
                        <tbody>
                            {logs.map((log) => (
                                <tr key={log.id}>
                                    <td>
                                        {log.stationName}
                                        <div className="muted">{log.district} / {log.city}</div>
                                    </td>
                                    <td>
                                        {log.connectorType}
                                        <div className="muted">{formatNumber(log.powerKw, 1)} kW</div>
                                    </td>
                                    <td>{formatDateTime(log.startTime)}</td>
                                    <td>{formatTime(log.endTime)}</td>
                                    <td>{formatNumber(log.energyKwh)} kWh</td>
                                    <td>{formatMoney(log.unitPrice)}</td>
                                    <td><strong>{formatMoney(log.totalCost)}</strong></td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            )}
        </div>
    )
}

export default ChargingHistoryPage
