import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import styles from './ProjectPage.module.css';
import { api } from '../api/client';
import { useAuth } from '../auth/context';
import ApplyAction from '../components/project/ApplyAction';

export default function ProjectPage() {
    const { id } = useParams();
    const { user } = useAuth();
    // Remembers which project was loaded, so a change of address never shows the previous one.
    const [result, setResult] = useState(null);

    useEffect(() => {
        api(`/projects/${id}`)
            .then(project => setResult({ id, project }))
            .catch(error => {
                console.error("Couldn't load the project", error);
                setResult({ id, project: null });
            });
    }, [id]);

    if (result?.id !== id) return <p className={styles.message}>Loading project...</p>;
    const { project } = result;
    if (!project) {
        return (
            <p className={styles.message}>
                This project is not available. <Link to="/explore">See the open projects</Link>
            </p>
        );
    }

    return (
        <article className={styles.page}>
            <Link to="/explore" className={styles.back}>← All projects</Link>
            <h2>{project.name}</h2>
            <p className={styles.studio}>
                by <span>{project.studioName}</span> · 🎮 {project.platform}
                {project.version && <> · 📦 {project.version}</>}
            </p>

            {project.images.length > 0 && (
                <div className={styles.gallery}>
                    {project.images.map((image, index) => (
                        <a key={image} href={`/api/images/${image}`} target="_blank" rel="noreferrer">
                            <img src={`/api/images/${image}`} alt={`${project.name} screenshot ${index + 1}`} />
                        </a>
                    ))}
                </div>
            )}

            {project.description && <p className={styles.description}>{project.description}</p>}

            <div className={styles.facts}>
                <section>
                    <h3>🖥️ System Requirements</h3>
                    <p>{project.systemRequirements}</p>
                </section>
                <section>
                    <h3>🎁 Tester Rewards</h3>
                    <p>{project.rewards}</p>
                </section>
                <section>
                    <h3>🔑 Keys Left</h3>
                    <p>{project.keysAvailable}</p>
                </section>
                <section>
                    <h3>📅 End Date</h3>
                    <p>{project.endDate}</p>
                </section>
            </div>

            <div className={styles.actions}>
                <ApplyAction project={project} userRole={user?.profileType ?? null} />
            </div>
        </article>
    );
}
