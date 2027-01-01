import { useCallback, useEffect, useState } from 'react';
import { api } from '../api/client';
import { AuthContext } from './context';

export function AuthProvider({ children }) {
    const [user, setUser] = useState(null);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        api('/auth/me')
            .then(setUser)
            .catch(() => setUser(null))
            .finally(() => setLoading(false));
    }, []);

    const login = useCallback(async (email, password) => {
        const logged = await api('/auth/login', { method: 'POST', body: { email, password } });
        setUser(logged);
        return logged;
    }, []);

    const logout = useCallback(async () => {
        await api('/auth/logout', { method: 'POST' });
        setUser(null);
    }, []);

    return (
        <AuthContext.Provider value={{ user, setUser, loading, login, logout }}>
            {children}
        </AuthContext.Provider>
    );
}
