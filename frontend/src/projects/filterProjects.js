const plain = (text) => (text ?? '').normalize('NFD').replace(/\p{Diacritic}/gu, '').toLowerCase().trim();

export function filterProjects(projects, search, platform) {
    const wanted = plain(search);
    return projects.filter(project => (!platform || project.platform === platform)
        && (plain(project.name).includes(wanted) || plain(project.studioName).includes(wanted)));
}
