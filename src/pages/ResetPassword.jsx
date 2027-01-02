import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { toast } from 'react-toastify';
import { api } from '../api/client';
import styles from './Login.module.css';

export default function ResetPassword() {
    const [params] = useSearchParams();
    const navigate = useNavigate();
    const [password, setPassword] = useState('');
    const [confirmation, setConfirmation] = useState('');
    const [error, setError] = useState('');

    const handleSubmit = async (e) => {
        e.preventDefault();
        if (password !== confirmation) {
            setError('Passwords do not match.');
            return;
        }
        try {
            await api('/auth/reset-password', { method: 'POST', body: { token: params.get('token'), password } });
            toast.success('Password updated. Please sign in.');
            navigate('/login');
        } catch (err) {
            setError(err.message);
        }
    };

    return (
        <div className={styles.loginContainer}>
            <h2>Choose a new password</h2>
            {error && <p className={styles.error}>{error}</p>}
            <form onSubmit={handleSubmit}>
                <div className={styles.formGroup}>
                    <label>New password:</label>
                    <input type="password" value={password} onChange={(e) => setPassword(e.target.value)}
                        placeholder="Minimum 8 characters, 1 uppercase, 1 number" required />
                </div>
                <div className={styles.formGroup}>
                    <label>Confirm password:</label>
                    <input type="password" value={confirmation} onChange={(e) => setConfirmation(e.target.value)} required />
                </div>
                <button type="submit" className={styles.submitBtn}>Save Password</button>
            </form>
        </div>
    );
}
