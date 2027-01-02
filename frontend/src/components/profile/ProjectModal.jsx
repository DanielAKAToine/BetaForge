import { useState } from 'react';
import ProjectKeys from './ProjectKeys';
import ProjectImages from './ProjectImages';
import { parseKeys } from '../../projects/parseKeys';
import { toast } from 'react-toastify';
import styles from '../../pages/Profile.module.css';
import { api } from '../../api/client';

/** Create (no project) or edit a project. Mount it only while open. */
export default function ProjectModal({ project, onSaved, onKeyRemoved, onClose }) {
    const [description, setDescription] = useState(project?.description ?? '');
    const [images, setImages] = useState(project?.images ?? []);
    const [files, setFiles] = useState([]);
    const [newProjectName, setNewProjectName] = useState(project?.name ?? '');
    const [projectPlatform, setProjectPlatform] = useState(project?.platform ?? '');
    const [newKeys, setNewKeys] = useState('');
    const [saving, setSaving] = useState(false);
    const [systemRequirements, setSystemRequirements] = useState(project?.systemRequirements ?? '');
    const [rewards, setRewards] = useState(project?.rewards ?? '');
    const [endDate, setEndDate] = useState(project?.endDate ?? '');
    const [projectVersion, setProjectVersion] = useState(project?.version ?? '');

    const handleRemoveImage = async (imageId) => {
        try {
            await api(`/projects/${project.id}/images/${imageId}`, { method: 'DELETE' });
            const left = images.filter(id => id !== imageId);
            setImages(left);
            onSaved({ ...project, images: left });
        } catch (error) {
            console.error("Error removing image", error);
            toast.error("Failed to remove the image.");
        }
    };

    // The project is already saved at this point, so a failed picture is only reported.
    const uploadImages = async (saved) => {
        let latest = saved;
        for (const file of files) {
            const form = new FormData();
            form.append('file', file);
            try {
                latest = await api(`/projects/${saved.id}/images`, { method: 'POST', body: form });
            } catch (error) {
                console.error("Error uploading image", error);
                toast.error(`${file.name}: ${error.message}`);
            }
        }
        return latest;
    };

    const handleSaveProject = async (e) => {
        e.preventDefault();

        if (!newProjectName.trim() || !projectPlatform || !systemRequirements.trim() || !rewards.trim() || !endDate) {
            toast.error("Please fill in all required fields.");
            return;
        }

        const { keys, error: keysError } = parseKeys(newKeys);
        if (keysError) {
            toast.error(keysError);
            return;
        }

        setSaving(true);
        try {
            const projectData = {
                name: newProjectName.trim(),
                platform: projectPlatform,
                newKeys: keys,
                systemRequirements: systemRequirements.trim(),
                rewards: rewards.trim(),
                endDate: endDate,
                version: projectVersion.trim(),
                description: description.trim()
            };

            if (project) {
                const saved = await api(`/projects/${project.id}`, { method: 'PUT', body: projectData });
                onSaved(await uploadImages(saved));
                toast.success("Project updated successfully!");
                const skipped = keys.length - (saved.keysAvailable - project.keysAvailable);
                if (skipped > 0) toast.warn(`${skipped} of those keys were already in this project.`);
            } else {
                const saved = await api('/projects', { method: 'POST', body: projectData });
                onSaved(await uploadImages(saved));
                toast.success("Project published successfully!");
            }

            onClose();
        }
        catch (error) {
            console.error("Error saving project", error);
            toast.error("Failed to save project. Try again later.");
            setSaving(false);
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
                        <label>Description (Optional)</label>
                        <textarea
                            placeholder="Tell testers what the game is about"
                            value={description}
                            onChange={(e) => setDescription(e.target.value)}
                            maxLength={4000}
                            className={styles.modalTextarea}
                        />
                    </div>

                    <ProjectImages saved={images} files={files} onFiles={setFiles} onRemove={handleRemoveImage} />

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
                        <label>{project ? "Add more keys" : "Keys"} (one per line)</label>
                        <textarea
                            placeholder={"One key per line, e.g.\nAAAAA-BBBBB-CCCCC"}
                            value={newKeys}
                            onChange={(e) => setNewKeys(e.target.value)}
                            className={styles.modalTextarea}
                        />
                    </div>

                    {project && <ProjectKeys projectId={project.id} onRemoved={onKeyRemoved} />}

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
                        <button type="submit" className={styles.saveBtn} disabled={saving}>
                            {project ? "Save Changes" : "Create"}
                        </button>
                        <button type="button" onClick={onClose} className={styles.cancelBtn}>Cancel</button>
                    </div>
                </form>
            </div>
        </div>
    );
}
