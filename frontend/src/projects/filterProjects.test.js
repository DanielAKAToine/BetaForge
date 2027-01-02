import { describe, expect, it } from 'vitest';
import { filterProjects } from './filterProjects';

const projects = [
    { name: 'Star Drift', platform: 'PC', studioName: 'Forge Labs' },
    { name: 'Dungeon Bits', platform: 'Android', studioName: 'Independent Developer' },
    { name: 'Corrida Épica', platform: 'PC', studioName: 'Estúdio Maré' }
];
const names = (search, platform) => filterProjects(projects, search, platform).map(p => p.name);

describe('filterProjects', () => {
    it('sem filtros mostra tudo', () => expect(names('', '')).toHaveLength(3));
    it('procura no nome sem ligar a maiúsculas nem espaços', () => expect(names('  star ', '')).toEqual(['Star Drift']));
    it('ignora acentos', () => expect(names('epica', '')).toEqual(['Corrida Épica']));
    it('procura também no estúdio', () => expect(names('mare', '')).toEqual(['Corrida Épica']));
    it('junta pesquisa e plataforma', () => {
        expect(names('', 'PC')).toEqual(['Star Drift', 'Corrida Épica']);
        expect(names('dungeon', 'PC')).toEqual([]);
    });
});
