import { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { toast } from 'react-toastify';
import { api } from '../api/client';
import { useAuth } from '../auth/context';
import { sessionChanged } from '../auth/sessionChange';

// The server ends the session one hour after login. This notices and tells the user.
export default function SessionTimeout() {
    const navigate = useNavigate();
    const { user, setUser } = useAuth();
    const userId = user?.id;

    useEffect(() => {
        if (!userId) return;

        const expire = () => {
            setUser(null);
            toast.warning("A sua sessão terminou. Por favor, faça login novamente.", { toastId: 'expired' });
            navigate('/login');
        };
        window.addEventListener('api:unauthorized', expire);
        // Another tab may have logged out or switched account: reload so no page keeps the old data.
        const check = () => api('/auth/me')
            .then(fresh => { if (sessionChanged({ id: userId }, fresh)) window.location.reload(); })
            .catch(() => {});
        const interval = setInterval(check, 60 * 1000);
        window.addEventListener('focus', check);

        return () => {
            window.removeEventListener('api:unauthorized', expire);
            clearInterval(interval);
            window.removeEventListener('focus', check);
        };
    }, [userId, navigate, setUser]);

    return null;
}
