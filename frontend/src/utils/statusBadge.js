const STATUS_BADGES = {
    PENDING: 'badge-yellow',
    APPROVED: 'badge-blue',
    IN_PROGRESS: 'badge-green',
    COMPLETED: 'badge-green',
    REJECTED: 'badge-red',
    CANCELLED: 'badge-gray',
    NO_SHOW: 'badge-red',
    EXPIRED: 'badge-gray',
}

export const ACTIVE_STATUSES = ['PENDING', 'APPROVED', 'IN_PROGRESS']

export function statusBadgeClass(status) {
    return STATUS_BADGES[status] ?? 'badge-gray'
}
