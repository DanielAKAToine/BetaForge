import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { toast } from 'react-toastify';
import { api } from '../api/client';
import { useAuth } from '../auth/context';

// The server ends the session one hour after login. This notices and tells the user.
export default function SessionTimeout() {
    const navigate = useNavigate();
    const { user, setUser } = useAuth();
    const loggedIn = Boolean(user);

    useEffect(() => {
        if (!loggedIn) return;

        const expire = () => {
            setUser(null);
            toast.warning("Sua sessão expirou após 1 hora. Por favor, faça login novamente.", { toastId: 'expired' });
            navigate('/login');
        };
        window.addEventListener('api:unauthorized', expire);
        const interval = setInterval(() => api('/auth/me').catch(() => {}), 60 * 1000);

        return () => {
            window.removeEventListener('api:unauthorized', expire);
            clearInterval(interval);
        };
    }, [loggedIn, navigate, setUser]);

    return null;
}
