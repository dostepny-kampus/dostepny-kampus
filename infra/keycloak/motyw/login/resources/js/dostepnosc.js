// Dostępny Kampus
// Author: Myroslav Hryniuka
// Copyright (c) 2026 Vladyslav Yevkov, Myroslav Hryniuka, Yevhenii Lukianenko

// Tytuł karty z nagłówka strony i nazwy realmu (WCAG 2.4.2); cel pól imienia, nazwiska i adresu (WCAG 1.3.5).
document.addEventListener("DOMContentLoaded", () => {
  const heading = document.getElementById("kc-page-title")?.textContent.trim();
  const realm = document.getElementById("kc-header-wrapper")?.textContent.trim();
  if (heading && realm) {
    document.title = `${heading} – ${realm}`;
  }
  document.getElementById("firstName")?.setAttribute("autocomplete", "given-name");
  document.getElementById("lastName")?.setAttribute("autocomplete", "family-name");
  document.getElementById("email")?.setAttribute("type", "email");
});
