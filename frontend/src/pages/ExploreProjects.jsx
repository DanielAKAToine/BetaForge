import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { toast } from 'react-toastify';
import styles from './ExploreProjects.module.css';
import { api } from '../api/client';
import { useAuth } from '../auth/context';
import { filterProjects } from '../projects/filterProjects';
import ApplyAction from '../components/project/ApplyAction';

export default function ExploreProjects() {
    const [projects, setProjects] = useState([]);
    const [loading, setLoading] = useState(true);
    const { user, setUser } = useAuth();
    const userRole = user?.profileType ?? null;
    const favorites = user?.favoriteProjects ?? [];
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
                                {project.images?.length > 0 && (
                                    <img className={styles.cover} src={`/api/images/${project.images[0]}`}
                                         alt={`${project.name} screenshot`} loading="lazy" />
                                )}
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
                                    <Link to={`/projects/${project.id}`} className={styles.detailsLink}>View details</Link>
                                    <ApplyAction project={project} userRole={userRole} />
                                </div>
                            </div>
                        );
                    })}
                </div>
            )}
        </div>
    );
}