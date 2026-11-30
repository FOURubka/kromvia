const OFFLINE = /error sending request|dns error|failed to lookup address|tcp connect error|network is unreachable|connection refused/i;

export const isOffline = (error: string) => OFFLINE.test(error);
