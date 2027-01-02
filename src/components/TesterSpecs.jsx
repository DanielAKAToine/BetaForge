import styles from '../pages/Applications.module.css';

const LABELS = { cpu: 'CPU', gpu: 'GPU', ram: 'RAM', os: 'OS' };

export default function TesterSpecs({ hardware }) {
    const filled = Object.entries(LABELS).filter(([key]) => hardware?.[key]);
    if (filled.length === 0) return <p className={styles.noSpecs}>This tester has not filled in their PC specs.</p>;

    return (
        <ul className={styles.specs}>
            {filled.map(([key, label]) => <li key={key}><strong>{label}:</strong> {hardware[key]}</li>)}
        </ul>
    );
}
