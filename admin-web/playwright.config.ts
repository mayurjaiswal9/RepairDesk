import { defineConfig, devices } from '@playwright/test';
import { portalUrl } from './e2e/accounts';

export default defineConfig({
  testDir: './e2e',
  fullyParallel: false,
  forbidOnly: true,
  retries: 0,
  workers: 1,
  reporter: [['list'], ['json', { outputFile: '../testing/regression/out/playwright.json' }]],
  timeout: 90_000,
  use: {
    baseURL: portalUrl,
    trace: 'retain-on-failure',
    screenshot: 'only-on-failure',
  },
  projects: [
    {
      name: 'setup',
      testMatch: /auth\.setup\.ts/,
    },
    {
      name: 'admin-read',
      testMatch: /admin-read\.spec\.ts/,
      dependencies: ['setup'],
      use: { ...devices['Desktop Chrome'] },
    },
    {
      name: 'staff-read',
      testMatch: /staff-read\.spec\.ts/,
      dependencies: ['setup'],
      use: { ...devices['Desktop Chrome'] },
    },
    {
      name: 'staff-write',
      testMatch: /staff-write\.spec\.ts/,
      dependencies: ['setup'],
      use: { ...devices['Desktop Chrome'] },
    },
    {
      name: 'guest',
      testMatch: /guest\.spec\.ts/,
      use: { ...devices['Desktop Chrome'] },
    },
  ],
});
