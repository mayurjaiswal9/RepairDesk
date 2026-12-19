import { test as setup } from '@playwright/test';
import fs from 'node:fs';
import path from 'node:path';
import { assertLocalTarget } from './accounts';
import { signInAdmin, signInStaff } from './login';

const authDir = path.join(__dirname, '.auth');
const SESSION_KEY = 'repairdesk.admin.session';

setup('save admin and staff sessions', async ({ browser }) => {
  assertLocalTarget();
  fs.mkdirSync(authDir, { recursive: true });

  const admin = await browser.newPage();
  await signInAdmin(admin);
  const adminSession = await admin.evaluate((key) => sessionStorage.getItem(key), SESSION_KEY);
  if (!adminSession) throw new Error('Admin session was not stored');
  fs.writeFileSync(path.join(authDir, 'admin-session.json'), adminSession);
  await admin.close();

  const staff = await browser.newPage();
  await signInStaff(staff);
  const staffSession = await staff.evaluate((key) => sessionStorage.getItem(key), SESSION_KEY);
  if (!staffSession) throw new Error('Staff session was not stored');
  fs.writeFileSync(path.join(authDir, 'staff-session.json'), staffSession);
  await staff.close();
});
