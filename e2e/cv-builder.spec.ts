import { test, expect } from "@playwright/test";

test("builds a CV preview and opens the browser print flow", async ({ page }) => {
  await page.goto("/#cv-builder");

  await page.locator("[name='fullName']").fill("Jordan Taylor");
  await page.locator("[name='headline']").fill("Product Designer");
  await page.locator("[name='email']").fill("jordan@example.com");
  await page.locator("[name='summary']").fill("Product designer focused on clear, accessible experiences.");
  await page.locator("[name='skills']").fill("Figma, UX research, Prototyping");
  await page.locator("[name='cvPosition']").fill("Senior Product Designer");
  await page.locator("[name='cvCompany']").fill("Northstar Studio");
  await page.locator("[name='cvWorkDates']").fill("2022 - Present");
  await page.locator("[name='cvDescription']").fill("Improved onboarding completion by 18%.");

  await expect(page.locator("#cv-preview")).toContainText("Jordan Taylor");
  await expect(page.locator("#cv-preview")).toContainText("Northstar Studio");
  await expect(page.locator("#cv-preview")).toContainText("UX research");

  await page.evaluate(() => {
    window.print = () => {
      document.documentElement.dataset.printRequested = "true";
    };
  });
  await page.locator("#cv-form button[type='submit']").click();
  await expect(page.locator("html")).toHaveAttribute("data-print-requested", "true");
});
