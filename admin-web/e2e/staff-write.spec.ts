import { expect, test } from '@playwright/test';
import { assertLocalTarget } from './accounts';
import { signInStaff } from './login';

test('W-25 Staff create a request and the job is saved', async ({ page }) => {
  assertLocalTarget();
  await signInStaff(page);
  await page.goto('/requests/new');
  await expect(page.getByRole('heading', { name: 'Create Repair Request' })).toBeVisible();
  await page.getByPlaceholder('Search name, username, or mobile number').fill('Meera');
  await page.getByRole('button', { name: /Meera/ }).first().click();
  await expect(page.getByText('Meera Rao').first()).toBeVisible();
  await page.getByPlaceholder('Enter mobile number').fill('9876543210');

  const category = page.locator('select[formcontrolname="deviceCategoryId"]');
  await expect(category.locator('option')).not.toHaveCount(1);
  await category.selectOption({ index: 1 });
  await page.getByPlaceholder('Describe the issue in detail.').fill('Local regression check for staff create. Do not assign.');
  await expect(page.getByRole('button', { name: 'Create job →' })).toBeEnabled();
  await page.getByRole('button', { name: 'Create job →' }).click();
  const ready = page.getByRole('dialog');
  await expect(ready.getByRole('heading', { name: /Job RD-/ })).toBeVisible();
  await ready.getByRole('button', { name: 'Open job' }).click();
  await expect(page.getByRole('heading', { name: /^RD-/ })).toBeVisible();
});
