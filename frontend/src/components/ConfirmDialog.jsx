import { useEffect } from 'react'
import './ConfirmDialog.css'

function ConfirmDialog({ open, title, message, confirmText, cancelText, danger, onConfirm, onCancel }) {
    useEffect(() => {
        if (!open) return undefined
        const onKey = (e) => {
            if (e.key === 'Escape') onCancel()
        }
        document.addEventListener('keydown', onKey)
        return () => document.removeEventListener('keydown', onKey)
    }, [open, onCancel])

    if (!open) return null

    return (
        <div className="confirm-overlay" onClick={(e) => e.target === e.currentTarget && onCancel()}>
            <div className="confirm-box" role="dialog" aria-modal="true" aria-labelledby="confirm-title">
                <h3 id="confirm-title">{title || 'Emin misiniz?'}</h3>
                <p>{message}</p>
                <div className="confirm-actions">
                    <button type="button" className="btn btn-outline" onClick={onCancel}>
                        {cancelText || 'Vazgeç'}
                    </button>
                    <button
                        type="button"
                        className={`btn ${danger ? 'btn-danger' : ''}`}
                        onClick={onConfirm}
                        autoFocus
                    >
                        {confirmText || 'Onayla'}
                    </button>
                </div>
            </div>
        </div>
    )
}

export default ConfirmDialog
