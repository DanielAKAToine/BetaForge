import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import styles from '../../pages/Profile.module.css';
import { api } from '../../api/client';
import ProjectModal from './ProjectModal';

export default function ProjectsSection({ user, onUser }) {
    const [projects, setProjects] = useState(null);
    const [modal, setModal] = useState(null);

    useEffect(() => {
        api('/projects/mine')
            .then(setProjects)
            .catch(error => {
                console.error("Couldn't load the projects", error);
                setProjects([]);
            });
    }, []);

    const handleSaved = (saved) => setProjects(prev => prev.some(p => p.id === saved.id)
        ? prev.map(p => p.id === saved.id ? saved : p)
        : [...prev, saved]);

    const handleToggleClosed = async (project) => {
        try {
            handleSaved(await api(`/projects/${project.id}/${project.closed ? 'reopen' : 'close'}`, { method: 'POST' }));
            toast.success(project.closed ? "Project reopened." : "Project closed to new testers.");
        } catch (error) {
            console.error("Error updating project:", error);
            toast.error("Failed to update the project.");
        }
    };

    const handleDelete = async (project) => {
        if (!window.confirm(`Delete "${project.name}"? Its keys and pending applications are deleted too.`)) return;
        try {
            await api(`/projects/${project.id}`, { method: 'DELETE' });
            setProjects(prev => prev.filter(p => p.id !== project.id));
            if (user.mainProject === project.name) onUser({ ...user, mainProject: null });
            toast.success("Project deleted.");
        } catch (error) {
            console.error("Error deleting project:", error);
            toast.error(error.status === 409 ? error.message : "Failed to delete the project.");
        }
    };

    const handleSetMainProject = async (projectName) => {
        try {
            onUser(await api('/me/main-project', { method: 'PUT', body: { name: projectName } }));
            toast.success(`"${projectName}" set as Main Project!`);
        } catch (error) {
            console.error("Error updating main project:", error);
            toast.error("Failed to update Main Project.");
        }
    };

    return (
        <>
            <div className={styles.myProjectsSection}>
                <h3>My Projects</h3>
                {projects === null ? (
                        <p className={styles.noProjects}>Loading projects...</p>
                    ) : projects.length === 0 ? (
                    <p className={styles.noProjects}>No projects registered yet.</p>
                ) : (
                    <div className={styles.projectsGrid}>
                        {projects.map((project) => {
                            const isMain = user.mainProject === project.name;

                            return (
                                <div key={project.id} className={`${styles.projectCardItem} ${isMain ? styles.mainProjectCard : ''}`}>
                                    <div className={styles.projectInfoText}>
                                        <h4>{project.name}</h4>
                                        <div className={styles.projectMetadata}>
                                            <span className={styles.platformTag}>🎮 {project.platform || "N/A"}</span>
                                            <span className={styles.keysTag}>🔑 {project.keysAvailable ?? 0} keys left</span>
                                        </div>
                                        {isMain && <span className={styles.mainBadge}>👑 Main Project</span>}
                                            {project.closed && <span className={styles.closedBadge}>Closed</span>}
                                            {project.ended && <span className={styles.closedBadge}>Ended</span>}
                                    </div>
                                    <div className={styles.projectActionsGrid}>
                                        <Link to={`/projects/${project.id}`} className={styles.editProjectIconBtn}>View page</Link>
                                        <button
                                            onClick={() => setModal({ project })}
                                            className={styles.editProjectIconBtn}>✏️ Edit</button>

                                        <button
                                            onClick={() => handleToggleClosed(project)}
                                            className={styles.editProjectIconBtn}>{project.closed ? "Reopen" : "Close"}</button>
                                        
                                        <button
                                            onClick={() => handleDelete(project)}
                                            className={styles.deleteProjectBtn}>Delete</button>
                                        
                                        {!isMain && (
                                            <button
                                                onClick={() => handleSetMainProject(project.name)}
                                                className={styles.setMainBtn}> Set as Main </button>
                                        )}
                                    </div>
                                </div>
                            );
                        })}
                    </div>
                )}
            </div>

            <hr className={styles.divider} />
            <button onClick={() => setModal({ project: null })} className={styles.createProjectBtn}>➕ Create New Project </button>

            {modal && (
        <ProjectModal
            project={modal.project}
            onSaved={handleSaved}
            onKeyRemoved={(id) => setProjects(prev => prev.map(p =>
                        p.id === id ? { ...p, keysAvailable: p.keysAvailable - 1 } : p))}
            onClose={() => setModal(null)}
        />
            )}
        </>
    );
}
