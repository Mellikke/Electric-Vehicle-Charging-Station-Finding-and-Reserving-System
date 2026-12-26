import { useEffect } from 'react'
import api from '../services/api'
import { ReviewForm } from './ReviewForm'
import './ConfirmDialog.css'

function ReviewPromptDialog({ reservation, onClose, onSaved }) {
    useEffect(() => {
        if (!reservation) return undefined
        const onKey = (e) => {
            if (e.key === 'Escape') onClose()
        }
        document.addEventListener('keydown', onKey)
        return () => document.removeEventListener('keydown', onKey)
    }, [reservation, onClose])

    if (!reservation) return null

    const handleSubmit = async (body) => {
        await api.post(`/stations/${reservation.stationId}/reviews`, body)
        onSaved()
    }

    return (
        <div className="confirm-overlay" onClick={(e) => e.target === e.currentTarget && onClose()}>
            <div className="confirm-box review-prompt" role="dialog" aria-modal="true" aria-labelledby="review-prompt-title">
                <h3 id="review-prompt-title">Şarjınız tamamlandı</h3>
                <p>
                    <strong>{reservation.stationName}</strong> istasyonunu değerlendirmek ister misiniz?
                    İsterseniz daha sonra Rezervasyonlarım &gt; Geçmiş sekmesinden de yapabilirsiniz.
                </p>
                <ReviewForm onSubmit={handleSubmit} onCancel={onClose} cancelText="Daha sonra" />
            </div>
        </div>
    )
}

export default ReviewPromptDialog
