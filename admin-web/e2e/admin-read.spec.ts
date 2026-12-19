import { expect, test } from '@playwright/test';
import { assertLocalTarget } from './accounts';
import { openNav, restoreSession } from './login';

test.beforeEach(async ({ page }) => {
  assertLocalTarget();
  await restoreSession(page, 'admin');
  await page.goto('/dashboard');
  await expect(page.getByRole('heading', { name: 'Dashboard' })).toBeVisible();
});

test('W-02 Admin dashboard counters load', async ({ page }) => {
  await expect(page.getByText('Pending review')).toBeVisible();
  await expect(page.getByText('Needs info')).toBeVisible();
  await expect(page.getByText('Active jobs')).toBeVisible();
  await expect(page.getByText('Unscheduled jobs')).toBeVisible();
});

test('W-03 Admin sidebar has the office pages and no Request repair item', async ({ page }) => {
  const nav = page.getByRole('complementary', { name: 'Main navigation' });
  for (const label of [
    'Dashboard',
    'Repair Requests',
    'Quotation requests',
    'Locations',
    'Attendance',
    'Mileage',
    'Jobs',
    'AMC',
    'Appointments',
    'Customers',
    'Staff',
    'Device Categories',
    'Business Settings',
    'Customer App / Portal Settings',
    'Notification settings',
    'My alerts',
    'Office location',
  ]) {
    await expect(nav.getByRole('link', { name: label })).toBeVisible();
  }
  await expect(nav.getByText('Request repair')).toHaveCount(0);
});

test('W-04 Dashboard shortcuts have no Request repair item', async ({ page }) => {
  await expect(page.getByRole('heading', { name: 'Go to' })).toBeVisible();
  await expect(page.getByText('Request repair')).toHaveCount(0);
});

test('W-05 Repair Requests uses Create Repair Request and today', async ({ page }) => {
  await openNav(page, 'Repair Requests');
  await expect(page.getByRole('heading', { name: 'Repair Requests' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Create Repair Request' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Today' })).toBeVisible();
  await page.getByRole('button', { name: 'All dates' }).click();
  await expect(page.getByRole('heading', { name: 'Repair Requests' })).toBeVisible();
});

test('W-06 A request opens its detail page', async ({ page }) => {
  await openNav(page, 'Repair Requests');
  await page.getByRole('button', { name: 'All dates' }).click();
  const open = page.getByRole('link', { name: /^Open RD-/ }).first();
  await expect(open).toBeVisible();
  const ref = (await open.getAttribute('aria-label'))?.replace('Open ', '') ?? '';
  await open.click();
  await expect(page.getByRole('heading', { name: ref })).toBeVisible();
});

test('W-07 Create Repair Request shows place search and Find on map', async ({ page }) => {
  await page.goto('/requests/new');
  await expect(page.getByRole('heading', { name: 'Create Repair Request' })).toBeVisible();
  await expect(page.getByText('Search a place')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Find on map' })).toBeVisible();
});

test('W-08 Jobs list and one job detail open', async ({ page }) => {
  await openNav(page, 'Jobs');
  await expect(page.getByRole('heading', { name: 'Jobs' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Today' })).toBeVisible();
  await page.getByRole('button', { name: 'All dates' }).click();
  const open = page.getByRole('link', { name: /^Open RD-/ }).first();
  await expect(open).toBeVisible();
  const ref = (await open.getAttribute('aria-label'))?.replace('Open ', '') ?? '';
  await open.click();
  await expect(page.getByRole('heading', { name: ref })).toBeVisible();
});

test('W-09 Customers list offers Create customer', async ({ page }) => {
  await openNav(page, 'Customers');
  await expect(page.getByRole('heading', { name: 'Customers' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Create customer' }).first()).toBeVisible();
});

test('W-10 Create customer shows account, service address, and optional AMC', async ({ page }) => {
  await page.goto('/customers/new');
  await expect(page.getByRole('heading', { name: 'Create customer' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Account' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Service address' })).toBeVisible();
  await expect(page.getByText('Search a place')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Find on map' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'AMC' })).toBeVisible();
});

test('W-11 AMC list loads', async ({ page }) => {
  await openNav(page, 'AMC');
  await expect(page.getByRole('heading', { name: 'AMC' })).toBeVisible();
});

test('W-12 Appointments calendar loads', async ({ page }) => {
  await openNav(page, 'Appointments');
  await expect(page.getByRole('heading', { name: 'Appointments' })).toBeVisible();
});

test('W-13 Technician locations load', async ({ page }) => {
  await openNav(page, 'Locations');
  await expect(page.getByRole('heading', { name: 'Technician locations' })).toBeVisible();
});

test('W-14 Attendance loads', async ({ page }) => {
  await openNav(page, 'Attendance');
  await expect(page.getByRole('heading', { name: 'Attendance' })).toBeVisible();
});

test('W-15 Mileage loads', async ({ page }) => {
  await openNav(page, 'Mileage');
  await expect(page.getByRole('heading', { name: 'Mileage' })).toBeVisible();
});

test('W-16 Staff list loads', async ({ page }) => {
  await openNav(page, 'Staff');
  await expect(page.getByRole('heading', { name: 'Staff' })).toBeVisible();
});

test('W-17 Device categories load', async ({ page }) => {
  await openNav(page, 'Device Categories');
  await expect(page.getByRole('heading', { name: 'Device Categories' })).toBeVisible();
});

test('W-18 Business settings show automatic end of day', async ({ page }) => {
  await openNav(page, 'Business Settings');
  await expect(page.getByRole('heading', { name: 'Business Settings' })).toBeVisible();
  await expect(page.getByText('End the technician’s day automatically at 8:00 PM')).toBeVisible();
});

test('W-19 Notification settings include both travel messages', async ({ page }) => {
  await openNav(page, 'Notification settings');
  await expect(page.getByRole('heading', { name: 'Notification settings' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Still travelling', exact: true })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Travel ended', exact: true })).toBeVisible();
  const messages = await page.locator('textarea').evaluateAll((nodes) =>
    nodes.map((node) => (node as HTMLTextAreaElement).value),
  );
  expect(messages.some((value) => value.includes('Still Travelling to Job? If Not, Please end Travel'))).toBeTruthy();
  expect(messages.some((value) => value.includes('Travel was ended after 2.5 hours.'))).toBeTruthy();
});

test('W-20 Office location loads', async ({ page }) => {
  await openNav(page, 'Office location');
  await expect(page.getByRole('heading', { name: 'Office location' })).toBeVisible();
});

test('W-21 Notifications inbox loads', async ({ page }) => {
  await page.goto('/notifications');
  await expect(page.getByRole('heading', { name: 'Notifications' })).toBeVisible();
});

test('W-26 Customer App / Portal Settings shows the three sections', async ({ page }) => {
  await openNav(page, 'Customer App / Portal Settings');
  await expect(page.getByRole('heading', { name: 'Customer App / Portal Settings' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Customer actions' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Customer visibility' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Customer notifications' })).toBeVisible();
});

test('W-27 Quotation requests list loads for admin', async ({ page }) => {
  await openNav(page, 'Quotation requests');
  await expect(page.getByRole('heading', { name: 'Quotation requests', exact: true })).toBeVisible();
});

test('W-28 My alerts opens for admin and is not saved', async ({ page }) => {
  await openNav(page, 'My alerts');
  await expect(page.getByRole('heading', { name: 'My alerts' })).toBeVisible();
  await expect(page.getByText('Mobile app popup').first()).toBeVisible();
  await expect(page.getByText('SMS').first()).toBeVisible();
  await expect(page.getByRole('button', { name: 'Save' })).toBeVisible();
});

test('W-30 Older jobs warning is one row when it is shown', async ({ page }) => {
  await openNav(page, 'Jobs');
  await expect(page.getByRole('heading', { name: 'Jobs' })).toBeVisible();
  const warning = page.getByText(/still open and older than 5 days/);
  const count = await warning.count();
  expect(count).toBeLessThanOrEqual(1);
  await openNav(page, 'Repair Requests');
  await expect(page.getByRole('heading', { name: 'Repair Requests' })).toBeVisible();
  expect(await page.getByText(/still open and older than 5 days/).count()).toBeLessThanOrEqual(1);
});
