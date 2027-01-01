import { useState } from 'react';
import { toast } from 'react-toastify';
import styles from '../../pages/Profile.module.css';
import { api } from '../../api/client';

/** Create (no project) or edit a project. Mount it only while open. */
export default function ProjectModal({ project, onSaved, onReload, onClose }) {
    const [previousKeys, setPreviousKeys] = useState(project?.keysAvailable ?? null);
    const [newProjectName, setNewProjectName] = useState(project?.name ?? '');
    const [projectPlatform, setProjectPlatform] = useState(project?.platform ?? '');
    const [projectKeysAmount, setProjectKeysAmount] = useState(project?.keysAvailable ?? '');
    const [systemRequirements, setSystemRequirements] = useState(project?.systemRequirements ?? '');
    const [rewards, setRewards] = useState(project?.rewards ?? '');
    const [endDate, setEndDate] = useState(project?.endDate ?? '');
    const [projectVersion, setProjectVersion] = useState(project?.version ?? '');

    const handleSaveProject = async (e) => {
        e.preventDefault();

        if (!newProjectName.trim() || !projectPlatform || projectKeysAmount === '' || !systemRequirements.trim() || !rewards.trim() || !endDate) {
            toast.error("Please fill in all required fields.");
            return;
        }

        try {
            const projectData = {
                name: newProjectName.trim(),
                platform: projectPlatform,
                keysAvailable: Number(projectKeysAmount),
                systemRequirements: systemRequirements.trim(),
                rewards: rewards.trim(),
                endDate: endDate,
                version: projectVersion.trim()
            };

            if (project) {
                const saved = await api(`/projects/${project.id}`, { method: 'PUT', body: { ...projectData, previousKeys } });
                onSaved(saved);
                toast.success("Project updated successfully!");
            } else {
                const saved = await api('/projects', { method: 'POST', body: projectData });
                onSaved(saved);
                toast.success("Project published successfully!");
            }

            onClose();
        }
        catch (error) {
            console.error("Error saving project", error);
            if (error.status !== 409) {
                toast.error("Failed to save project. Try again later.");
                return;
            }
            const latest = await api('/projects/mine');
            onReload(latest);
            const current = latest.find(proj => proj.id === project?.id);
            if (current) {
                setProjectKeysAmount(current.keysAvailable);
                setPreviousKeys(current.keysAvailable);
            }
            toast.warn(error.message);
        }
    };

    return (
        <div className={styles.modalOverlay}>
            <div className={styles.modalContent}>
                <h3>{project ? "Edit Project" : "Create New Project"}</h3>
                <form onSubmit={handleSaveProject}>

                    <div className={styles.modalInputGroup}>
                        <label>Project Name *</label>
                        <input
                            type="text"
                            placeholder="e.g. SuperCars Extreme Racing"
                            value={newProjectName}
                            onChange={(e) => setNewProjectName(e.target.value)}
                            required
                        />
                    </div>

                    <div className={styles.modalInputGroup}>
                        <label>Testing Platform *</label>
                        <select
                            value={projectPlatform}
                            onChange={(e) => setProjectPlatform(e.target.value)}
                            required
                            className={styles.modalSelect}
                        >
                            <option value="">Select platform...</option>
                            <option value="PC">PC</option>
                            <option value="Consola">Console</option>
                            <option value="Android">Android</option>
                            <option value="iOS">iOS</option>
                        </select>
                    </div>

                    <div className={styles.modalInputGroup}>
                        <label>Available Keys *</label>
                        <input
                            type="number"
                            min="0"
                            placeholder="e.g. 100"
                            value={projectKeysAmount}
                            onChange={(e) => setProjectKeysAmount(e.target.value)}
                            required
                        />
                    </div>

                    <div className={styles.modalInputGroup}>
                        <label>System Requirements *</label>
                        <textarea
                            placeholder="e.g. GTX 1060, 16GB RAM, 20GB Storage"
                            value={systemRequirements}
                            onChange={(e) => setSystemRequirements(e.target.value)}
                            required
                            className={styles.modalTextarea}
                        />
                    </div>

                    <div className={styles.modalInputGroup}>
                        <label>Tester Rewards / Payment *</label>
                        <input
                            type="text"
                            placeholder="e.g. In-game exclusive skin / 10€ Gift Card"
                            value={rewards}
                            onChange={(e) => setRewards(e.target.value)}
                            required
                        />
                    </div>

                    <div className={styles.modalInputGroup}>
                        <label>Testing End Date *</label>
                        <input
                            type="date"
                            value={endDate}
                            onChange={(e) => setEndDate(e.target.value)}
                            required
                            className={styles.modalDateInput}
                        />
                    </div>

                    <div className={styles.modalInputGroup}>
                        <label>Project Version (Optional)</label>
                        <input
                            type="text"
                            placeholder="e.g. Beta v1.0.4"
                            value={projectVersion}
                            onChange={(e) => setProjectVersion(e.target.value)}
                        />
                    </div>

                    <div className={styles.modalActions}>
                        <button type="submit" className={styles.saveBtn}>
                            {project ? "Save Changes" : "Create"}
                        </button>
                        <button type="button" onClick={onClose} className={styles.cancelBtn}>Cancel</button>
                    </div>
                </form>
            </div>
        </div>
    );
}
