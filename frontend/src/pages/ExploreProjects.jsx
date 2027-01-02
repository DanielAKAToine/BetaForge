import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import styles from './ExploreProjects.module.css';
import { api } from '../api/client';
import { useAuth } from '../auth/context';
import { filterProjects } from '../projects/filterProjects';

export default function ExploreProjects() {
    const [projects, setProjects] = useState([]);
    const [loading, setLoading] = useState(true);
    const { user, setUser } = useAuth();
    const userRole = user?.profileType ?? null;
    const favorites = user?.favoriteProjects ?? [];
    const [isModalOpen, setIsModalOpen] = useState(false);
    const [selectedProject, setSelectedProject] = useState(null);
    const [motivation, setMotivation] = useState('');
    const [submitting, setSubmitting] = useState(false);
    const [search, setSearch] = useState('');
    const [platform, setPlatform] = useState('');

    useEffect(() => {
        const fetchProjects = async () => {
            try {
                setProjects(await api('/projects'));
            } catch (error) {
                console.error("Error fetching projects:", error);
                toast.error("Failed to load projects.");
            } finally {
                setLoading(false);
            }
        };
        fetchProjects();
    }, []);

    const handleToggleFavorite = async (projectId) => {
        const remove = favorites.includes(projectId);
        const updated = remove ? favorites.filter(id => id !== projectId) : [...favorites, projectId];
        setUser({ ...user, favoriteProjects: updated });

        try {
            await api(`/me/favorites/${projectId}`, { method: remove ? 'DELETE' : 'PUT' });
            if (remove) toast.info("Removed from favorites.");
            else toast.success("Added to favorites! ⭐");
        } catch (error) {
            setUser({ ...user, favoriteProjects: favorites });
            console.error("Error updating favorites:", error);
            toast.error("Failed to update favorites.");
        }
    };

    const handleApplyClick = async (project) => {
        try {
            const mine = await api('/applications/mine');
            if (mine.some(app => app.projectId === project.id)) {
                toast.warn("You have already applied for this project!");
                return;
            }
            setSelectedProject(project);
            setMotivation('');
            setIsModalOpen(true);
        } catch (error) {
            console.error("Error checking existing application:", error);
            toast.error("Something went wrong. Please try again.");
        }
    };

    const handleSubmitApplication = async (e) => {
        e.preventDefault();

        if (!motivation.trim()) {
            toast.error("Please enter your motivation or specs. It cannot be empty!");
            return;
        }

        if (!user || !selectedProject) return;

        setSubmitting(true);

        try {
            await api(`/projects/${selectedProject.id}/applications`, {
                method: 'POST',
                body: { motivation: motivation.trim() }
            });

            toast.success(`⚡ Application sent for ${selectedProject.name}!`);
            setIsModalOpen(false);
            setSelectedProject(null);
            setMotivation('');
        } catch (error) {
            console.error("Error saving application:", error);
            toast.error(error.message);
        } finally {
            setSubmitting(false);
        }
    };

    if (loading) {
        return <div className={styles.loader}>Loading Beta Projects...</div>;
    }

    const sortedProjects = filterProjects(projects, search, platform).sort((a, b) => {
        const aFav = favorites.includes(a.id);
        const bFav = favorites.includes(b.id);
        if (aFav && !bFav) return -1;
        if (!aFav && bFav) return 1;
        return 0;
    });

    return (
        <div className={styles.exploreContainer}>
            <h2 className={styles.title}>Explore Available Projects</h2>
            <p className={styles.subtitle}>Discover upcoming games, check requirements, and apply for playtests.</p>

            <div className={styles.filters}>
                <input
                    type="search"
                    placeholder="Search by game or studio"
                    aria-label="Search projects"
                    value={search}
                    onChange={(e) => setSearch(e.target.value)}
                />
                <select aria-label="Platform" value={platform} onChange={(e) => setPlatform(e.target.value)}>
                    <option value="">All platforms</option>
                    <option value="PC">PC</option>
                    <option value="Consola">Console</option>
                    <option value="Android">Android</option>
                    <option value="iOS">iOS</option>
                </select>
            </div>

            {sortedProjects.length === 0 ? (
                <p className={styles.noProjects}>
                    {projects.length === 0 ? "No projects available for testing right now." : "No projects match your search."}
                </p>
            ) : (
                <div className={styles.projectsGrid}>
                    {sortedProjects.map((project) => {
                        const isFavorite = favorites.includes(project.id);

                        return (
                            <div key={project.id} className={`${styles.projectCard} ${isFavorite ? styles.favoritedCard : ''}`}>
                                <div className={styles.cardHeader}>
                                    <div className={styles.titleContainer}>
                                        <h3>{project.name}</h3>

                                        {userRole === 'player' && (
                                            <button
                                                onClick={() => handleToggleFavorite(project.id)}
                                                className={`${styles.favoriteBtn} ${isFavorite ? styles.activeFavorite : ''}`}
                                                title={isFavorite ? "Remove from Favorites" : "Add to Favorites"}
                                            >
                                                {isFavorite ? '★' : '☆'}
                                            </button>
                                        )}
                                    </div>
                                    <span className={styles.platformBadge}>🎮 {project.platform}</span>
                                </div>

                                <p className={styles.studioName}>Developed by: <span>{project.studioName}</span></p>

                                <div className={styles.cardBody}>
                                    <div className={styles.infoSection}>
                                        <strong>🖥️ System Requirements:</strong>
                                        <p>{project.systemRequirements}</p>
                                    </div>

                                    <div className={styles.infoSection}>
                                        <strong>🎁 Tester Rewards:</strong>
                                        <p>{project.rewards}</p>
                                    </div>

                                    <div className={styles.metadataGrid}>
                                        <div>
                                            <strong>🔑 Keys Left:</strong>
                                            <span className={styles.keysCount}>{project.keysAvailable}</span>
                                        </div>
                                        <div>
                                            <strong>📅 End Date:</strong>
                                            <span>{project.endDate}</span>
                                        </div>
                                        {project.version && (
                                            <div>
                                                <strong>📦 Version:</strong>
                                                <span>{project.version}</span>
                                            </div>
                                        )}
                                    </div>
                                </div>
                                <div className={styles.cardActions}>
                                    {userRole === 'player' ? (
                                        <button
                                            className={styles.applyBtn}
                                            onClick={() => handleApplyClick(project)}
                                            disabled={project.keysAvailable <= 0}
                                        >
                                            {project.keysAvailable > 0 ? "⚡ Apply for Playtest" : "❌ Out of Keys"}
                                        </button>
                                    ) : userRole === 'developer' ? (
                                        <span className={styles.devNotice}>🔒 View Only (Developer Account)</span>
                                    ) : (
                                        <span className={styles.visitorNotice}>🔑 Login as Player to Apply</span>
                                    )}
                                </div>
                            </div>
                        );
                    })}
                </div>
            )}

            {isModalOpen && selectedProject && (
                <div className={styles.modalOverlay}>
                    <div className={styles.modalContent}>
                        <h3>Apply for {selectedProject.name}</h3>
                        <p className={styles.modalSubtitle}>
                            The developer needs to know your motivation or system specs before assigning a testing key.
                        </p>

                        <form onSubmit={handleSubmitApplication}>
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
                                <button
                                    type="button"
                                    className={styles.cancelBtn}
                                    onClick={() => setIsModalOpen(false)}
                                    disabled={submitting}
                                >
                                    Cancel
                                </button>
                                <button
                                    type="submit"
                                    className={styles.submitBtn}
                                    disabled={submitting}
                                >
                                    {submitting ? "Sending..." : "Submit Application 🚀"}
                                </button>
                            </div>
                        </form>
                    </div>
                </div>
            )}
        </div>
    );
}