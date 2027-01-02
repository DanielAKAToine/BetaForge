import { useEffect, useState } from 'react';
import { toast } from 'react-toastify';
import styles from '../../pages/Profile.module.css';
import { api } from '../../api/client';

/** Keys of a project that no tester has yet. */
export default function ProjectKeys({ projectId, onRemoved }) {
    const [keys, setKeys] = useState([]);

    useEffect(() => {
        api(`/projects/${projectId}/keys`)
            .then(setKeys)
            .catch(error => console.error("Couldn't load the keys", error));
    }, [projectId]);

    const remove = async (id) => {
        try {
            await api(`/projects/${projectId}/keys/${id}`, { method: 'DELETE' });
            setKeys(prev => prev.filter(key => key.id !== id));
            onRemoved(projectId);
        } catch (error) {
            console.error("Error removing key", error);
            if (error.status !== 404) {
                toast.error("Failed to remove the key.");
                return;
            }
            // Handed to a tester (or removed elsewhere) since the list was loaded.
            setKeys(prev => prev.filter(key => key.id !== id));
            onRemoved(projectId);
            toast.info("That key is no longer available: a tester may already have it.");
        }
    };

    if (keys.length === 0) return null;

    return (
        <div className={styles.modalInputGroup}>
            <label>Unused keys ({keys.length})</label>
            <ul className={styles.keyList}>
                {keys.map(key => (
                    <li key={key.id}>
                        <code>{key.code}</code>
                        <button type="button" onClick={() => remove(key.id)} title="Remove key">&times;</button>
                    </li>
                ))}
            </ul>
        </div>
    );
}
