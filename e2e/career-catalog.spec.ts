import { test, expect } from "@playwright/test";

test("filters the career catalog and rejects invalid application data", async ({ page }) => {
  await page.goto("/");

  await page.locator("#career-catalog-search").fill("Communication");
  await expect(page.locator("#career-catalog-groups")).toContainText("Communication");

  await page.getByLabel("Job title or keyword").fill("Product Designer");
  await page.getByRole("button", { name: "Search jobs" }).click();
  await expect(page.locator(".job-card").first()).toBeVisible();
  await page.locator(".job-card").first().getByRole("button", { name: "View role" }).click();

  await page.getByRole("button", { name: "Apply for this role" }).click();
  await expect(page.locator("#application-form")).toBeVisible();
  await page.locator("#applicant-name").fill("Browser Validation");
  await page.locator("#applicant-email").fill("not-an-email");
  await page.locator("#applicant-phone").fill("invalid");
  await page.locator("#application-form input[name='storageConsent']").check();
  await page.getByRole("button", { name: "Save demo application" }).click();

  await expect(page.locator("#application-form")).toBeVisible();
  await expect(page.locator("#application-feedback")).not.toContainText("submitted");
});
