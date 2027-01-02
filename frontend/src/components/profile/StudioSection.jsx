import { useState } from 'react';
import { toast } from 'react-toastify';
import styles from '../../pages/Profile.module.css';
import { api } from '../../api/client';

export default function StudioSection({ user, onUser }) {
    const [studioName, setStudioName] = useState(user.studioName || '');
    const [editingStudio, setEditingStudio] = useState(false);

    const handleUpdateStudio = async (e) => {
        e.preventDefault();
        try {
            onUser(await api('/me/studio', { method: 'PUT', body: { studioName } }));
            setEditingStudio(false);
            toast.success("Studio details update successfully!");
        }
        catch {
            toast.error("Failed to update, try again later.");
        }
    };

    const handleRemoveStudio = async () => {
        if (!window.confirm("Are you sure you want to remove this studio? You will be listed as an independent developer.")) return;

        try {
            onUser(await api('/me/studio', { method: 'DELETE' }));
            setStudioName('');
            setEditingStudio(false);
            toast.success("Studio removed successfully!");
        }
        catch {
            toast.error("Failed to remove studio, try again later.");
        }
    };

    return (
        <>
            <p><strong>Studio/Company: </strong> {user.studioName || <em>No studio linked yet</em>}

                {user.studioName && !editingStudio && (
                    <button onClick={() => {
                        setStudioName(user.studioName);
                        setEditingStudio(true);
                    }}
                        className={styles.editIconBtn}>✏️Edit</button>
                )}
            </p>

            {!user.studioName && !editingStudio && (
                <button onClick={() => setEditingStudio(true)} className={styles.actionBtn}> Add Studio/Company </button>
            )}

            {editingStudio && (
                <form onSubmit={handleUpdateStudio} className={styles.studioForm}>
                    <input
                        type="text"
                        value={studioName}
                        onChange={(e) => setStudioName(e.target.value)}
                        placeholder="Enter company or studio name"
                        required
                    />
                    <div className={styles.formActions}>
                        <button type="submit" className={styles.saveBtn}>Save</button>

                        {user.studioName && (
                            <button type="button" onClick={handleRemoveStudio} className={styles.removeBtn}> Delete Studio </button>
                        )}

                        <button type="button" onClick={() => setEditingStudio(false)} className={styles.cancelBtn}>Cancel</button>
                    </div>
                </form>
            )}
        </>
    );
}
