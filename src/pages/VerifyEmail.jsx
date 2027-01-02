import { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { api } from '../api/client';
import styles from './Login.module.css';

// A button, not an automatic call: mail scanners that open links would otherwise use up the token.
export default function VerifyEmail() {
    const [params] = useSearchParams();
    const [state, setState] = useState({ done: false, error: '' });

    const confirm = async () => {
        try {
            await api('/auth/verify-email', { method: 'POST', body: { token: params.get('token') } });
            setState({ done: true, error: '' });
        } catch (error) {
            setState({ done: false, error: error.message });
        }
    };

    return (
        <div className={styles.loginContainer}>
            <h2>Confirm your email</h2>
            {state.error && (
                <>
                    <p className={styles.error}>{state.error}</p>
                    <p>Already registered? <Link to="/forgot-password">Reset your password</Link> to get a new link. It also confirms your email.</p>
                </>
            )}
            {state.done ? (
                <p>Email confirmed. <Link to="/login">Sign in</Link></p>
            ) : (
                <button type="button" className={styles.submitBtn} onClick={confirm}>Confirm Email</button>
            )}
        </div>
    );
}
