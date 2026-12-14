import { test, expect } from "@playwright/test";

test("provides website sign-in and account creation", async ({ page }) => {
  await page.goto("/");

  await page.getByRole("button", { name: "Sign in", exact: true }).click();
  const accountDialog = page.locator("#account-dialog");
  await expect(accountDialog).toBeVisible();
  await expect(accountDialog.locator("#account-login-form").getByLabel("Email address")).toBeVisible();

  await accountDialog.getByRole("tab", { name: "Create account" }).click();
  await expect(page.getByRole("heading", { name: "Create your account" })).toBeVisible();
  const signupForm = accountDialog.locator("#account-signup-form");
  await expect(signupForm.getByLabel("Email address")).toBeVisible();
  await expect(signupForm.getByLabel("Password (12 characters minimum)")).toBeVisible();
  await expect(signupForm.getByLabel("Phone number (international format)")).toHaveCount(0);
});

test("searches for a frontend role and opens the matching job", async ({ page }) => {
  await page.goto("/");

  await page.getByLabel("Job title or keyword").fill("Frontend Engineer");
  await page.locator("#location-search").fill("San Francisco");
  await page.locator("#candidate-skills").fill("JavaScript, React");
  await page.getByRole("button", { name: "Search jobs" }).click();

  await expect(page.locator("#job-list")).toContainText("Frontend Engineer");
  await expect(page.locator(".job-card").first()).toBeVisible();
  await page.locator(".job-card").first().getByRole("button", { name: "View role" }).click();
  await expect(page.locator("#job-dialog")).toBeVisible();
  await expect(page.locator("#dialog-content")).toContainText("Frontend");
});

test("shows a matching sample role from another location when none match exactly", async ({ page }) => {
  await page.goto("/");

  await page.getByLabel("Job title or keyword").fill("Content Design Lead");
  await page.locator("#location-search").fill("San Francisco");
  await page.getByRole("button", { name: "Search jobs" }).click();

  await expect(page.locator("#job-list")).toContainText("Content Design Lead");
  await expect(page.locator("#job-list")).toContainText("Boston");
  await expect(page.locator("#jobs-subtitle")).toContainText("other locations");
});
