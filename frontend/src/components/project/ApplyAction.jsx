import { useState } from 'react';
import { toast } from 'react-toastify';
import styles from '../../pages/ExploreProjects.module.css';
import { api } from '../../api/client';

/** What the visitor can do with a project: apply (players) or a note explaining why not. */
export default function ApplyAction({ project, userRole }) {
    const [open, setOpen] = useState(false);
    const [motivation, setMotivation] = useState('');
    const [submitting, setSubmitting] = useState(false);

    if (userRole === 'developer') return <span className={styles.devNotice}>🔒 View Only (Developer Account)</span>;
    if (userRole !== 'player') return <span className={styles.visitorNotice}>🔑 Login as Player to Apply</span>;
    if (project.closed || project.ended) return <span className={styles.visitorNotice}>Testing is over</span>;

    const handleApplyClick = async () => {
        try {
            const mine = await api('/applications/mine');
            if (mine.some(app => app.projectId === project.id)) {
                toast.warn("You have already applied for this project!");
                return;
            }
            setMotivation('');
            setOpen(true);
        } catch (error) {
            console.error("Error checking existing application:", error);
            toast.error("Something went wrong. Please try again.");
        }
    };

    const handleSubmit = async (e) => {
        e.preventDefault();

        if (!motivation.trim()) {
            toast.error("Please enter your motivation or specs. It cannot be empty!");
            return;
        }

        setSubmitting(true);
        try {
            await api(`/projects/${project.id}/applications`, {
                method: 'POST',
                body: { motivation: motivation.trim() }
            });
            toast.success(`⚡ Application sent for ${project.name}!`);
            setOpen(false);
        } catch (error) {
            console.error("Error saving application:", error);
            toast.error(error.message);
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <>
            <button className={styles.applyBtn} onClick={handleApplyClick} disabled={project.keysAvailable <= 0}>
                {project.keysAvailable > 0 ? "⚡ Apply for Playtest" : "❌ Out of Keys"}
            </button>

            {open && (
                <div className={styles.modalOverlay}>
                    <div className={styles.modalContent}>
                        <h3>Apply for {project.name}</h3>
                        <p className={styles.modalSubtitle}>
                            The developer needs to know your motivation or system specs before assigning a testing key.
                        </p>

                        <form onSubmit={handleSubmit}>
                            <div className={styles.formGroup}>
                                <label htmlFor="motivation">
                                    Why do you want to test this game? / PC or Console Specs:
                                </label>
                                <textarea
                                    id="motivation"
                                    rows="5"
                                    value={motivation}
                                    onChange={(e) => setMotivation(e.target.value)}
                                    placeholder="Examples: 'I love roguelikes and I can test daily.' or 'PC Specs: RTX 3060, Ryzem 5, 16GB RAM...'"
                                    disabled={submitting}
                                    required
                                />
                            </div>

                            <div className={styles.modalActions}>
                                <button type="button" className={styles.cancelBtn} onClick={() => setOpen(false)}
                                        disabled={submitting}>
                                    Cancel
                                </button>
                                <button type="submit" className={styles.submitBtn} disabled={submitting}>
                                    {submitting ? "Sending..." : "Submit Application 🚀"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </>
    );
}
