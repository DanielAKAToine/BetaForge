/** One key per line; the limits are the server's. */
export function parseKeys(text) {
    const keys = [...new Set(text.split('\n').map(line => line.trim()).filter(Boolean))];
    let error = null;
    if (keys.length > 1000) error = 'Add at most 1000 keys at a time.';
    else if (keys.some(key => key.length > 200)) error = 'A key can have at most 200 characters.';
    return { keys, error };
}
