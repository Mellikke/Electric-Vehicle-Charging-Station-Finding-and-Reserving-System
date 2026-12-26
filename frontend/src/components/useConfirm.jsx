import { useCallback, useState } from 'react'
import ConfirmDialog from './ConfirmDialog'

export function useConfirm() {
    const [request, setRequest] = useState(null)

    const confirm = useCallback((options) => new Promise((resolve) => {
        setRequest({ ...options, resolve })
    }), [])

    const close = useCallback((result) => {
        setRequest((current) => {
            current?.resolve(result)
            return null
        })
    }, [])

    const onConfirm = useCallback(() => close(true), [close])
    const onCancel = useCallback(() => close(false), [close])

    const dialog = (
        <ConfirmDialog
            open={request !== null}
            title={request?.title}
            message={request?.message}
            confirmText={request?.confirmText}
            cancelText={request?.cancelText}
            danger={request?.danger}
            onConfirm={onConfirm}
            onCancel={onCancel}
        />
    )

    return { confirm, dialog }
}
