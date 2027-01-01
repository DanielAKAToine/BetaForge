import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import styles from './Applications.module.css';
import { api } from '../api/client';
import { useAuth } from '../auth/context';
import ReviewModal from '../components/ReviewModal';
import TesterSpecs from '../components/TesterSpecs';

export default function Applications() {
    const [applications, setApplications] = useState([]);
    const [loading, setLoading] = useState(true);
    const [selectedReview, setSelectedReview] = useState(null);
    const [checkingReviewId, setCheckingReviewId] = useState(null);
    const { user, loading: authLoading } = useAuth();
    const userId = user?.id;

    useEffect(() => {
        if (authLoading) return;
        const fetchApplications = async () => {
            try {
                if (userId) setApplications(await api('/applications/received'));
            } catch (error) {
                console.error("Error fetching applications:", error);
                toast.error("Failed to load applications.");
            } finally {
                setLoading(false);
            }
        };

        fetchApplications();
    }, [authLoading, userId]);

    const handleStatusUpdate = async (appId, newStatus) => {
        try {
            const action = newStatus === 'approved' ? 'approve' : 'reject';
            const updated = await api(`/applications/${appId}/${action}`, { method: 'POST' });
            setApplications(prev => prev.map(app => app.id === appId ? updated : app));
            toast.success(`Application marked as ${newStatus}!`);
        } catch (error) {
            console.error("Error updating status:", error);
            toast.error(error.message);
        }
    };

    const handleCheckPlayerReview = async (app) => {
        setCheckingReviewId(app.id);
        try {
            setSelectedReview(await api(`/applications/${app.id}/review`));
        } catch (error) {
            if (error.status === 404) {
                toast.info("This tester has not submitted their playtest report yet. (Review Pending)");
            } else {
                console.error("Error fetching review:", error);
                toast.error("Failed to check playtest report.");
            }
        } finally {
            setCheckingReviewId(null);
        }
    };

    if (loading) return <div className={styles.loader}>Loading incoming requests...</div>;

    return (
        <div className={styles.container}>
            <h2 className={styles.title}>Tester Applications</h2>
            <p className={styles.subtitle}>Review playtest requests and distribute access keys to game testers.</p>

            {applications.length === 0 ? (
                <p className={styles.noData}>No applications received for your projects yet.</p>
            ) : (
                <div className={styles.list}>
                    {applications.map((app) => (
                        <div key={app.id} className={`${styles.card} ${styles[app.status]}`}>
                            <div className={styles.cardHeader}>
                                <div>
                                    <h3>{app.projectName}</h3>
                                    <p className={styles.testerEmail}>From: <span>{app.playerEmail}</span></p>
                                </div>
                                <span className={`${styles.statusBadge} ${styles[app.status]}`}>
                                    {app.status.toUpperCase()}
                                </span>
                            </div>

                            <div className={styles.motivationBox}>
                                <strong>💬 Tester Motivation / Specs:</strong>
                                <p>{app.motivation || "No motivation provided."}</p>
                            </div>

                            <TesterSpecs hardware={app.playerHardware} />

                            <div className={styles.cardActions}>
                                {app.status === 'pending' ? (
                                    <>
                                        <button
                                            className={styles.approveBtn}
                                            onClick={() => handleStatusUpdate(app.id, 'approved')}
                                        >
                                            ✅ Approve & Send Key
                                        </button>
                                        <button
                                            className={styles.rejectBtn}
                                            onClick={() => handleStatusUpdate(app.id, 'rejected')}
                                        >
                                            ❌ Reject
                                        </button>
                                    </>
                                ) : app.status === 'approved' ? (
                                    <div className={styles.approvedBlock}>
                                        <div className={styles.keyBox}>
                                            <span><strong>🔑 Assigned Beta Key:</strong></span>
                                            <code>{app.keyAssigned}</code>
                                        </div>

                                        <div className={styles.reportRow}>
                                            <button
                                                className={styles.reportBtn}
                                                onClick={() => handleCheckPlayerReview(app)}
                                                disabled={checkingReviewId === app.id}
                                            >
                                                {checkingReviewId === app.id ? '⌛ Checking...' : '🔍 View Playtest Report'}
                                            </button>
                                        </div>
                                    </div>
                                ) : (
                                    <span className={styles.rejectedText}>This application was rejected.</span>
                                )}
                            </div>
                        </div>
                    ))}
                </div>
            )}

            {selectedReview && <ReviewModal review={selectedReview} onClose={() => setSelectedReview(null)} />}
        </div>
    );
}