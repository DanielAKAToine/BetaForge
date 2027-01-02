import { toast } from 'react-toastify';
import styles from '../../pages/Profile.module.css';

const MAX_IMAGES = 5;
const MAX_BYTES = 2 * 1024 * 1024;

/** The screenshots of a project: the saved ones can be removed, new ones are sent when the project is saved. */
export default function ProjectImages({ saved, files, onFiles, onRemove }) {
    const room = MAX_IMAGES - saved.length;

    const handleChoose = (e) => {
        const chosen = [...e.target.files];
        const small = chosen.filter(file => file.size <= MAX_BYTES);
        if (small.length < chosen.length) toast.error("Images can be at most 2 MB.");
        if (small.length > room) toast.warn(`A project can have at most ${MAX_IMAGES} images.`);
        onFiles(small.slice(0, room));
    };

    return (
        <div className={styles.modalInputGroup}>
            <label htmlFor="screenshots">Screenshots (up to {MAX_IMAGES}, 2 MB each)</label>
            {saved.length > 0 && (
                <ul className={styles.imageList}>
                    {saved.map((id, index) => (
                        <li key={id}>
                            <img src={`/api/images/${id}`} alt={`Saved screenshot ${index + 1}`} />
                            <button type="button" aria-label={`Remove screenshot ${index + 1}`}
                                    onClick={() => onRemove(id)}>×</button>
                        </li>
                    ))}
                </ul>
            )}
            <input id="screenshots" type="file" multiple accept="image/png,image/jpeg,image/webp"
                   onChange={handleChoose} disabled={room <= 0} />
            {files.length > 0 && <small>{files.length} to upload when you save.</small>}
        </div>
    );
}
