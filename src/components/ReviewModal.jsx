import styles from './ReviewModal.module.css';

export default function ReviewModal({ review, onClose }) {
    const specs = review.hardwareSpecs;
    const noBugs = review.bugsReport?.toLowerCase().includes('no bugs');

    return (
        <div className={styles.overlay}>
            <div className={styles.modal}>
                <div className={styles.header}>
                    <h3>📋 Playtest Report</h3>
                    <button className={styles.close} onClick={onClose}>&times;</button>
                </div>

                <div className={styles.tester}>
                    <strong>Tester:</strong> <span>{review.playerEmail}</span>
                </div>

                <div className={styles.block}>
                    <strong>Score:</strong> <span className={styles.stars}>{"⭐".repeat(review.rating)}</span>
                </div>

                <hr className={styles.divider} />

                <div className={styles.block}>
                    <h4 className={styles.feedbackTitle}>💬 Feedback & Impressions:</h4>
                    <div className={styles.text}>{review.feedback}</div>
                </div>

                <div className={styles.bugsBlock}>
                    <h4 className={styles.bugsTitle}>🪲 Bugs & Issues:</h4>
                    <div className={`${styles.bugs} ${noBugs ? '' : styles.hasBugs}`}>{review.bugsReport}</div>
                </div>

                <div className={styles.specs}>
                    <h5>💻 Hardware Specifications ({review.platform})</h5>
                    {review.platform?.toLowerCase().includes('consol') ? (
                        <p>
                            <strong>Model:</strong> {specs?.deviceModel || 'N/A'}
                            {specs?.os ? ` (Firmware: ${specs.os})` : ''}
                        </p>
                    ) : (
                        <div className={styles.specsGrid}>
                            <div><strong>CPU:</strong> {specs?.cpu || 'N/A'}</div>
                            <div><strong>GPU:</strong> {specs?.gpu || 'N/A'}</div>
                            <div><strong>RAM:</strong> {specs?.ram || 'N/A'}</div>
                            <div><strong>OS:</strong> {specs?.os || 'N/A'}</div>
                        </div>
                    )}
                </div>
            </div>
        </div>
    );
}
