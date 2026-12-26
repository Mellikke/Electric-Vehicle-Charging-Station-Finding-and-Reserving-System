import { useCallback, useEffect, useState } from 'react'
import { useLocation } from 'react-router-dom'
import api from '../services/api'
import { errorMessage, formatDateTime, formatNumber } from '../utils/format'
import '../pages/Panel.css'
import { useConfirm } from './useConfirm'
import { ReviewForm, Stars } from './ReviewForm'

function StationReviews({ stationId }) {
    const [data, setData] = useState(null)
    const [error, setError] = useState('')
    const [editing, setEditing] = useState(false)
    const { confirm, dialog } = useConfirm()
    const location = useLocation()

    const load = useCallback(() => {
        api.get(`/stations/${stationId}/reviews`)
            .then((res) => setData(res.data))
            .catch((err) => setError(errorMessage(err, 'Değerlendirmeler yüklenemedi.')))
    }, [stationId])

    useEffect(() => {
        load()
    }, [load])

    useEffect(() => {
        if (data && location.hash === '#degerlendirme') {
            document.getElementById('degerlendirme')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
        }
    }, [data, location.hash])

    const handleCreate = async (body) => {
        await api.post(`/stations/${stationId}/reviews`, body)
        load()
    }

    const handleUpdate = async (body) => {
        await api.put(`/reviews/${data.myReview.id}`, body)
        setEditing(false)
        load()
    }

    const handleDelete = async () => {
        const ok = await confirm({
            title: 'Değerlendirmeyi sil',
            message: 'Bu istasyon için yazdığınız puan ve yorum silinecek. Bu işlem geri alınamaz.',
            confirmText: 'Sil',
            danger: true,
        })
        if (!ok) return
        try {
            await api.delete(`/reviews/${data.myReview.id}`)
            load()
        } catch (err) {
            setError(errorMessage(err, 'Değerlendirme silinemedi.'))
        }
    }

    if (error) return <div className="alert alert-danger">{error}</div>
    if (!data) return <p className="empty">Değerlendirmeler yükleniyor…</p>

    return (
        <section className="reviews" id="degerlendirme">
            <h2 className="page-title" style={{ fontSize: 18, marginTop: 24 }}>Değerlendirmeler</h2>

            <div className="panel-card review-summary">
                {data.reviewCount > 0 ? (
                    <>
                        <span className="stat-value">{formatNumber(data.averageRating, 1)}</span>
                        <Stars value={data.averageRating} />
                        <span className="muted">{data.reviewCount} değerlendirme</span>
                    </>
                ) : (
                    <span className="muted">Bu istasyon henüz değerlendirilmemiş.</span>
                )}
            </div>

            {data.canReview && (
                <div className="panel-card">
                    <h3>Bu istasyonu değerlendirin</h3>
                    <ReviewForm onSubmit={handleCreate} />
                </div>
            )}

            {!data.canReview && !data.myReview && (
                <p className="muted">
                    {data.ownStation
                        ? 'Bu istasyonun işletmecisi sizsiniz, kendi istasyonunuzu değerlendiremezsiniz.'
                        : 'Sadece şarjını tamamladığınız istasyonları değerlendirebilirsiniz.'}
                </p>
            )}

            {data.reviews.map((review) => (
                <div key={review.id} className="panel-card review-card">
                    {review.mine && editing ? (
                        <ReviewForm initial={review} onSubmit={handleUpdate} onCancel={() => setEditing(false)} />
                    ) : (
                        <>
                            <div className="unit-row">
                                <div className="unit-info">
                                    <h3>
                                        {review.userName}
                                        {review.mine && <span className="badge badge-blue" style={{ marginLeft: 8 }}>Sizin</span>}
                                    </h3>
                                    <span className="muted">{formatDateTime(review.createdAt)}</span>
                                </div>
                                <Stars value={review.rating} />
                            </div>
                            {review.comment && <p className="review-comment">{review.comment}</p>}
                            {review.mine && (
                                <div className="reservation-actions">
                                    <button type="button" className="btn btn-small btn-outline" onClick={() => setEditing(true)}>
                                        Düzenle
                                    </button>
                                    <button type="button" className="btn btn-small btn-danger" onClick={handleDelete}>
                                        Sil
                                    </button>
                                </div>
                            )}
                        </>
                    )}
                </div>
            ))}
            {dialog}
        </section>
    )
}

export default StationReviews
