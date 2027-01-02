import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import styles from '../../pages/Profile.module.css';
import { api } from '../../api/client';

export default function PlayerSection({ user, onUser }) {
    const [playerApps, setPlayerApps] = useState(null);
    const [discord, setDiscord] = useState(user.discord || '');
    const [os, setOs] = useState(user.hardware?.os || '');
    const [cpu, setCpu] = useState(user.hardware?.cpu || '');
    const [gpu, setGpu] = useState(user.hardware?.gpu || '');
    const [ram, setRam] = useState(user.hardware?.ram || '');
    const [isSavingHardware, setIsSavingHardware] = useState(false);

    useEffect(() => {
        api('/applications/mine')
            .then(setPlayerApps)
            .catch(error => {
                console.error("Couldn't load the applications", error);
                setPlayerApps([]);
            });
    }, []);

    const handleUpdateHardware = async (e) => {
        e.preventDefault();
        setIsSavingHardware(true);
        try {
            onUser(await api('/me/hardware', {
                method: 'PUT',
                body: {
                    discord: discord.trim(),
                    hardware: { os: os.trim(), cpu: cpu.trim(), gpu: gpu.trim(), ram: ram.trim() }
                }
            }));
            toast.success("Gaming profile updated successfully!");
        } catch (error) {
            console.error("Error updating hardware:", error);
            toast.error("Failed to update gaming profile.");
        } finally {
            setIsSavingHardware(false);
        }
    };

    return (
        <div className={styles.playerSection}>
            <hr className={styles.divider} />

            <div className={styles.hardwareSection}>
                <h3>🖥️ Gaming Profile & Specs</h3>
                <form onSubmit={handleUpdateHardware} className={styles.hardwareForm}>
                    <div className={styles.formRow}>
                        <div className={styles.inputGroup}>
                            <label>Discord Tag</label>
                            <input type="text" value={discord} onChange={(e) => setDiscord(e.target.value)} placeholder="e.g. daniel_dev" />
                        </div>
                        <div className={styles.inputGroup}>
                            <label>Operating System</label>
                            <input type="text" value={os} onChange={(e) => setOs(e.target.value)} placeholder="e.g. Windows 11 / macOS" />
                        </div>
                    </div>

                    <div className={styles.formRow}>
                        <div className={styles.inputGroup}>
                            <label>Processor (CPU)</label>
                            <input type="text" value={cpu} onChange={(e) => setCpu(e.target.value)} placeholder="e.g. AMD Ryzen 5 5600X" />
                        </div>
                        <div className={styles.inputGroup}>
                            <label>Graphics Card (GPU)</label>
                            <input type="text" value={gpu} onChange={(e) => setGpu(e.target.value)} placeholder="e.g. NVIDIA RTX 4060" />
                        </div>
                        <div className={styles.inputGroup}>
                            <label>RAM Memory</label>
                            <input type="text" value={ram} onChange={(e) => setRam(e.target.value)} placeholder="e.g. 16GB / 32GB" />
                        </div>
                    </div>

                    <button type="submit" className={styles.saveHardwareBtn} disabled={isSavingHardware}>
                        {isSavingHardware ? "Saving..." : "💾 Save Specs"}
                    </button>
                </form>
            </div>

            <hr className={styles.divider} />

            <div className={styles.gamingHubSection}>
                <h3>🎮 My Testing Games</h3>
                {playerApps === null ? (
                    <p className={styles.noProjects}>Loading your playtests...</p>
                ) : playerApps.length === 0 ? (
                    <p className={styles.noProjects}>You haven't applied to any playtests yet.</p>
                ) : (
                    <div className={styles.miniAppsGrid}>
                        {playerApps.map((app) => (
                            <div key={app.id} className={styles.miniAppCard}>
                                <span className={styles.miniAppName}>{app.projectName}</span>
                                <span className={`${styles.miniStatusBadge} ${styles[app.status?.toLowerCase()] || ''}`}>
                                    {app.status || 'Pending'}
                                </span>
                            </div>
                        ))}
                    </div>
                )}
            </div>
        </div>
    );
}
