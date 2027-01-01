import { useState } from "react";
import styles from "./Login.module.css";
import { useAuth } from "../auth/context";
import { useNavigate } from "react-router-dom";
import { toast } from "react-toastify";



export default function Login() {
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [error, setError] = useState("");
    const [loading, setLoading] = useState(false);

    const navigate = useNavigate();
    const { login } = useAuth();

    const handleSubmit = async (e) => {
        e.preventDefault();
        setError("");
        setLoading(true);

        if (!email || !password) {
            setError("Please fill in all fields.");
            setLoading(false);
            return;
        }
        setLoading(true);

        try {
            await login(email, password);

            toast.success("Login successful! Welcome to BetaForge!");
            navigate("/");
        }
        catch (err) {
            setError(err.message);
            if (err.status === 403) toast.warn(err.message);
        }

        finally {
            setLoading(false);

        }
    }



    return (
        <div className={styles.loginContainer}>
            <h2>Login to BetaForge</h2>
            {error && <p className={styles.error}>{error}</p>}
            {error.includes('verify your email') && (
                <p>Link expired or missing? Use "Forgot Password?" below: it also confirms your email.</p>
            )}

            <form onSubmit={handleSubmit}>
                <div className={styles.formGroup}>
                    <label>Email:</label>
                    <input
                        type="email"
                        value={email}
                        onChange={(e) => setEmail(e.target.value)}
                        placeholder="Enter your email"
                    />
                </div>
                <div className={styles.formGroup}>
                    <label>Password:</label>
                    <input
                        type="password"
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="Enter your password"
                        disabled={loading}
                    />
                </div>
                <div className={styles.forgotPasswordContainer}>
                    <button
                        type="button"
                        onClick={() => navigate('/forgot-password')}
                        className={styles.forgotBtn}> Forgot Password?</button>
                </div>
                <button type="submit" className={styles.submitBtn} disabled={loading}>
                    {loading ? "Signing In..." : "Sign In"}
                </button>
            </form>
        </div>
    )
}