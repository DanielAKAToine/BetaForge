import { describe, expect, it } from 'vitest';
import { parseKeys } from './parseKeys';

describe('parseKeys', () => {
    it('uma chave por linha, sem vazias nem repetidas', () =>
        expect(parseKeys(' A \r\n\nB\nA\n  ')).toEqual({ keys: ['A', 'B'], error: null }));
    it('avisa quando uma chave tem mais de 200 caracteres', () =>
        expect(parseKeys('x'.repeat(201)).error).toBe('A key can have at most 200 characters.'));
    it('avisa quando há mais de 1000 chaves', () =>
        expect(parseKeys(Array.from({ length: 1001 }, (_, i) => `K${i}`).join('\n')).error)
            .toBe('Add at most 1000 keys at a time.'));
});
