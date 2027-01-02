import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import styles from './Navbar.module.css';
import { toast } from 'react-toastify';
import { useAuth } from '../auth/context';

export default function Navbar() {
    const { user, logout } = useAuth();
    const navigate = useNavigate();
    const [open, setOpen] = useState(false);

    const handleLogout = async (e) => {
        e.preventDefault();
        try {
            await logout();
            toast.success("Logged out Successfully!");
            navigate('/');
        }
        catch (error) {
            console.error("Error", error);

        }
    };

    return (
        <nav className={styles.navbar}>
            <div className={styles.logo}>
                <Link to="/" className={styles.logo}>BetaForge</Link>
            </div>
            <button type="button" className={styles.menuButton} aria-label="Menu" aria-expanded={open}
                    onClick={() => setOpen(!open)}>
                {open ? '✕' : '☰'}
            </button>
            {/* Choosing anything in the menu closes it. */}
            <ul className={`${styles.navLinks} ${open ? styles.open : ''}`} onClick={() => setOpen(false)}>
                <li>
                    <Link to="/" className={styles.navLink}>Home</Link>
                </li>
                <li>
                    <Link to="/explore" className={styles.navLink}>Available Projects</Link>
                </li>

                {user && user.profileType === 'developer' && (
                    <li>
                        <Link to="/applications" className={styles.navLink} style={{ color: '#ff0055', fontWeight: 'bold' }}>
                            Applications
                        </Link>
                    </li>
                )}

                {user && user.profileType === 'player' && (
                    <li>
                        <Link to="/myapplications" className={styles.navLink} style={{ color: '#00f2fe', fontWeight: 'bold' }}>
                            My Applications
                        </Link>
                    </li>
                )}

                {user && (
                    <li>
                        <Link to="/profile" className={styles.navLink}>Profile</Link>
                    </li>
                )}
                {user && (

                    <li>
                        <button type="button" onClick={handleLogout} className={styles.logoutBtn}>
                            Logout
                        </button>
                    </li>
                )}
                {!user && (

                    <li>
                        <Link to="/login" className={styles.navLink}>Login</Link>
                    </li>
                )}
                {!user && (
                    <li><Link to="/register" className={styles.navLink}>Register</Link></li>

                )}
            </ul>
        </nav>
    );
}