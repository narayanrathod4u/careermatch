import { test, expect } from "@playwright/test";

test("saves and reopens a job through browser persistence", async ({ page }) => {
  await page.goto("/");
  await page.evaluate(() => localStorage.clear());
  await page.reload();

  await page.getByRole("button", { name: "Product Designer", exact: true }).click();
  const firstJob = page.locator(".job-card").first();
  await expect(firstJob).toBeVisible();

  await firstJob.locator("[data-save-job]").click();
  await expect(page.locator("#saved-count")).toHaveText("1");

  await page.reload();
  await expect(page.locator("#saved-count")).toHaveText("1");
  await page.locator("#saved-toggle").click();
  await expect(page.locator(".job-card")).toHaveCount(1);

  await page.locator(".job-card").first().locator("[data-save-job]").click();
  await expect(page.locator("#saved-count")).toHaveText("0");
});
