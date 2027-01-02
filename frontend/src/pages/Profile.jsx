import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import styles from './Profile.module.css';
import { api } from '../api/client';
import { useAuth } from '../auth/context';
import PlayerSection from '../components/profile/PlayerSection';
import StudioSection from '../components/profile/StudioSection';
import ProjectsSection from '../components/profile/ProjectsSection';

export default function Profile() {
    const { user: userData, setUser: setUserData, loading: authLoading } = useAuth();
    const [loading, setLoading] = useState(true);
    const userId = userData?.id;

    useEffect(() => {
        if (authLoading || !userId) return;
        // Fresh data before the forms copy it into their own state.
        api('/auth/me')
            .then(setUserData)
            .catch(error => console.error("Couldn't load the profile data", error))
            .finally(() => setLoading(false));
    }, [authLoading, userId, setUserData]);

    const handleResetPassword = async () => {
        try {
            await api('/auth/forgot-password', { method: 'POST', body: { email: userData.email } });
            toast.success("Password reset email sent! Check your inbox.");
        }
        catch (error) {
            console.error("Error sending reset email", error);
            toast.error("Failed to send reset email. Try again later.");
        }
    };

    if (authLoading || (userData && loading)) return <div className={styles.loading}>Loading Profile...</div>;
    if (!userData) return <div className={styles.error}>Please log in to view your profile.</div>;

    return (
        <div className={styles.profileContainer}>
            <div className={styles.profileCard}>
                <h2> Welcome, {userData.firstName} {userData.lastName}!</h2>
                <p className={styles.badge}>{userData.profileType.toUpperCase()}</p>

                <div className={styles.infoSection}>
                    <h3>Personal Information</h3>
                    <p><strong>Email: </strong> {userData.email}</p>
                    <p><strong>Birthdate: </strong> {userData.birthdate}</p>
                    <button onClick={handleResetPassword} className={styles.passwordBtn}>🔒 Change Password</button>
                </div>

                {userData.profileType === 'player' && <PlayerSection user={userData} onUser={setUserData} />}

                {userData.profileType === 'developer' && (
                    <div className={styles.devSection}>
                        <h3>Developer Management</h3>
                        <StudioSection user={userData} onUser={setUserData} />
                        <ProjectsSection user={userData} onUser={setUserData} />
                    </div>
                )}
            </div>
        </div>
    );
}
