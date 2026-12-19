import { expect, test } from '@playwright/test';
import { assertLocalTarget } from './accounts';

test.beforeEach(() => assertLocalTarget());

test('W-01 Sign-in page shows company code, username, and password', async ({ page }) => {
  await page.goto('/login');
  await expect(page.getByRole('heading', { name: 'Sign in' })).toBeVisible();
  await expect(page.getByLabel('Company code')).toBeVisible();
  await expect(page.getByLabel('Username')).toBeVisible();
  await expect(page.getByRole('textbox', { name: 'Password' })).toBeVisible();
});
