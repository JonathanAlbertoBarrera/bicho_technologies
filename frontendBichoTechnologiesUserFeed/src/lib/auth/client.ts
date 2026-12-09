import { appPath } from '../appPath';

interface Envelope<T> {
  statusCode: number;
  status: string;
  message: string;
  error: boolean;
  errorMessage: string | null;
  data: T;
}

interface AuthControls {
  header: string;
  token: string;
  googleEnabled: boolean;
  recoveryEnabled: boolean;
}

export interface Profile {
  id: string;
  email: string;
  roles: string[];
  enabled: boolean;
  permissions: string[];
}

export class AuthError extends Error {
  constructor(readonly status: number, message?: string) {
    super(message ?? 'Error de acceso');
  }
}

async function read<T>(response: Response): Promise<T> {
  const result: Envelope<T> | null = await response.json().catch(() => null);
  if (!response.ok || !result || result.error) {
    throw new AuthError(response.status, result?.errorMessage ?? undefined);
  }
  return result.data;
}

export function authControls(): Promise<AuthControls> {
  return fetch(appPath('/api/auth/csrf'), { cache: 'no-store' }).then(read<AuthControls>);
}

export async function apiRequest<T>(path: string, method = 'GET', data?: object): Promise<T> {
  const csrf = method === 'GET' ? undefined : await authControls();
  return read<T>(await fetch(appPath(path), {
    method,
    cache: 'no-store',
    headers: {
      Accept: 'application/json',
      ...(csrf ? { [csrf.header]: csrf.token } : {}),
      ...(data ? { 'Content-Type': 'application/json' } : {}),
    },
    body: data ? JSON.stringify(data) : undefined,
  }));
}

export async function authPost(action: string, data?: Record<string, string>) {
  await apiRequest('/api/auth/' + action, 'POST', data);
}

export async function loadProfile(refresh = false): Promise<Profile | null> {
  try {
    return await apiRequest<Profile>('/api/users/me');
  } catch (error) {
    if (!(error instanceof AuthError) || error.status !== 401) throw error;
    if (!refresh) return null;
  }
  try {
    await authPost('refresh');
    return await apiRequest<Profile>('/api/users/me');
  } catch (error) {
    if (error instanceof AuthError && error.status === 401) return null;
    throw error;
  }
}

let refreshing: Promise<void> | undefined;

export async function sessionRequest<T>(path: string, method = 'GET', data?: object): Promise<T> {
  try {
    return await apiRequest<T>(path, method, data);
  } catch (error) {
    if (!(error instanceof AuthError) || error.status !== 401) throw error;
    refreshing ??= authPost('refresh').finally(() => { refreshing = undefined; });
    await refreshing;
    return apiRequest<T>(path, method, data);
  }
}