import { expect, type Page } from '@playwright/test';
import fs from 'node:fs';
import path from 'node:path';
import { adminPassword, seedPassword } from './accounts';

const SESSION_KEY = 'repairdesk.admin.session';

export async function signIn(page: Page, username: string, password: string): Promise<void> {
  await page.goto('/login');
  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible();
  await page.getByLabel('Username').fill(username);
  await page.getByRole('textbox', { name: 'Password' }).fill(password);
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
}

export async function signInAdmin(page: Page): Promise<void> {
  await signIn(page, 'admin', adminPassword);
}

export async function signInStaff(page: Page): Promise<void> {
  await signIn(page, 'staff', seedPassword);
}

export async function signOut(page: Page): Promise<void> {
  await page.getByRole('button', { name: /Account menu/ }).click();
  await page.getByRole('menuitem', { name: 'Sign out' }).click();
  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible();
}

export async function openNav(page: Page, label: string): Promise<void> {
  await page.getByRole('complementary', { name: 'Main navigation' }).getByRole('link', { name: label, exact: true }).click();
}

/** The portal keeps the token in sessionStorage, which Playwright storageState does not restore. */
export async function restoreSession(page: Page, role: 'admin' | 'staff'): Promise<void> {
  const file = path.join(__dirname, '.auth', `${role}-session.json`);
  const session = fs.readFileSync(file, 'utf8');
  await page.addInitScript(
    ({ key, value }) => {
      sessionStorage.setItem(key, value);
    },
    { key: SESSION_KEY, value: session },
  );
}
