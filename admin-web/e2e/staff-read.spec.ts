import { expect, test } from '@playwright/test';
import { assertLocalTarget } from './accounts';
import { openNav, restoreSession } from './login';

test.beforeEach(async ({ page }) => {
  assertLocalTarget();
  await restoreSession(page, 'staff');
  await page.goto('/dashboard');
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
});

test('W-22 Staff can sign in', async ({ page }) => {
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
});

test('W-23 Staff sidebar shows work pages and hides admin-only pages', async ({ page }) => {
  const nav = page.getByRole('complementary', { name: 'Main navigation' });
  for (const label of [
    'Repair Requests',
    'Quotation requests',
    'Attendance',
    'Jobs',
    'AMC',
    'Appointments',
    'Customers',
    'My alerts',
  ]) {
    await expect(nav.getByRole('link', { name: label })).toBeVisible();
  }
  for (const label of [
    'Locations',
    'Mileage',
    'Staff',
    'Device Categories',
    'Business Settings',
    'Customer App / Portal Settings',
    'Notification settings',
    'Office location',
  ]) {
    await expect(nav.getByRole('link', { name: label })).toHaveCount(0);
  }
  await expect(nav.getByText('Request repair')).toHaveCount(0);
});

test('W-24 Staff see Create Repair Request on the list', async ({ page }) => {
  await openNav(page, 'Repair Requests');
  await expect(page.getByRole('heading', { name: 'Repair Requests' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Create Repair Request' })).toBeVisible();
});

test('W-27 Quotation requests list loads for staff', async ({ page }) => {
  await openNav(page, 'Quotation requests');
  await expect(page.getByRole('heading', { name: 'Quotation requests', exact: true })).toBeVisible();
});

test('W-29 Staff can open My alerts', async ({ page }) => {
  await openNav(page, 'My alerts');
  await expect(page.getByRole('heading', { name: 'My alerts' })).toBeVisible();
  await expect(page.getByText('Mobile app popup').first()).toBeVisible();
});
