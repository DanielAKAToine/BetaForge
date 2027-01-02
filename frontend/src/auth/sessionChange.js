// True when the server session now belongs to a different account than the one on screen.
export const sessionChanged = (shown, fresh) => shown.id !== fresh.id;
