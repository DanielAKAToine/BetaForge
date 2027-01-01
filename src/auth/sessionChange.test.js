import { expect, test } from 'vitest';
import { sessionChanged } from './sessionChange';

test('deteta que outro separador entrou com outra conta', () => {
    expect(sessionChanged({ id: 'a' }, { id: 'b' })).toBe(true);
    expect(sessionChanged({ id: 'a' }, { id: 'a' })).toBe(false);
});
