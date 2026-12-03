import { test, expect } from '@playwright/test';

test.describe('DeliveryLog End-to-End User Journey', () => {
  test('Welcome -> Let\'s Track -> Login -> Dashboard -> Order Lifecycle -> Earnings', async ({ page }) => {
    await page.goto('/welcome');
    await expect(page.getByText('DeliveryLog')).toBeVisible();

    await page.getByRole('button', { name: /let's track/i }).click();
    await expect(page).toHaveURL(/\/login/);

    await page.getByRole('button', { name: /fill demo/i }).click();
    await page.getByRole('button', { name: /^login$/i }).click();

    await expect(page).toHaveURL(/\/dashboard/);
    await expect(page.getByText(/hello, arjun sharma/i)).toBeVisible();

    // Navigate to Assignments
    await page.getByRole('button', { name: /view all/i }).click();
    await expect(page).toHaveURL(/\/assignments/);
    await page.getByRole('button', { name: /accept/i }).first().click();

    // Active Tracking Lifecycle
    await expect(page).toHaveURL(/\/tracking\//);
    await expect(page.getByText(/demo gps mode/i)).toBeVisible();

    const stepLabels = [
      'Navigate to Pickup',
      'Arrived at Pickup',
      'Confirm Pickup',
      'Navigate to Drop-off',
      'Arrived at Drop-off',
      'Complete Delivery',
    ];
    for (const label of stepLabels) {
      await page.getByRole('button', { name: label }).click();
    }

    await page.getByLabel(/customer confirmation code/i).fill('4829');
    await page.getByRole('button', { name: /confirm & complete delivery/i }).click();

    await expect(page.getByText(/earnings confirmed!/i)).toBeVisible();
    await page.getByRole('button', { name: /back to active status/i }).click();
    await expect(page).toHaveURL(/\/dashboard/);
  });
});
