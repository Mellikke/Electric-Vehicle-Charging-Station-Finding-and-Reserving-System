import { useEffect, useState } from 'react'
import api from '../services/api'
import { AuthContext } from './authContextValue'

export function AuthProvider({ children }) {
    const [user, setUser] = useState(null)
    const [loading, setLoading] = useState(true)

    useEffect(() => {
        api.get('/auth/me')
            .then((response) => setUser(response.data))
            .catch(() => setUser(null))
            .finally(() => setLoading(false))
    }, [])

    const login = async (email, password) => {
        const response = await api.post('/auth/login', { email, password })
        setUser(response.data)
        return response.data
    }

    const register = async (form) => {
        await api.post('/auth/register', form)
        return login(form.email, form.password)
    }

    const logout = async () => {
        try {
            await api.post('/auth/logout')
        } finally {
            setUser(null)
        }
    }

    const refreshUser = async () => {
        const response = await api.get('/auth/me')
        setUser(response.data)
        return response.data
    }

    return (
        <AuthContext.Provider value={{ user, loading, login, register, logout, refreshUser }}>
            {children}
        </AuthContext.Provider>
    )
}
