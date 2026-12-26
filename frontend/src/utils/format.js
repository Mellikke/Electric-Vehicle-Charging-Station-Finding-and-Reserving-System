export const STATUS_LABELS = {
    PENDING: 'Onay bekliyor',
    APPROVED: 'Onaylandı',
    REJECTED: 'Reddedildi',
    CANCELLED: 'İptal edildi',
    IN_PROGRESS: 'Şarj ediliyor',
    COMPLETED: 'Tamamlandı',
    NO_SHOW: 'Gelinmedi',
    EXPIRED: 'Süresi doldu',
}

export const UNIT_STATUS_LABELS = {
    AVAILABLE: 'Kullanılabilir',
    OUT_OF_SERVICE: 'Hizmet dışı',
}

export function formatDateTime(value) {
    if (!value) return '-'
    return new Date(value).toLocaleString('tr-TR', {
        day: '2-digit',
        month: '2-digit',
        year: 'numeric',
        hour: '2-digit',
        minute: '2-digit',
    })
}

export function formatTime(value) {
    if (!value) return '-'
    return new Date(value).toLocaleTimeString('tr-TR', { hour: '2-digit', minute: '2-digit' })
}

export function formatDay(value) {
    return new Date(value).toLocaleDateString('tr-TR', { weekday: 'short', day: 'numeric', month: 'short' })
}

export function formatMoney(value) {
    if (value === null || value === undefined) return '-'
    return Number(value).toLocaleString('tr-TR', { style: 'currency', currency: 'TRY' })
}

export function formatNumber(value, digits = 2) {
    if (value === null || value === undefined) return '-'
    return Number(value).toLocaleString('tr-TR', { maximumFractionDigits: digits })
}

export function toDateValue(date) {
    const y = date.getFullYear()
    const m = String(date.getMonth() + 1).padStart(2, '0')
    const d = String(date.getDate()).padStart(2, '0')
    return `${y}-${m}-${d}`
}

export function errorMessage(err, fallback = 'Bir hata oluştu. Lütfen tekrar deneyin.') {
    if (err.response?.data?.message) return err.response.data.message
    if (err.response?.status === 401) return 'Oturumunuz sona erdi. Lütfen tekrar giriş yapın.'
    if (err.response?.status === 403) return 'Bu işlem için yetkiniz yok.'
    if (!err.response) return 'Sunucuya ulaşılamadı.'
    return fallback
}
