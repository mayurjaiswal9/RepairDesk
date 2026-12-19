/** Local seed accounts. Passwords stay in the backend local config, not in this file's comments. */
export const portalUrl = process.env.RD_PORTAL_URL ?? 'http://localhost:4200';
export const apiUrl = process.env.RD_API_BASE ?? 'http://localhost:8080/api/v1';

export const adminUser = process.env.RD_ADMIN_USER ?? 'admin';
export const staffUser = process.env.RD_STAFF_USER ?? 'staff';
export const adminPassword = process.env.RD_ADMIN_PASSWORD ?? 'Admin$1234';
export const seedPassword = process.env.RD_SEED_PASSWORD ?? 'Local$1234';

export function assertLocalTarget(): void {
  const portal = new URL(portalUrl);
  const api = new URL(apiUrl);
  for (const host of [portal.hostname, api.hostname]) {
    if (host !== 'localhost' && host !== '127.0.0.1') {
      throw new Error(`Regression runs only against localhost, not ${host}`);
    }
  }
}
