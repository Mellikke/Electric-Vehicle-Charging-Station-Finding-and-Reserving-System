import { useState } from 'react'
import { errorMessage } from '../utils/format'
import '../pages/Panel.css'

export function Stars({ value, onChange }) {
    return (
        <span className={`stars ${onChange ? 'stars-input' : ''}`}>
            {[1, 2, 3, 4, 5].map((n) =>
                onChange ? (
                    <button
                        key={n}
                        type="button"
                        className={n <= value ? 'star filled' : 'star'}
                        onClick={() => onChange(n)}
                        aria-label={`${n} puan`}
                    >
                        ★
                    </button>
                ) : (
                    <span key={n} className={n <= Math.round(value) ? 'star filled' : 'star'}>★</span>
                ),
            )}
        </span>
    )
}

export function ReviewForm({ initial, onSubmit, onCancel, cancelText = 'Vazgeç' }) {
    const [rating, setRating] = useState(initial?.rating ?? 0)
    const [comment, setComment] = useState(initial?.comment ?? '')
    const [error, setError] = useState('')
    const [saving, setSaving] = useState(false)

    const handleSubmit = async (e) => {
        e.preventDefault()
        if (rating < 1) {
            setError('Lütfen 1 ile 5 arasında bir puan seçin.')
            return
        }
        setSaving(true)
        setError('')
        try {
            await onSubmit({ rating, comment })
        } catch (err) {
            setError(errorMessage(err, 'Değerlendirme kaydedilemedi.'))
            setSaving(false)
        }
    }

    return (
        <form className="review-form" onSubmit={handleSubmit}>
            {error && <div className="alert alert-danger">{error}</div>}
            <div className="field">
                Puanınız
                <Stars value={rating} onChange={setRating} />
            </div>
            <label className="field">
                Yorumunuz (isteğe bağlı)
                <textarea
                    value={comment}
                    maxLength={255}
                    rows={3}
                    placeholder="İstasyonla ilgili deneyiminizi paylaşın"
                    onChange={(e) => setComment(e.target.value)}
                />
                <span className="muted">{comment.length}/255</span>
            </label>
            <div className="reservation-actions">
                <button type="submit" className="btn btn-small" disabled={saving}>
                    {saving ? 'Kaydediliyor…' : 'Kaydet'}
                </button>
                {onCancel && (
                    <button type="button" className="btn btn-small btn-outline" onClick={onCancel} disabled={saving}>
                        {cancelText}
                    </button>
                )}
            </div>
        </form>
    )
}
